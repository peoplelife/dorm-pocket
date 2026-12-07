package com.dormpocket.modules.auth.service;

import com.dormpocket.common.web.ApiException;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class AuthRateLimit {
    private static final Duration WINDOW = Duration.ofMinutes(5);
    private static final int MAX_KEYS = 4096;
    private final Map<String, Window> attempts = new HashMap<>();
    private long lastSweep = System.nanoTime();

    // shortcut: bounds one process; use a shared rate-limit store before scale-out.
    public synchronized void check(HttpServletResponse response, String key, int limit) {
        long now = System.nanoTime();
        if (now - lastSweep >= Duration.ofSeconds(30).toNanos()) {
            attempts.values().removeIf(window -> now - window.expires() >= 0);
            lastSweep = now;
        }
        Window window = attempts.get(key);
        if (window == null) {
            if (attempts.size() >= MAX_KEYS) {
                reject(response, WINDOW.toSeconds());
            }
            attempts.put(key, new Window(1, now + WINDOW.toNanos()));
        } else if (now - window.expires() >= 0) {
            attempts.put(key, new Window(1, now + WINDOW.toNanos()));
        } else if (window.count() >= limit) {
            reject(response, Duration.ofNanos(window.expires() - now).toSeconds() + 1);
        } else {
            attempts.put(key, new Window(window.count() + 1, window.expires()));
        }
    }

    private void reject(HttpServletResponse response, long retryAfter) {
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "请求频率过高，请稍后重试");
    }

    private record Window(int count, long expires) {}
}
