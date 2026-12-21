package com.dorm.business.account.service;

import static com.dorm.business.account.model.AccountModels.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.mapper.AccountMapper;
import com.dorm.business.account.security.Passwords;
import com.dorm.business.account.security.Tokens;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AccountMySqlTest {
    private static final String PASSWORD = "dorm correct secret 2026";
    private MySqlTestSupport db;
    private AccountService service;
    private Passwords passwords;

    @BeforeAll
    void open() throws Exception {
        db = new MySqlTestSupport();
        passwords = new Passwords();
        service =
                new AccountService(
                        db.mapper(AccountMapper.class),
                        passwords,
                        mock(SmsService.class),
                        db.transactions,
                        new AuthProperties());
    }

    @AfterAll
    void close() throws Exception {
        if (db != null) db.close();
    }

    private Registered register(String prefix) {
        return service.register(new RegisterCommand(name(prefix), PASSWORD, " 同学 ", true));
    }

    private String name(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private void error(
            BusinessFailure reason, org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.reason()).isEqualTo(reason));
    }

    @Test
    void registrationNormalizesAndStoresOnlyArgon2WithoutLoggingIn() {
        String account = name("USER");
        var result =
                service.register(new RegisterCommand(" " + account + " ", PASSWORD, " 同学 ", true));
        assertThat(result.username()).isEqualTo(account.toLowerCase(java.util.Locale.ROOT));
        assertThat(result.nickname()).isEqualTo("同学");
        assertThat(result.phone()).isNull();
        assertThat(result.hasPassword()).isTrue();
        String hash =
                db.jdbc.queryForObject(
                        "SELECT password_hash FROM customers WHERE id=?",
                        String.class,
                        result.customerId());
        assertThat(hash).startsWith("$argon2id$").isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, hash)).isTrue();
        assertThat(
                        db.jdbc.queryForObject(
                                "SELECT COUNT(*) FROM customer_sessions WHERE customer_id=?",
                                Integer.class,
                                result.customerId()))
                .isZero();
        error(
                BusinessFailure.USERNAME_TAKEN,
                () -> service.register(new RegisterCommand(account, PASSWORD, "其他昵称", true)));
    }

    @Test
    void threeClientsReceiveOpaqueTokensAndLogoutExpiryAndDisableAreEnforced() {
        var customer = register("sessions");
        var sessions =
                List.of("h5", "ios", "android").stream()
                        .map(c -> service.login(new LoginCommand(customer.username(), PASSWORD), c))
                        .toList();
        for (var session : sessions) {
            assertThat(session.sessionToken()).matches("[A-Za-z0-9_-]{43}");
            assertThat(service.authenticate(session.sessionToken()).customerId())
                    .isEqualTo(Long.parseLong(customer.customerId()));
            byte[] hash =
                    db.jdbc.queryForObject(
                            "SELECT token_hash FROM customer_sessions WHERE token_hash=?",
                            byte[].class,
                            Tokens.hash(session.sessionToken()));
            assertThat(hash).isEqualTo(Tokens.hash(session.sessionToken()));
        }
        service.logout(sessions.getFirst().sessionToken());
        service.logout(sessions.getFirst().sessionToken());
        service.logout(null);
        assertThat(service.authenticate(sessions.getFirst().sessionToken())).isNull();
        assertThat(service.authenticate(sessions.get(1).sessionToken())).isNotNull();
        db.jdbc.update(
                "UPDATE customer_sessions SET expires_at=UTC_TIMESTAMP(6)-INTERVAL 1 MINUTE,created_at=UTC_TIMESTAMP(6)-INTERVAL 2 MINUTE WHERE token_hash=?",
                Tokens.hash(sessions.get(1).sessionToken()));
        assertThat(service.authenticate(sessions.get(1).sessionToken())).isNull();
        db.jdbc.update("UPDATE customers SET status='disabled' WHERE id=?", customer.customerId());
        assertThat(service.authenticate(sessions.get(2).sessionToken())).isNull();
        error(
                BusinessFailure.FORBIDDEN,
                () -> service.login(new LoginCommand(customer.username(), PASSWORD), "h5"));
    }

    @Test
    void passwordChangeRejectsWrongOldPasswordAndRevokesEverySession() {
        var customer = register("password");
        long id = Long.parseLong(customer.customerId());
        var h5 = service.login(new LoginCommand(customer.username(), PASSWORD), "h5");
        var ios = service.login(new LoginCommand(customer.username(), PASSWORD), "ios");
        String next = "another secret value 2026";
        error(
                BusinessFailure.INVALID_CREDENTIALS,
                () ->
                        service.password(
                                id,
                                new PasswordCommand(
                                        null, "incorrect password value", next, null, null)));
        assertThat(service.authenticate(h5.sessionToken())).isNotNull();
        service.password(id, new PasswordCommand(null, PASSWORD, next, null, null));
        assertThat(service.authenticate(h5.sessionToken())).isNull();
        assertThat(service.authenticate(ios.sessionToken())).isNull();
        error(
                BusinessFailure.INVALID_CREDENTIALS,
                () -> service.login(new LoginCommand(customer.username(), PASSWORD), "h5"));
        assertThat(
                        service.login(new LoginCommand(customer.username(), next), "android")
                                .sessionToken())
                .isNotBlank();
    }

    @Test
    void phoneOnlyRegistrationHasNoDefaultPasswordAndFirstPasswordIsAtomic() {
        String phone = "13900000021";
        var first =
                service.smsLogin(
                        new SmsLoginCommand(phone, UUID.randomUUID().toString(), "012345", true),
                        "h5");
        assertThat(first.isNewCustomer()).isTrue();
        assertThat(first.customer().username()).isNull();
        assertThat(first.customer().hasPassword()).isFalse();
        assertThat(
                        db.jdbc.queryForObject(
                                "SELECT password_hash FROM customers WHERE id=?",
                                String.class,
                                first.customer().id()))
                .isNull();
        String username = name("first");
        long id = Long.parseLong(first.customer().id());
        service.password(
                id,
                new PasswordCommand(
                        username, null, PASSWORD, UUID.randomUUID().toString(), "012345"));
        assertThat(service.authenticate(first.sessionToken())).isNull();
        assertThat(service.login(new LoginCommand(username, PASSWORD), "ios").customer().id())
                .isEqualTo(first.customer().id());
        error(
                BusinessFailure.INVALID_INPUT,
                () ->
                        service.password(
                                id,
                                new PasswordCommand(
                                        username,
                                        null,
                                        "second valid password",
                                        UUID.randomUUID().toString(),
                                        "012345")));
    }

    @Test
    void bindingPreservesIdentityAndCannotTakeAnotherCustomersPhone() {
        var account = register("binding");
        long id = Long.parseLong(account.customerId());
        var original = service.login(new LoginCommand(account.username(), PASSWORD), "h5");
        var occupied =
                service.smsLogin(
                        new SmsLoginCommand(
                                "13900000022", UUID.randomUUID().toString(), "012345", true),
                        "android");
        error(
                BusinessFailure.PHONE_TAKEN,
                () ->
                        service.bind(
                                id,
                                new PhoneCommand(
                                        "13900000022",
                                        PASSWORD,
                                        UUID.randomUUID().toString(),
                                        "012345")));
        assertThat(service.authenticate(occupied.sessionToken())).isNotNull();
        var bound =
                service.bind(
                        id,
                        new PhoneCommand(
                                "13900000023", PASSWORD, UUID.randomUUID().toString(), "012345"));
        assertThat(bound.id()).isEqualTo(account.customerId());
        assertThat(bound.hasPassword()).isTrue();
        assertThat(service.authenticate(original.sessionToken())).isNotNull();
        var sms =
                service.smsLogin(
                        new SmsLoginCommand(
                                "13900000023", UUID.randomUUID().toString(), "012345", true),
                        "ios");
        assertThat(sms.isNewCustomer()).isFalse();
        assertThat(sms.customer().id()).isEqualTo(account.customerId());
        error(
                BusinessFailure.ACCOUNT_ALREADY_CONFIGURED,
                () ->
                        service.bind(
                                id,
                                new PhoneCommand(
                                        "13900000024",
                                        PASSWORD,
                                        UUID.randomUUID().toString(),
                                        "012345")));
    }

    @Test
    void parallelVerifiedPhoneLoginsCreateOneCustomerAndDisabledAccountCannotBeReplaced()
            throws Exception {
        String phone = "13900000025";
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks =
                    java.util.stream.IntStream.range(0, 4)
                            .mapToObj(
                                    i ->
                                            pool.submit(
                                                    () -> {
                                                        start.await();
                                                        return service.smsLogin(
                                                                new SmsLoginCommand(
                                                                        phone,
                                                                        UUID.randomUUID()
                                                                                .toString(),
                                                                        "012345",
                                                                        true),
                                                                "h5");
                                                    }))
                            .toList();
            start.countDown();
            var responses = new java.util.ArrayList<SmsLoginResult>();
            for (var task : tasks) responses.add(task.get(30, TimeUnit.SECONDS));
            assertThat(responses.stream().map(r -> r.customer().id()).distinct()).hasSize(1);
            assertThat(responses.stream().filter(SmsLoginResult::isNewCustomer)).hasSize(1);
            assertThat(
                            db.jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM customers WHERE phone=?",
                                    Integer.class,
                                    phone))
                    .isEqualTo(1);
            db.jdbc.update("UPDATE customers SET status='disabled' WHERE phone=?", phone);
            error(
                    BusinessFailure.FORBIDDEN,
                    () ->
                            service.smsLogin(
                                    new SmsLoginCommand(
                                            phone, UUID.randomUUID().toString(), "012345", true),
                                    "h5"));
            assertThat(
                            db.jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM customers WHERE phone=?",
                                    Integer.class,
                                    phone))
                    .isEqualTo(1);
        }
    }
}
