package com.dorm.modules.admin.security;

import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.util.regex.Pattern;

/** Admin passwords use Argon2id; legacy plaintext must be migrated before login. */
public final class AdminPasswords {
    private static final Argon2PasswordEncoder ENCODER =
            Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private static final Pattern ENCODED = Pattern.compile(
            "\\$argon2id\\$v=19\\$m=[0-9]+,t=[0-9]+,p=[0-9]+\\$[A-Za-z0-9+/]{22,}\\$[A-Za-z0-9+/]{43,}");

    private AdminPasswords() {}

    public static String hash(String password) {
        return ENCODER.encode(password);
    }

    public static boolean matches(String password, String stored) {
        if (password == null || !isEncoded(stored)) return false;
        try {
            return ENCODER.matches(password, stored);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public static boolean isEncoded(String value) {
        return value != null && ENCODED.matcher(value).matches();
    }
}
