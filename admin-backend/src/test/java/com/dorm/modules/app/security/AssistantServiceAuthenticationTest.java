package com.dorm.modules.app.security;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

class AssistantServiceAuthenticationTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    @Test void bearerOrBackendIdentityCannotCallPrivateTools() throws Exception {
        var request = request();
        request.removeHeader("X-Service-Token");
        request.addHeader("Authorization", "Bearer " + "a".repeat(43));
        var response = new MockHttpServletResponse();
        new AssistantServiceFilter("test-service", json).doFilter(request, response, (a,b) -> fail("must reject"));
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"code\":40101");
    }
    @Test void runtimeIdentityIsSeparateFromAppPrincipalAndContextIsCleared() throws Exception {
        var response = new MockHttpServletResponse();
        var count = new AtomicInteger();
        new AssistantServiceFilter("test-service", json).doFilter(request(), response, (a,b) -> {
            assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isInstanceOf(AssistantPrincipal.class);
            assertThat(AppIdentity.optionalCustomerId()).isNull();
            count.incrementAndGet();
        });
        assertThat(count).hasValue(1);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
    @Test void wrongActorAndExpiredDeadlineAreRejectedWithoutReachingTools() throws Exception {
        var filter = new AssistantServiceFilter("test-service", json);
        var request = request(); request.removeHeader("X-Actor-Type"); request.addHeader("X-Actor-Type", "admin");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (a,b) -> fail("must reject"));
        assertThat(response.getStatus()).isEqualTo(401);
        request = request(); request.removeHeader("X-Deadline-At"); request.addHeader("X-Deadline-At", Instant.now().minusSeconds(1).toString());
        response = new MockHttpServletResponse();
        filter.doFilter(request, response, (a,b) -> fail("must reject"));
        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).contains("\"code\":50301");
    }
    private static MockHttpServletRequest request() {
        var request = new MockHttpServletRequest("POST", "/internal/ai/assistant/tools/get_current_cart");
        request.addHeader("X-Service-Token", "test-service");
        request.addHeader("X-Actor-Type", "app_customer");
        request.addHeader("X-Customer-Id", "7");
        request.addHeader("X-Client-Type", "h5");
        request.addHeader("X-Trace-Id", "assistant-test");
        request.addHeader("X-Deadline-At", Instant.now().plusSeconds(25).toString());
        return request;
    }
}
