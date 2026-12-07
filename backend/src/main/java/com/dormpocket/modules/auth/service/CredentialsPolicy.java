package com.dormpocket.modules.auth.service;

import com.dormpocket.common.web.ApiException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

public final class CredentialsPolicy {
    private static final Pattern USERNAME = Pattern.compile("[a-zA-Z0-9_]{4,32}");

    private CredentialsPolicy() {}

    public static String username(String value) {
        String normalized = value == null ? "" : value.strip();
        if (!USERNAME.matcher(normalized).matches()) {
            throw invalid("账号需为 4～32 位 ASCII 字母、数字或下划线");
        }
        return normalized.toLowerCase(Locale.ROOT);
    }

    public static String nickname(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > 64) {
            throw invalid("昵称需为 1～64 个字符");
        }
        return normalized;
    }

    public static String newPassword(String value) {
        int length = value == null ? 0 : value.codePointCount(0, value.length());
        if (length < 15 || length > 128 || hasUnpairedSurrogate(value)) {
            throw invalid("密码需为 15～128 个有效字符");
        }
        return value;
    }

    public static boolean canCheckPassword(String value) {
        return value != null && !value.isEmpty() && value.codePointCount(0, value.length()) <= 128
                && !hasUnpairedSurrogate(value);
    }

    private static boolean hasUnpairedSurrogate(String value) {
        return value.codePoints().anyMatch(code -> code >= 0xd800 && code <= 0xdfff);
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
