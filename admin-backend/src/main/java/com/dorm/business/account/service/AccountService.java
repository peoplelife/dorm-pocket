package com.dorm.business.account.service;

import static com.dorm.business.account.model.AccountModels.*;

import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.entity.CustomerEntity;
import com.dorm.business.account.entity.NewCustomerEntity;
import com.dorm.business.account.mapper.AccountMapper;
import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.security.Passwords;
import com.dorm.business.account.security.Tokens;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.*;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class AccountService {
    private final AccountMapper accounts;
    private final Passwords passwords;
    private final SmsService sms;
    private final TransactionTemplate tx;
    private final AuthProperties settings;

    public AccountService(
            AccountMapper accounts,
            Passwords passwords,
            SmsService sms,
            org.springframework.transaction.PlatformTransactionManager transactions,
            AuthProperties settings) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.sms = sms;
        this.tx = new TransactionTemplate(transactions);
        this.settings = settings;
    }

    public Registered register(RegisterCommand request) {
        if (!Boolean.TRUE.equals(request.acceptedTerms()))
            throw BusinessException.field("acceptedTerms", "请先阅读并同意协议");
        String username = username(request.username()),
                nickname = text(request.nickname(), "nickname", 64);
        String hash = passwords.encode(request.password(), "password");
        var row = new NewCustomerEntity();
        row.username = username;
        row.passwordHash = hash;
        row.nickname = nickname;
        row.createdAt = now();
        try {
            tx.executeWithoutResult(status -> accounts.insert(row));
        } catch (DuplicateKeyException error) {
            throw BusinessException.of(BusinessFailure.USERNAME_TAKEN);
        }
        return new Registered(
                row.id.toString(), username, nickname, null, true, instant(row.createdAt));
    }

    public LoginResult login(LoginCommand request, String client) {
        client(client);
        String name = username(request.username());
        var found = accounts.username(name);
        if (found == null) {
            passwords.matches(request.password(), null);
            throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
        }
        return tx.execute(
                status -> {
                    var customer = accounts.lock(found.id());
                    boolean matches =
                            passwords.matches(
                                    request.password(),
                                    customer == null ? null : customer.passwordHash());
                    if (!matches) throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
                    active(customer);
                    return issue(customer, client);
                });
    }

    public CustomerSession authenticate(String token) {
        if (!Tokens.valid(token)) return null;
        return accounts.authenticate(Tokens.hash(token), now());
    }

    public void logout(String token) {
        if (Tokens.valid(token))
            tx.executeWithoutResult(status -> accounts.revoke(Tokens.hash(token), now()));
    }

    public CustomerDetails nickname(long id, NicknameCommand request) {
        String name = text(request.nickname(), "nickname", 64);
        return tx.execute(
                status -> {
                    var row = active(accounts.lock(id));
                    accounts.nickname(id, name, now());
                    return new CustomerDetails(
                            Long.toString(id),
                            row.username(),
                            name,
                            row.phone(),
                            row.passwordHash() != null,
                            instant(row.createdAt()));
                });
    }

    public void password(long id, PasswordCommand request) {
        passwords.validateNew(request.newPassword());
        var initial = tx.execute(status -> active(accounts.lock(id)));
        boolean first = initial.passwordHash() == null;
        String name = null;
        if (first) {
            if (request.currentPassword() != null)
                throw BusinessException.field("currentPassword", "首次设置不接受旧密码");
            name = username(request.username());
            sms.verify(request.challengeId(), initial.phone(), "set_password", id, request.code());
        } else {
            if (request.username() != null
                    || request.challengeId() != null
                    || request.code() != null)
                throw BusinessException.of(BusinessFailure.INVALID_INPUT);
            if (!passwords.matches(request.currentPassword(), initial.passwordHash()))
                throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
            if (passwords.matches(request.newPassword(), initial.passwordHash()))
                throw BusinessException.field("newPassword", "新密码不能与旧密码相同");
        }
        String finalName = name, hash = passwords.encode(request.newPassword());
        try {
            tx.executeWithoutResult(
                    status -> {
                        var row = active(accounts.lock(id));
                        if ((row.passwordHash() == null) != first)
                            throw BusinessException.of(BusinessFailure.ACCOUNT_ALREADY_CONFIGURED);
                        if (!first
                                && !passwords.matches(
                                        request.currentPassword(), row.passwordHash()))
                            throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
                        accounts.password(id, first ? finalName : row.username(), hash, now());
                        accounts.revokeAll(id, now());
                    });
        } catch (DuplicateKeyException error) {
            throw BusinessException.of(BusinessFailure.USERNAME_TAKEN);
        }
    }

    public SmsCodeResult sendSms(SmsCodeCommand request, Long id, String source) {
        String phone = phone(request.phone()), purpose = request.purpose();
        if (!List.of("login", "bind_phone", "set_password", "change_phone", "reset_password")
                .contains(purpose))
            throw BusinessException.field("purpose", "验证码用途不正确");
        if ("reset_password".equals(purpose)) {
            // Send the same response for registered and unknown numbers; never create an account.
            return sms.send(phone, purpose, null, source, credentialStamp(accounts.phone(phone)));
        }
        Long owner = null;
        String stamp = null;
        if (!"login".equals(purpose)) {
            if (id == null) throw BusinessException.of(BusinessFailure.SESSION_EXPIRED);
            var row = tx.execute(status -> active(accounts.lock(id)));
            if ("bind_phone".equals(purpose) && (row.phone() != null || row.passwordHash() == null))
                throw BusinessException.of(BusinessFailure.ACCOUNT_ALREADY_CONFIGURED);
            if ("set_password".equals(purpose)
                    && (row.passwordHash() != null || !phone.equals(row.phone())))
                throw BusinessException.of(BusinessFailure.ACCOUNT_ALREADY_CONFIGURED);
            if ("change_phone".equals(purpose)) {
                if (row.phone() == null)
                    throw BusinessException.field("phone", "请先完成首次手机号绑定");
                stamp = credentialStamp(row);
            }
            owner = id;
        }
        return stamp == null
                ? sms.send(phone, purpose, owner, source)
                : sms.send(phone, purpose, owner, source, stamp);
    }

    public SmsLoginResult smsLogin(SmsLoginCommand request, String client) {
        client(client);
        if (!Boolean.TRUE.equals(request.acceptedTerms()))
            throw BusinessException.field("acceptedTerms", "请先阅读并同意协议");
        String phone = phone(request.phone());
        sms.verify(request.challengeId(), phone, "login", null, request.code());
        try {
            return smsLoginTransaction(phone, client);
        } catch (DuplicateKeyException race) {
            return smsLoginTransaction(phone, client);
        }
    }

    private SmsLoginResult smsLoginTransaction(String phone, String client) {
        return tx.execute(
                status -> {
                    var customer = accounts.phone(phone);
                    boolean created = customer == null;
                    if (created) {
                        var row = new NewCustomerEntity();
                        row.phone = phone;
                        row.nickname = "新同学";
                        row.createdAt = now();
                        accounts.insert(row);
                        customer = accounts.lock(row.id);
                    } else customer = accounts.lock(customer.id());
                    active(customer);
                    // A phone change may commit while this login waits for the customer lock.
                    if (!phone.equals(customer.phone()))
                        throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
                    var session = issue(customer, client);
                    return new SmsLoginResult(
                            session.customer(),
                            created,
                            session.sessionToken(),
                            session.expiresAt());
                });
    }

    public CustomerDetails bind(long id, PhoneCommand request) {
        String phone = phone(request.phone());
        var initial = tx.execute(status -> active(accounts.lock(id)));
        if (initial.phone() != null || initial.passwordHash() == null)
            throw BusinessException.of(BusinessFailure.ACCOUNT_ALREADY_CONFIGURED);
        if (!passwords.matches(request.currentPassword(), initial.passwordHash()))
            throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
        sms.verify(request.challengeId(), phone, "bind_phone", id, request.code());
        try {
            return tx.execute(
                    status -> {
                        var row = active(accounts.lock(id));
                        if (row.phone() != null || row.passwordHash() == null)
                            throw BusinessException.of(BusinessFailure.ACCOUNT_ALREADY_CONFIGURED);
                        if (!passwords.matches(request.currentPassword(), row.passwordHash()))
                            throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
                        accounts.bind(id, phone, now());
                        return new CustomerDetails(
                                Long.toString(id),
                                row.username(),
                                row.nickname(),
                                phone,
                                true,
                                instant(row.createdAt()));
                    });
        } catch (DuplicateKeyException error) {
            throw BusinessException.of(BusinessFailure.PHONE_TAKEN);
        }
    }

    public void changePhone(long id, ChangePhoneCommand request) {
        String phone = phone(request.phone());
        var initial = tx.execute(status -> active(accounts.lock(id)));
        if (initial.phone() == null || phone.equals(initial.phone()))
            throw BusinessException.field("phone", "请填写与当前绑定号码不同的新手机号");
        String stamp = credentialStamp(initial);
        if (initial.passwordHash() != null) {
            if (request.oldChallengeId() != null || request.oldCode() != null)
                throw BusinessException.of(BusinessFailure.INVALID_INPUT);
            if (!passwords.matches(request.currentPassword(), initial.passwordHash()))
                throw BusinessException.of(BusinessFailure.INVALID_CREDENTIALS);
        } else {
            if (request.currentPassword() != null)
                throw BusinessException.of(BusinessFailure.INVALID_INPUT);
            sms.verify(request.oldChallengeId(), initial.phone(), "change_phone", id,
                    request.oldCode(), stamp);
        }
        sms.verify(request.challengeId(), phone, "change_phone", id, request.code(), stamp);
        try {
            tx.executeWithoutResult(status -> {
                var current = active(accounts.lock(id));
                if (!Objects.equals(stamp, credentialStamp(current)))
                    throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
                var now = now();
                accounts.bind(id, phone, now);
                accounts.revokeAll(id, now);
            });
        } catch (DuplicateKeyException error) {
            throw BusinessException.of(BusinessFailure.PHONE_TAKEN);
        }
    }

    public void resetPassword(ResetPasswordCommand request) {
        String phone = phone(request.phone());
        passwords.validateNew(request.newPassword());
        var initial = accounts.phone(phone);
        String stamp = credentialStamp(initial);
        sms.verify(request.challengeId(), phone, "reset_password", null, request.code(), stamp);
        if (!resettable(initial))
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
        if (passwords.matches(request.newPassword(), initial.passwordHash()))
            throw BusinessException.field("newPassword", "新密码不能与旧密码相同");
        String hash = passwords.encode(request.newPassword());
        tx.executeWithoutResult(status -> {
            var current = accounts.lock(initial.id());
            if (!resettable(current) || !Objects.equals(stamp, credentialStamp(current)))
                throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
            var now = now();
            accounts.password(current.id(), current.username(), hash, now);
            accounts.revokeAll(current.id(), now);
        });
    }

    private static boolean resettable(CustomerEntity row) {
        return row != null && "active".equals(row.status())
                && row.phone() != null && row.username() != null && row.passwordHash() != null;
    }

    private static String credentialStamp(CustomerEntity row) {
        if (row == null) return Tokens.digestHex("unregistered account");
        return Tokens.digestHex(row.id() + "\n" + row.username() + "\n" + row.passwordHash()
                + "\n" + row.phone() + "\n" + row.status() + "\n" + row.updatedAt());
    }

    private LoginResult issue(CustomerEntity row, String client) {
        String token = Tokens.create();
        LocalDateTime now = now(), expiry = now.plusSeconds(settings.getSessionLifetimeSeconds());
        accounts.session(row.id(), Tokens.hash(token), client, expiry, now);
        return new LoginResult(customer(row), token, instant(expiry));
    }

    private static CustomerDetails customer(CustomerEntity row) {
        return new CustomerDetails(
                Long.toString(row.id()),
                row.username(),
                row.nickname(),
                row.phone(),
                row.passwordHash() != null,
                instant(row.createdAt()));
    }

    private static CustomerEntity active(CustomerEntity row) {
        if (row == null) throw BusinessException.of(BusinessFailure.SESSION_EXPIRED);
        if (!"active".equals(row.status())) throw BusinessException.of(BusinessFailure.FORBIDDEN);
        return row;
    }

    public static String client(String value) {
        if (value == null || !List.of("h5", "ios", "android").contains(value))
            throw BusinessException.field("X-Client-Type", "当前端必须为h5、ios或android");
        return value;
    }

    private static String username(String value) {
        if (value == null) throw BusinessException.field("username", "请输入账号");
        String name = value.trim().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{4,32}"))
            throw BusinessException.field("username", "账号须为4至32位字母、数字或下划线");
        return name;
    }

    private static String phone(String value) {
        String result = value == null ? "" : value.trim();
        if (!result.matches("1[3-9][0-9]{9}"))
            throw BusinessException.field("phone", "请输入11位中国大陆手机号");
        return result;
    }

    private static String text(String value, String field, int max) {
        String result = value == null ? "" : value.trim();
        if (result.isEmpty() || result.codePointCount(0, result.length()) > max)
            throw BusinessException.field(field, "内容长度不正确");
        return result;
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static Instant instant(LocalDateTime time) {
        return time.toInstant(ZoneOffset.UTC);
    }
}
