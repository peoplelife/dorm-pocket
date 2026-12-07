package com.dorm.modules.app.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.dorm.business.account.model.AccountModels;
import com.dorm.business.account.security.AuthRateLimit;
import com.dorm.business.account.service.AccountService;
import com.dorm.modules.app.dto.account.AppAccountDtos;

import org.junit.jupiter.api.Test;

import java.time.Instant;

class AppAccountServiceTest {
    private final AccountService accounts = mock(AccountService.class);
    private final AuthRateLimit limit = mock(AuthRateLimit.class);
    private final AppAccountService app = new AppAccountService(accounts, limit);
    private final Instant time = Instant.parse("2026-11-26T00:00:00Z");

    @Test
    void registrationPreservesRawCredentialsUntilDomainValidation() {
        var command =
                new AccountModels.RegisterCommand(" Student ", " raw secret value ", " 同学 ", true);
        when(accounts.register(command))
                .thenReturn(new AccountModels.Registered("7", "student", "同学", null, true, time));

        var result =
                app.register(
                        new AppAccountDtos.RegisterRequest(
                                command.username(),
                                command.password(),
                                command.nickname(),
                                command.acceptedTerms()),
                        "source");

        assertThat(result)
                .isEqualTo(new AppAccountDtos.Registered("7", "student", "同学", null, true, time));
        verify(accounts).register(command);
        verifyNoInteractions(limit);
    }

    @Test
    void phoneOnlySmsLoginKeepsNullableCredentialsAndCreationFlag() {
        var command = new AccountModels.SmsLoginCommand("13900000001", "challenge", "012345", true);
        var customer =
                new AccountModels.CustomerDetails("7", null, "新同学", command.phone(), false, time);
        when(accounts.smsLogin(command, "ios"))
                .thenReturn(
                        new AccountModels.SmsLoginResult(customer, true, "opaque-session", time));

        var result =
                app.smsLogin(
                        new AppAccountDtos.SmsLoginRequest(
                                command.phone(),
                                command.challengeId(),
                                command.code(),
                                command.acceptedTerms()),
                        "ios",
                        "source");

        assertThat(result.customer())
                .isEqualTo(
                        new AppAccountDtos.CustomerResponse(
                                "7", null, "新同学", command.phone(), false, time));
        assertThat(result.isNewCustomer()).isTrue();
        assertThat(result.sessionToken()).isEqualTo("opaque-session");
        assertThat(result.expiresAt()).isEqualTo(time);
        verify(limit).check(command.phone(), "source");
    }

    @Test
    void passwordSetupRetainsOptionalVerificationFieldsAndTrustedIdentity() {
        var request =
                new AppAccountDtos.PasswordRequest(
                        "student", null, "a new secret value", "challenge", "012345");

        app.password(7, request);

        verify(accounts)
                .password(
                        7,
                        new AccountModels.PasswordCommand(
                                "student", null, "a new secret value", "challenge", "012345"));
    }

    @Test
    void smsSendPassesAnonymousIdentityAndServerSourceToDomain() {
        var command = new AccountModels.SmsCodeCommand("13900000001", "login");
        when(accounts.sendSms(command, null, "source"))
                .thenReturn(new AccountModels.SmsCodeResult("challenge", time, 60));

        var result =
                app.sendSms(
                        new AppAccountDtos.SmsCodeRequest(command.phone(), command.purpose()),
                        null,
                        "source");

        assertThat(result).isEqualTo(new AppAccountDtos.SmsCodeResponse("challenge", time, 60));
        verify(accounts).sendSms(command, null, "source");
    }
}
