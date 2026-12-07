package com.dormpocket.modules.auth.service;

import com.dormpocket.common.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PasswordBreachCheck implements CompromisedPasswordChecker {
    private static final Pattern ENTRY = Pattern.compile("[A-F0-9]{35}:[0-9]{1,12}");
    private final RestClient client;

    public PasswordBreachCheck() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(2));
        client = RestClient.builder().requestFactory(factory)
                .baseUrl("https://api.pwnedpasswords.com/range")
                .defaultHeader("Add-Padding", "true")
                .defaultHeader("User-Agent", "DormPocket/0.1")
                .build();
    }

    @Override
    public CompromisedPasswordDecision check(String password) {
        String hash;
        try {
            // SHA-1 is used only for the public password range protocol; storage uses Argon2id.
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(password.getBytes(StandardCharsets.UTF_8));
            hash = HexFormat.of().withUpperCase().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Password range hashing unavailable", ex);
        }

        String body;
        try {
            body = client.get().uri("/{prefix}", hash.substring(0, 5)).retrieve().body(String.class);
        } catch (RestClientException ex) {
            throw unavailable();
        }
        if (body == null || body.isBlank()) {
            throw unavailable();
        }
        List<String> lines = body.lines().toList();
        if (lines.stream().anyMatch(line -> !ENTRY.matcher(line).matches())) {
            throw unavailable();
        }
        String suffix = hash.substring(5);
        boolean compromised = lines.stream()
                .anyMatch(line -> line.startsWith(suffix) && Long.parseLong(line.substring(36)) > 0);
        return new CompromisedPasswordDecision(compromised);
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "密码安全核验暂不可用，请稍后重试");
    }
}
