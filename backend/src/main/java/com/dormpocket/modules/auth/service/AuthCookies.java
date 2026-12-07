package com.dormpocket.modules.auth.service;

import com.dormpocket.common.web.ApiException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AuthCookies {
    public static final String SESSION_COOKIE = "__Host-dorm-session";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();
    private static final Pattern TOKEN = Pattern.compile("[a-zA-Z0-9_-]{43}");
    private final boolean secure;
    private final String sessionCookieName;

    public AuthCookies(@Value("${dorm-pocket.auth.cookie-secure:true}") boolean secure) {
        this.secure = secure;
        this.sessionCookieName = secure ? SESSION_COOKIE : "dorm-session";
    }

    public String sessionCookie(HttpServletRequest request) { return cookie(request, sessionCookieName); }

    public static String randomToken() {
        return BASE64.encodeToString(randomBytes());
    }

    private static byte[] randomBytes() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    public void startSession(HttpServletResponse response, String token, Duration maxAge) {
        set(response, sessionCookieName, token, maxAge);
    }

    public void clearSession(HttpServletResponse response) {
        set(response, sessionCookieName, "", Duration.ZERO);
    }

    public static String cookie(HttpServletRequest request, String name) {
        String value = null;
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (name.equals(cookie.getName())) {
                    if (value != null) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请求包含重复会话凭据");
                    }
                    value = cookie.getValue();
                }
            }
        }
        return value;
    }

    public static boolean isToken(String value) {
        return value != null && TOKEN.matcher(value).matches();
    }

    public static boolean browserRequest(HttpServletRequest request) {
        return request.getHeader("Origin") != null || request.getHeader("Referer") != null
                || request.getHeader("Sec-Fetch-Site") != null || request.getHeader("Sec-Fetch-Mode") != null;
    }

    private void set(HttpServletResponse response, String name, String value, Duration age) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).httpOnly(true)
                .secure(secure).sameSite("Lax").path("/").maxAge(age).build().toString());
    }
}
