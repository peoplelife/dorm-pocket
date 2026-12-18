package com.dorm.modules.admin.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.modules.admin.security.JwtAuthenticationFilter;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;
import java.util.Map;

class AdminFailureAuditFilterTest {
    @Test
    void compoundPermissionsSelectTheFinancialWriteActionRegardlessOfReadGrantPosition() throws Exception {
        var actor = new AuthenticatedUser(7, "reviewer", List.of("manager"));
        for (String[] sample : List.of(
                new String[] {"payment", "finance.payment.reconcile", "payment"},
                new String[] {"refund", "finance.refund.execute", "refund_request"})) {
            var audit = mock(AdminAuditService.class);
            var request = new MockHttpServletRequest("POST", "/v1/admin/example/41");
            request.setAttribute(JwtAuthenticationFilter.USER_ATTRIBUTE, actor);
            request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
                    new HandlerMethod(new CompoundPermissionHandler(), CompoundPermissionHandler.class.getDeclaredMethod(sample[0])));
            request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "41"));

            new AdminFailureAuditFilter(audit, new ObjectMapper()).doFilter(request, new MockHttpServletResponse(),
                    (incoming, outgoing) -> {
                        outgoing.setContentType("application/json");
                        outgoing.getWriter().write("{\"success\":false,\"code\":110004}");
                    });

            verify(audit).failed(actor, sample[1], sample[2], "41", "操作未成功，请查询原对象核对当前状态", "result.110004");
        }
    }

    private static class CompoundPermissionHandler {
        @Permission({"finance:payment:read", "finance:payment:reconcile"})
        public void payment() {}

        @Permission({"finance:refund:read", "finance:refund:execute"})
        public void refund() {}
    }
}
