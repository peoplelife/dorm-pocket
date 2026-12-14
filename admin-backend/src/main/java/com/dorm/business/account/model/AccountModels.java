package com.dorm.business.account.model;

import java.time.Instant;

/** Account commands and results shared by client entry points. */
public final class AccountModels {
    private AccountModels() {}

    public record RegisterCommand(
            String username, String password, String nickname, Boolean acceptedTerms) {}

    public record LoginCommand(String username, String password) {}

    public record NicknameCommand(String nickname) {}

    public record PasswordCommand(
            String username,
            String currentPassword,
            String newPassword,
            String challengeId,
            String code) {}

    public record SmsCodeCommand(String phone, String purpose) {}

    public record SmsLoginCommand(
            String phone, String challengeId, String code, Boolean acceptedTerms) {}

    public record PhoneCommand(
            String phone, String currentPassword, String challengeId, String code) {}

    public record ChangePhoneCommand(
            String phone,
            String challengeId,
            String code,
            String currentPassword,
            String oldChallengeId,
            String oldCode) {}

    public record ResetPasswordCommand(
            String phone, String challengeId, String code, String newPassword) {}

    public record CustomerDetails(
            String id,
            String username,
            String nickname,
            String phone,
            boolean hasPassword,
            Instant createdAt) {}

    public record Registered(
            String customerId,
            String username,
            String nickname,
            String phone,
            boolean hasPassword,
            Instant createdAt) {}

    public record LoginResult(CustomerDetails customer, String sessionToken, Instant expiresAt) {}

    public record SmsLoginResult(
            CustomerDetails customer,
            boolean isNewCustomer,
            String sessionToken,
            Instant expiresAt) {}

    public record SmsCodeResult(String challengeId, Instant expiresAt, int resendAfterSeconds) {}
}
