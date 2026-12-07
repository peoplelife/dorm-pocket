package com.dorm.business.account.security;

import com.dorm.business.error.BusinessException;

import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

@Component
public class Passwords {
    private final Argon2PasswordEncoder encoder =
            Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final String dummy = encoder.encode("dorm dummy password not a login");
    private static final Set<String> COMMON =
            Set.of(
                    "password123456789",
                    "123456789012345",
                    "1234567890123456",
                    "12345678901234567890",
                    "qwertyuiopasdfgh",
                    "passwordpassword",
                    "passwordpasswordpassword",
                    "iloveyouiloveyou",
                    "adminadminadmin",
                    "111111111111111",
                    "000000000000000");

    public void validateNew(String password) {
        validateNew(password, "newPassword");
    }

    private void validateNew(String password, String field) {
        int length = password == null ? 0 : password.codePointCount(0, password.length());
        if (length < 15 || length > 128) throw BusinessException.field(field, "密码须为15至128个字符");
        if (COMMON.contains(password.toLowerCase(Locale.ROOT))
                || password.codePoints().distinct().limit(2).count() < 2)
            throw BusinessException.field(field, "请勿使用常见或重复字符密码");
    }

    public String encode(String password) {
        validateNew(password);
        return encoder.encode(password);
    }

    public String encode(String password, String field) {
        validateNew(password, field);
        return encoder.encode(password);
    }

    public boolean matches(String password, String hash) {
        if (password == null || password.codePointCount(0, password.length()) > 128) return false;
        boolean result = encoder.matches(password, hash == null ? dummy : hash);
        return hash != null && result;
    }
}
