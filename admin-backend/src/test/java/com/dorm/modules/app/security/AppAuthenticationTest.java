package com.dorm.modules.app.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.service.AccountService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.shared.BusinessIds;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.atomic.AtomicInteger;

class AppAuthenticationTest {
    @Test
    void cookieDoesNotAuthenticateAndUnknownAppPathsAreProtected() throws Exception {
        var filter =
                new AppBearerFilter(
                        mock(AccountService.class), new ObjectMapper().findAndRegisterModules());
        var request = new MockHttpServletRequest("GET", "/v1/app/account");
        request.setCookies(new Cookie("dorm-session", "old-cookie"));
        var response = new MockHttpServletResponse();
        var called = new AtomicInteger();
        filter.doFilter(request, response, (input, output) -> called.incrementAndGet());
        assertThat(called).hasValue(0);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"code\":40101");
        assertThat(response.getHeader("Set-Cookie")).isNull();
    }

    @Test
    void validBearerUsesCustomerPrincipalAndCleansThreadContext() throws Exception {
        var accounts = mock(AccountService.class);
        String token = "a".repeat(43);
        when(accounts.authenticate(token)).thenReturn(new CustomerSession(7, new byte[32]));
        var filter = new AppBearerFilter(accounts, new ObjectMapper().findAndRegisterModules());
        var request = new MockHttpServletRequest("GET", "/v1/app/account");
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        filter.doFilter(
                request,
                response,
                (input, output) ->
                        assertThat(
                                        SecurityContextHolder.getContext()
                                                .getAuthentication()
                                                .getPrincipal())
                                .isInstanceOf(AppPrincipal.class));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(response.getHeader("Set-Cookie")).isNull();
    }

    @Test
    void rejectsBackendJwtAndMissingClientHeaderCannotGrantPrivileges() throws Exception {
        var accounts = mock(AccountService.class);
        var filter = new AppBearerFilter(accounts, new ObjectMapper().findAndRegisterModules());
        var request = new MockHttpServletRequest("GET", "/v1/app/account");
        request.addHeader("Authorization", "Bearer jwt.payload.signature");
        var response = new MockHttpServletResponse();
        filter.doFilter(
                request, response, (input, output) -> fail("invalid bearer reached controller"));
        assertThat(response.getStatus()).isEqualTo(401);
        verifyNoInteractions(accounts);
    }

    @Test
    void requiresExactPositiveDecimalStringIds() {
        assertThat(BusinessIds.parse("9223372036854775807")).isEqualTo(Long.MAX_VALUE);
        for (String invalid : new String[] {"0", "-1", "1e2", "1.0", " 1", "9223372036854775808"})
            assertThatThrownBy(() -> BusinessIds.parse(invalid))
                    .isInstanceOf(BusinessException.class);
    }

    @Test
    void sessionDatabaseFailureStillUsesUnifiedServiceUnavailableResponse() throws Exception {
        var accounts = mock(AccountService.class);
        String token = "b".repeat(43);
        when(accounts.authenticate(token))
                .thenThrow(
                        new org.springframework.dao.DataAccessResourceFailureException(
                                "internal database detail"));
        var request = new MockHttpServletRequest("GET", "/v1/app/account");
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        new AppBearerFilter(accounts, new ObjectMapper().findAndRegisterModules())
                .doFilter(
                        request,
                        response,
                        (input, output) -> fail("dependency failure reached controller"));
        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString())
                .contains("\"code\":50301")
                .doesNotContain("internal database detail");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
