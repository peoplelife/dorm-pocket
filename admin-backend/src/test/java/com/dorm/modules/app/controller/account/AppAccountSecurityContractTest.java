package com.dorm.modules.app.controller.account;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.business.account.model.AccountModels;
import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.security.AuthRateLimit;
import com.dorm.business.account.service.AccountService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.modules.app.config.AppJsonConfiguration;
import com.dorm.modules.app.error.AppExceptionAdvice;
import com.dorm.modules.app.security.AppBearerFilter;
import com.dorm.modules.app.service.account.AppAccountService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.ArrayList;

class AppAccountSecurityContractTest {
    private static final String TOKEN = "a".repeat(43);
    private final AccountService accounts = mock(AccountService.class);
    private final AuthRateLimit limit = mock(AuthRateLimit.class);
    private MockMvc mvc;

    @BeforeEach
    void open() {
        var json = new ObjectMapper().findAndRegisterModules();
        var converters = new ArrayList<HttpMessageConverter<?>>();
        converters.add(new MappingJackson2HttpMessageConverter(json));
        new AppJsonConfiguration(json).extendMessageConverters(converters);
        mvc = MockMvcBuilders.standaloneSetup(new AppAccountController(
                        new AppAccountService(accounts, limit)))
                .setControllerAdvice(new AppExceptionAdvice())
                .setMessageConverters(converters.toArray(HttpMessageConverter<?>[]::new))
                .addFilters(new AppBearerFilter(accounts, json))
                .build();
        when(accounts.authenticate(TOKEN)).thenReturn(new CustomerSession(7, new byte[32]));
    }

    @Test
    void anonymousResetPreservesLeadingZeroAndReturnsWrappedNullWithoutCookie() throws Exception {
        mvc.perform(post("/v1/app/auth/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13900000001","challengeId":"challenge","code":"012345",
                                 "newPassword":" raw reset secret with spaces "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(header().doesNotExist("Set-Cookie"));
        verify(accounts).resetPassword(new AccountModels.ResetPasswordCommand(
                "13900000001", "challenge", "012345", " raw reset secret with spaces "));
        verify(limit).check(eq("13900000001"), anyString());
    }

    @Test
    void changingPhoneRequiresBearerAndUsesOnlyTrustedCustomerIdentity() throws Exception {
        String body = """
                {"phone":"13900000002","challengeId":"new-challenge","code":"012345",
                 "currentPassword":" raw current secret "}
                """;
        mvc.perform(patch("/v1/app/account/phone")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        mvc.perform(patch("/v1/app/account/phone")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(accounts).changePhone(7, new AccountModels.ChangePhoneCommand(
                "13900000002", "new-challenge", "012345", " raw current secret ", null, null));
        verify(limit).check(eq("7"), anyString());
    }

    @Test
    void phoneOnlyChangeRetainsOldPhoneVerificationFields() throws Exception {
        mvc.perform(patch("/v1/app/account/phone")
                        .header("Authorization", "Bearer " + TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"phone":"13900000002","challengeId":"new-challenge","code":"012345",
                                 "oldChallengeId":"old-challenge","oldCode":"001234"}
                                """))
                .andExpect(status().isOk());
        verify(accounts).changePhone(7, new AccountModels.ChangePhoneCommand(
                "13900000002", "new-challenge", "012345", null, "old-challenge", "001234"));
    }

    @Test
    void resetRejectsOverpostingAndNumericCodeAndRequiresNewPassword() throws Exception {
        for (String body : new String[] {
                """
                        {"phone":"13900000001","challengeId":"challenge","code":123456,
                         "newPassword":"a correct reset secret"}
                        """,
                """
                        {"phone":"13900000001","challengeId":"challenge","code":"012345",
                         "newPassword":"a correct reset secret","customerId":"8"}
                        """,
                """
                        {"phone":"13900000001","challengeId":"challenge","code":"012345"}
                        """
        }) {
            mvc.perform(post("/v1/app/auth/password-reset")
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(40001));
        }
        verifyNoInteractions(limit);
        verify(accounts, never()).resetPassword(any());
    }

    @Test
    void resetThrottleRejectsBeforePasswordMutation() throws Exception {
        doThrow(BusinessException.of(BusinessFailure.RATE_LIMITED))
                .when(limit).check(anyString(), anyString());
        mvc.perform(post("/v1/app/auth/password-reset")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"phone":"13900000001","challengeId":"challenge","code":"012345",
                                 "newPassword":"a correct reset secret"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(42901))
                .andExpect(header().string("Retry-After", "60"));
        verify(accounts, never()).resetPassword(any());
    }

    @Test
    void resetCodeUsesTheSamePublicSmsContractAndDoesNotReturnAnyCode() throws Exception {
        when(accounts.sendSms(new AccountModels.SmsCodeCommand("13900000001", "reset_password"),
                null, "127.0.0.1"))
                .thenReturn(new AccountModels.SmsCodeResult("opaque-challenge",
                        Instant.parse("2026-12-11T04:00:00Z"), 60));
        mvc.perform(post("/v1/app/auth/sms-codes")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"phone":"13900000001","purpose":"reset_password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.challengeId").value("opaque-challenge"))
                .andExpect(jsonPath("$.data.code").doesNotExist())
                .andExpect(jsonPath("$.data.credentialStamp").doesNotExist());
    }
}
