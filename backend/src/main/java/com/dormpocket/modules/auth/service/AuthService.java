package com.dormpocket.modules.auth.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.auth.dto.AuthDtos;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.entity.Account;
import com.dormpocket.modules.auth.entity.NewAccount;
import com.dormpocket.modules.auth.mapper.AuthMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    public static final Duration SESSION_AGE = Duration.ofHours(24);
    private final AuthMapper mapper;
    private final PasswordEncoder passwords;
    private final CompromisedPasswordChecker breachCheck;
    private final String dummyHash;

    public AuthService(AuthMapper mapper, PasswordEncoder passwords, CompromisedPasswordChecker breachCheck) {
        this.mapper = mapper;
        this.passwords = passwords;
        this.breachCheck = breachCheck;
        dummyHash = passwords.encode(AuthCookies.randomToken());
    }

    @Transactional
    public AuthDtos.User register(AuthDtos.Register input) {
        String username = CredentialsPolicy.username(input.username());
        String nickname = CredentialsPolicy.nickname(input.nickname());
        String password = checkedNewPassword(input.password());
        NewAccount account = new NewAccount(username, nickname, passwords.encode(password));
        try {
            mapper.insertAccount(account);
        } catch (DuplicateKeyException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_TAKEN", "该账号已被使用");
        }
        return new AuthDtos.User(account.getId().toString(), username, nickname, "student");
    }

    @Transactional
    public AuthDtos.Session login(AuthDtos.Login input) {
        String username = CredentialsPolicy.username(input.username());
        Account account = mapper.accountForLogin(username);
        boolean usablePassword = CredentialsPolicy.canCheckPassword(input.password());
        String password = usablePassword ? input.password() : "";
        boolean valid = passwords.matches(password, account == null ? dummyHash : account.passwordHash());
        if (!valid || !usablePassword || account == null || !"active".equals(account.status())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "账号或密码错误");
        }
        String token = AuthCookies.randomToken();
        Instant expiresAt = Instant.now().plus(SESSION_AGE);
        mapper.insertSession(account.id(), hashToken(token), expiresAt);
        return new AuthDtos.Session(user(account), expiresAt, token);
    }

    public SessionPrincipal authenticate(String token) {
        return AuthCookies.isToken(token) ? mapper.findSession(hashToken(token)) : null;
    }

    @Transactional
    public void logout(SessionPrincipal principal) {
        if (principal != null) {
            mapper.revokeSession(principal.sessionId());
        }
    }

    @Transactional
    public void changePassword(SessionPrincipal principal, AuthDtos.ChangePassword input) {
        Account account = mapper.lockAccount(principal.userId());
        if (account == null || !"active".equals(account.status())
                || mapper.lockActiveSession(principal.sessionId(), principal.userId()) == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "登录状态已失效");
        }
        if (!CredentialsPolicy.canCheckPassword(input.currentPassword())
                || !passwords.matches(input.currentPassword(), account.passwordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "账号或密码错误");
        }
        String nextPassword = checkedNewPassword(input.newPassword());
        mapper.updatePassword(principal.userId(), passwords.encode(nextPassword));
        mapper.revokeUserSessions(principal.userId());
    }

    public AuthDtos.Profile profile(long userId) {
        AuthDtos.Profile profile = mapper.findProfile(userId);
        if (profile == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "登录状态已失效");
        }
        return profile;
    }

    @Transactional
    public AuthDtos.Profile updateProfile(long userId, AuthDtos.UpdateProfile input) {
        if (mapper.updateNickname(userId, CredentialsPolicy.nickname(input.nickname())) != 1) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "登录状态已失效");
        }
        return profile(userId);
    }

    public static String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Session hashing unavailable", ex);
        }
    }

    private String checkedNewPassword(String password) {
        CredentialsPolicy.newPassword(password);
        if (breachCheck.check(password).isCompromised()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "该密码已出现在公开泄露记录中，请换一个密码");
        }
        return password;
    }

    private AuthDtos.User user(Account account) {
        return new AuthDtos.User(Long.toString(account.id()), account.username(), account.nickname(), account.role());
    }
}
