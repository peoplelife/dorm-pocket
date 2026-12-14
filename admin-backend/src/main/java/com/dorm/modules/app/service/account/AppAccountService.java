package com.dorm.modules.app.service.account;

import com.dorm.business.account.model.AccountModels;
import com.dorm.business.account.security.AuthRateLimit;
import com.dorm.business.account.service.AccountService;
import com.dorm.modules.app.dto.account.AppAccountDtos;

import org.springframework.stereotype.Service;

/** Explicitly translates the App contract into domain commands and results. */
@Service
public class AppAccountService {
    private final AccountService accounts;
    private final AuthRateLimit limit;

    public AppAccountService(AccountService accounts, AuthRateLimit limit) {
        this.accounts = accounts;
        this.limit = limit;
    }

    public AppAccountDtos.Registered register(
            AppAccountDtos.RegisterRequest request, String source) {
        var result =
                accounts.register(
                        new AccountModels.RegisterCommand(
                                request.username(),
                                request.password(),
                                request.nickname(),
                                request.acceptedTerms()));
        return new AppAccountDtos.Registered(
                result.customerId(),
                result.username(),
                result.nickname(),
                result.phone(),
                result.hasPassword(),
                result.createdAt());
    }

    public AppAccountDtos.LoginResponse login(
            AppAccountDtos.LoginRequest request, String client, String source) {
        var result =
                accounts.login(
                        new AccountModels.LoginCommand(request.username(), request.password()),
                        client);
        return new AppAccountDtos.LoginResponse(
                customer(result.customer()), result.sessionToken(), result.expiresAt());
    }

    public void logout(String token) {
        accounts.logout(token);
    }

    public AppAccountDtos.CustomerResponse nickname(
            long id, AppAccountDtos.NicknameRequest request) {
        return customer(
                accounts.nickname(id, new AccountModels.NicknameCommand(request.nickname())));
    }

    public void password(long id, AppAccountDtos.PasswordRequest request) {
        accounts.password(
                id,
                new AccountModels.PasswordCommand(
                        request.username(),
                        request.currentPassword(),
                        request.newPassword(),
                        request.challengeId(),
                        request.code()));
    }

    public AppAccountDtos.SmsCodeResponse sendSms(
            AppAccountDtos.SmsCodeRequest request, Long id, String source) {
        var result =
                accounts.sendSms(
                        new AccountModels.SmsCodeCommand(request.phone(), request.purpose()),
                        id,
                        source);
        return new AppAccountDtos.SmsCodeResponse(
                result.challengeId(), result.expiresAt(), result.resendAfterSeconds());
    }

    public AppAccountDtos.SmsLoginResponse smsLogin(
            AppAccountDtos.SmsLoginRequest request, String client, String source) {
        limit.check(request.phone() == null ? "" : request.phone().trim(), source);
        var result =
                accounts.smsLogin(
                        new AccountModels.SmsLoginCommand(
                                request.phone(),
                                request.challengeId(),
                                request.code(),
                                request.acceptedTerms()),
                        client);
        return new AppAccountDtos.SmsLoginResponse(
                customer(result.customer()),
                result.isNewCustomer(),
                result.sessionToken(),
                result.expiresAt());
    }

    public AppAccountDtos.CustomerResponse bind(long id, AppAccountDtos.PhoneRequest request) {
        return customer(
                accounts.bind(
                        id,
                        new AccountModels.PhoneCommand(
                                request.phone(),
                                request.currentPassword(),
                                request.challengeId(),
                                request.code())));
    }

    public void changePhone(long id, AppAccountDtos.PhoneChangeRequest request, String source) {
        limit.check(Long.toString(id), source);
        accounts.changePhone(
                id,
                new AccountModels.ChangePhoneCommand(
                        request.phone(), request.challengeId(), request.code(),
                        request.currentPassword(), request.oldChallengeId(), request.oldCode()));
    }

    public void resetPassword(AppAccountDtos.PasswordResetRequest request, String source) {
        limit.check(request.phone() == null ? "" : request.phone().trim(), source);
        accounts.resetPassword(new AccountModels.ResetPasswordCommand(
                request.phone(), request.challengeId(), request.code(), request.newPassword()));
    }

    private static AppAccountDtos.CustomerResponse customer(AccountModels.CustomerDetails result) {
        return new AppAccountDtos.CustomerResponse(
                result.id(),
                result.username(),
                result.nickname(),
                result.phone(),
                result.hasPassword(),
                result.createdAt());
    }

}
