package com.dorm.business.account.service;

import static com.dorm.business.account.model.AccountModels.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.*;

import com.dorm.business.account.client.SmsSender;
import com.dorm.business.account.client.SmsStore;
import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.mapper.AccountMapper;
import com.dorm.business.account.security.Passwords;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Exercises the real account SQL, row locks, Argon2 and SMS verification against isolated H2. */
class AccountSecurityFlowTest {
    private static final String PASSWORD = "a correct dorm secret 2026";
    private static final String NEXT_PASSWORD = "a changed dorm secret 2026";
    private static final String OLD_PHONE = "13900000001";
    private static final String NEW_PHONE = "13900000002";
    private final Passwords passwords = new Passwords();
    private AccountService service;
    private AccountMapper accounts;
    private SmsService sms;
    private DataSourceTransactionManager transactions;
    private JdbcTemplate jdbc;
    private MemorySmsStore smsStore;
    private final Map<String, String> delivered = new ConcurrentHashMap<>();

    @BeforeEach
    void open() {
        var dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:account-security-" + UUID.randomUUID()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                CREATE TABLE customers(
                  id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(32) UNIQUE,
                  password_hash VARCHAR(255), phone VARCHAR(11) UNIQUE, nickname VARCHAR(64),
                  status VARCHAR(20), created_at TIMESTAMP(6), updated_at TIMESTAMP(6))
                """);
        jdbc.execute("""
                CREATE TABLE customer_sessions(
                  id BIGINT AUTO_INCREMENT PRIMARY KEY,customer_id BIGINT,
                  token_hash VARBINARY(32) UNIQUE,client_type VARCHAR(20),
                  expires_at TIMESTAMP(6),created_at TIMESTAMP(6),revoked_at TIMESTAMP(6))
                """);
        var configuration = new Configuration(new Environment("account-security",
                new SpringManagedTransactionFactory(), dataSource));
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setArgNameBasedConstructorAutoMapping(true);
        configuration.addMapper(AccountMapper.class);
        accounts = new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(configuration))
                .getMapper(AccountMapper.class);
        var settings = new AuthProperties();
        smsStore = new MemorySmsStore();
        var beans = new StaticListableBeanFactory();
        beans.addBean("testOnlySender", (SmsSender) (phone, purpose, code) ->
                delivered.put(phone + ":" + purpose, code));
        sms = new SmsService(smsStore, beans.getBeanProvider(SmsSender.class), settings);
        transactions = new DataSourceTransactionManager(dataSource);
        service = new AccountService(accounts, passwords, sms, transactions, settings);
    }

    private long customer(String phone, boolean withPassword) {
        String name = "user_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        if (withPassword) {
            var registered = service.register(new RegisterCommand(name, PASSWORD, "同学", true));
            long id = Long.parseLong(registered.customerId());
            jdbc.update("UPDATE customers SET phone=? WHERE id=?", phone, id);
            return id;
        }
        jdbc.update("""
                INSERT INTO customers(phone,nickname,status,created_at,updated_at)
                VALUES(?,'新同学','active',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
                """, phone);
        return jdbc.queryForObject("SELECT id FROM customers WHERE phone=?", Long.class, phone);
    }

    private String username(long id) {
        return jdbc.queryForObject("SELECT username FROM customers WHERE id=?", String.class, id);
    }

    private SmsCodeResult code(String phone, String purpose, Long owner) {
        return service.sendSms(new SmsCodeCommand(phone, purpose), owner, "test-only-source");
    }

    private String sent(String phone, String purpose) {
        return delivered.get(phone + ":" + purpose);
    }

    private ChangePhoneCommand change(String phone, SmsCodeResult code) {
        return new ChangePhoneCommand(phone, code.challengeId(), sent(phone, "change_phone"),
                PASSWORD, null, null);
    }

    private void error(BusinessFailure reason,
            org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.reason()).isEqualTo(reason));
    }

    @Test
    void changingPhoneKeepsCustomerIdentityAndRevokesAllSessions() {
        long id = customer(OLD_PHONE, true);
        var h5 = service.login(new LoginCommand(username(id), PASSWORD), "h5");
        var ios = service.login(new LoginCommand(username(id), PASSWORD), "ios");
        var verification = code(NEW_PHONE, "change_phone", id);

        service.changePhone(id, change(NEW_PHONE, verification));

        assertThat(jdbc.queryForObject("SELECT phone FROM customers WHERE id=?", String.class, id))
                .isEqualTo(NEW_PHONE);
        assertThat(service.authenticate(h5.sessionToken())).isNull();
        assertThat(service.authenticate(ios.sessionToken())).isNull();
        assertThat(service.login(new LoginCommand(username(id), PASSWORD), "android")
                .customer().id()).isEqualTo(Long.toString(id));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM customers WHERE phone=?", Integer.class,
                OLD_PHONE)).isZero();
    }

    @Test
    void wrongCurrentPasswordCannotChangePhoneOrConsumeNewCode() {
        long id = customer(OLD_PHONE, true);
        var verification = code(NEW_PHONE, "change_phone", id);
        var invalid = new ChangePhoneCommand(NEW_PHONE, verification.challengeId(),
                sent(NEW_PHONE, "change_phone"), "incorrect old password", null, null);
        error(BusinessFailure.INVALID_CREDENTIALS, () -> service.changePhone(id, invalid));
        service.changePhone(id, change(NEW_PHONE, verification));
    }

    @Test
    void phoneOnlyCustomerMustProveBothOldAndNewPhone() {
        long id = customer(OLD_PHONE, false);
        var oldCode = code(OLD_PHONE, "change_phone", id);
        var newCode = code(NEW_PHONE, "change_phone", id);
        var missingOld = new ChangePhoneCommand(NEW_PHONE, newCode.challengeId(),
                sent(NEW_PHONE, "change_phone"), null, null, null);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.changePhone(id, missingOld));

        service.changePhone(id, new ChangePhoneCommand(NEW_PHONE, newCode.challengeId(),
                sent(NEW_PHONE, "change_phone"), null, oldCode.challengeId(),
                sent(OLD_PHONE, "change_phone")));
        assertThat(jdbc.queryForObject("SELECT phone FROM customers WHERE id=?", String.class, id))
                .isEqualTo(NEW_PHONE);
        assertThat(jdbc.queryForObject("SELECT password_hash FROM customers WHERE id=?",
                String.class, id)).isNull();
    }

    @Test
    void occupiedNumberRollsBackPhoneAndSessionChanges() {
        long id = customer(OLD_PHONE, true);
        customer(NEW_PHONE, true);
        var login = service.login(new LoginCommand(username(id), PASSWORD), "h5");
        var verification = code(NEW_PHONE, "change_phone", id);

        error(BusinessFailure.PHONE_TAKEN,
                () -> service.changePhone(id, change(NEW_PHONE, verification)));

        assertThat(jdbc.queryForObject("SELECT phone FROM customers WHERE id=?", String.class, id))
                .isEqualTo(OLD_PHONE);
        assertThat(service.authenticate(login.sessionToken())).isNotNull();
    }

    @Test
    void sameNumberAndUnboundAccountsCannotUseChangePhone() {
        long id = customer(OLD_PHONE, true);
        var verification = code(OLD_PHONE, "change_phone", id);
        error(BusinessFailure.INVALID_INPUT,
                () -> service.changePhone(id, change(OLD_PHONE, verification)));
        long unbound = customer(null, true);
        error(BusinessFailure.INVALID_INPUT,
                () -> code(NEW_PHONE, "change_phone", unbound));
        error(BusinessFailure.SESSION_EXPIRED,
                () -> code(NEW_PHONE, "change_phone", null));
    }

    @Test
    void phoneCodeCannotCrossCustomerPhoneOrPurpose() {
        long first = customer(OLD_PHONE, true);
        long second = customer("13900000003", true);
        var verification = code(NEW_PHONE, "change_phone", first);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.changePhone(second, change(NEW_PHONE, verification)));
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.changePhone(first, change("13900000004", verification)));
        var wrongPurpose = code(NEW_PHONE, "reset_password", null);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.changePhone(first, new ChangePhoneCommand(NEW_PHONE,
                        wrongPurpose.challengeId(), sent(NEW_PHONE, "reset_password"),
                        PASSWORD, null, null)));
        service.changePhone(first, change(NEW_PHONE, verification));
    }

    @Test
    void phoneCodeIssuedBeforePasswordMutationIsRejected() {
        long id = customer(OLD_PHONE, true);
        var verification = code(NEW_PHONE, "change_phone", id);
        service.password(id, new PasswordCommand(null, PASSWORD, NEXT_PASSWORD, null, null));
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.changePhone(id, new ChangePhoneCommand(NEW_PHONE,
                        verification.challengeId(), sent(NEW_PHONE, "change_phone"),
                        NEXT_PASSWORD, null, null)));
    }

    @Test
    void concurrentPhoneChangesCannotApplyTwoPreviouslyIssuedCodes() throws Exception {
        long id = customer(OLD_PHONE, true);
        var first = code(NEW_PHONE, "change_phone", id);
        String otherPhone = "13900000004";
        var second = code(otherPhone, "change_phone", id);
        var start = new CountDownLatch(1);
        var successes = new AtomicInteger();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var jobs = List.of(change(NEW_PHONE, first), change(otherPhone, second)).stream()
                    .map(command -> pool.submit(() -> {
                        start.await();
                        try {
                            service.changePhone(id, command);
                            successes.incrementAndGet();
                        } catch (BusinessException failure) {
                            assertThat(failure.reason())
                                    .isEqualTo(BusinessFailure.INVALID_VERIFICATION_CODE);
                        }
                        return true;
                    })).toList();
            start.countDown();
            for (var job : jobs) job.get(20, TimeUnit.SECONDS);
        }
        assertThat(successes).hasValue(1);
    }

    @Test
    void oldPhoneLoginWaitingForPhoneChangeLockCannotReissueOriginalCustomerSession()
            throws Exception {
        long id = customer(OLD_PHONE, true);
        var previous = service.login(new LoginCommand(username(id), PASSWORD), "h5");
        var oldLogin = code(OLD_PHONE, "login", null);
        var replacement = code(NEW_PHONE, "change_phone", id);
        var rowLocked = new CountDownLatch(1);
        var oldPhoneRead = new CountDownLatch(1);
        var loginLockRequested = new CountDownLatch(1);
        var gated = mock(AccountMapper.class, delegatesTo(accounts));
        doAnswer(call -> {
            var found = accounts.phone(OLD_PHONE);
            oldPhoneRead.countDown();
            return found;
        }).when(gated).phone(OLD_PHONE);
        doAnswer(call -> {
            loginLockRequested.countDown();
            return accounts.lock(id);
        }).when(gated).lock(id);
        var loggingIn = new AccountService(gated, passwords, sms, transactions,
                new AuthProperties());

        try (var pool = Executors.newFixedThreadPool(2)) {
            var changing = pool.submit(() -> {
                new TransactionTemplate(transactions).executeWithoutResult(status -> {
                    accounts.lock(id);
                    rowLocked.countDown();
                    try {
                        assertThat(oldPhoneRead.await(10, TimeUnit.SECONDS)).isTrue();
                        service.changePhone(id, change(NEW_PHONE, replacement));
                        assertThat(loginLockRequested.await(10, TimeUnit.SECONDS)).isTrue();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(interrupted);
                    }
                });
                return true;
            });
            assertThat(rowLocked.await(10, TimeUnit.SECONDS)).isTrue();
            var login = pool.submit(() -> loggingIn.smsLogin(new SmsLoginCommand(OLD_PHONE,
                    oldLogin.challengeId(), sent(OLD_PHONE, "login"), true), "android"));
            changing.get(20, TimeUnit.SECONDS);
            assertThatThrownBy(() -> login.get(20, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(BusinessException.class)
                    .satisfies(error -> assertThat(((BusinessException) error.getCause()).reason())
                            .isEqualTo(BusinessFailure.INVALID_VERIFICATION_CODE));
        }
        assertThat(service.authenticate(previous.sessionToken())).isNull();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM customer_sessions WHERE customer_id=? AND revoked_at IS NULL
                """, Integer.class, id)).isZero();
        assertThat(jdbc.queryForObject("SELECT phone FROM customers WHERE id=?", String.class, id))
                .isEqualTo(NEW_PHONE);

        var fresh = code(OLD_PHONE, "login", null);
        var newOwner = service.smsLogin(new SmsLoginCommand(OLD_PHONE, fresh.challengeId(),
                sent(OLD_PHONE, "login"), true), "h5");
        assertThat(newOwner.isNewCustomer()).isTrue();
        assertThat(newOwner.customer().id()).isNotEqualTo(Long.toString(id));
    }

    @Test
    void resetUsesVerifiedPhoneChangesArgonHashAndRevokesEverySession() {
        long id = customer(OLD_PHONE, true);
        String account = username(id);
        var h5 = service.login(new LoginCommand(account, PASSWORD), "h5");
        var ios = service.login(new LoginCommand(account, PASSWORD), "ios");
        var verification = code(OLD_PHONE, "reset_password", null);
        String secret = "  a reset secret with spaces  ";

        service.resetPassword(new ResetPasswordCommand(OLD_PHONE, verification.challengeId(),
                sent(OLD_PHONE, "reset_password"), secret));

        String hash = jdbc.queryForObject("SELECT password_hash FROM customers WHERE id=?",
                String.class, id);
        assertThat(hash).startsWith("$argon2id$").isNotEqualTo(secret);
        assertThat(passwords.matches(secret, hash)).isTrue();
        assertThat(passwords.matches(secret.trim(), hash)).isFalse();
        assertThat(service.authenticate(h5.sessionToken())).isNull();
        assertThat(service.authenticate(ios.sessionToken())).isNull();
        assertThat(service.login(new LoginCommand(account, secret), "android").customer().id())
                .isEqualTo(Long.toString(id));
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        verification.challengeId(), sent(OLD_PHONE, "reset_password"),
                        NEXT_PASSWORD)));
    }

    @Test
    void sendingResetCodeDoesNotRevealRegistrationAndNeverAutoRegisters() {
        customer(OLD_PHONE, true);
        var existing = code(OLD_PHONE, "reset_password", null);
        var unknown = code(NEW_PHONE, "reset_password", null);
        assertThat(existing.challengeId()).isNotBlank();
        assertThat(unknown.challengeId()).isNotBlank();
        assertThat(existing.resendAfterSeconds()).isEqualTo(unknown.resendAfterSeconds());
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(NEW_PHONE,
                        unknown.challengeId(), sent(NEW_PHONE, "reset_password"), NEXT_PASSWORD)));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM customers", Integer.class)).isEqualTo(1);
    }

    @Test
    void resetDoesNotCreateCredentialsForPhoneOnlyOrDisabledCustomers() {
        long phoneOnly = customer(OLD_PHONE, false);
        var verification = code(OLD_PHONE, "reset_password", null);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        verification.challengeId(), sent(OLD_PHONE, "reset_password"),
                        NEXT_PASSWORD)));
        assertThat(username(phoneOnly)).isNull();
        assertThat(jdbc.queryForObject("SELECT password_hash FROM customers WHERE id=?",
                String.class, phoneOnly)).isNull();
        long disabled = customer(NEW_PHONE, true);
        var disabledCode = code(NEW_PHONE, "reset_password", null);
        jdbc.update("UPDATE customers SET status='disabled' WHERE id=?", disabled);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(NEW_PHONE,
                        disabledCode.challengeId(), sent(NEW_PHONE, "reset_password"),
                        NEXT_PASSWORD)));
    }

    @Test
    void resetCodeCannotCrossPurposeAndMustRemainBoundToTheIssuedCredentials() {
        long id = customer(OLD_PHONE, true);
        var login = code(OLD_PHONE, "login", null);
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        login.challengeId(), sent(OLD_PHONE, "login"), NEXT_PASSWORD)));
        var reset = code(OLD_PHONE, "reset_password", null);
        var phone = code(NEW_PHONE, "change_phone", id);
        service.changePhone(id, change(NEW_PHONE, phone));
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        reset.challengeId(), sent(OLD_PHONE, "reset_password"), NEXT_PASSWORD)));
        assertThat(service.login(new LoginCommand(username(id), PASSWORD), "h5")).isNotNull();
    }

    @Test
    void resetRequiresValidLengthAndNeverAcceptsAnExpiredCode() {
        customer(OLD_PHONE, true);
        var reset = code(OLD_PHONE, "reset_password", null);
        error(BusinessFailure.INVALID_INPUT,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        reset.challengeId(), sent(OLD_PHONE, "reset_password"), "short")));
        smsStore.active.remove(reset.challengeId());
        error(BusinessFailure.INVALID_VERIFICATION_CODE,
                () -> service.resetPassword(new ResetPasswordCommand(OLD_PHONE,
                        reset.challengeId(), sent(OLD_PHONE, "reset_password"), NEXT_PASSWORD)));
    }

    private static final class MemorySmsStore implements SmsStore {
        private final Map<String, Challenge> active = new ConcurrentHashMap<>();
        private final Map<String, String> latest = new ConcurrentHashMap<>();
        private final Map<String, AtomicInteger> attempts = new ConcurrentHashMap<>();

        @Override public void reserveSend(String phone, String source) {}
        @Override public void pending(Challenge challenge) {}
        @Override public void activate(Challenge challenge) {
            active.put(challenge.id(), challenge);
            latest.put(context(challenge), challenge.id());
            attempts.put(challenge.id(), new AtomicInteger(5));
        }
        @Override public Challenge find(String id) {
            var challenge = active.get(id);
            return challenge != null && id.equals(latest.get(context(challenge)))
                    ? challenge : null;
        }
        @Override public void wrong(Challenge challenge) {
            if (attempts.get(challenge.id()).decrementAndGet() <= 0) active.remove(challenge.id());
        }
        @Override public boolean consume(Challenge challenge) {
            return challenge.id().equals(latest.get(context(challenge)))
                    && active.remove(challenge.id(), challenge);
        }
        private String context(Challenge challenge) {
            return challenge.phone() + ":" + challenge.purpose() + ":" + challenge.customerId();
        }
    }
}
