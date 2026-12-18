package com.dorm.modules.admin.controller.management.finance;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.common.exception.GlobalExceptionHandler;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.controller.management.customer.AdminCustomerController;
import com.dorm.modules.admin.controller.management.group.AdminGroupController;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.error.ManagementExceptionAdvice;
import com.dorm.modules.admin.mapper.MenuMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;
import com.dorm.modules.admin.model.security.ActiveRole;
import com.dorm.modules.admin.model.security.MenuPermission;
import com.dorm.modules.admin.security.AdminPermissionService;
import com.dorm.modules.admin.security.JwtAuthenticationFilter;
import com.dorm.modules.admin.security.PermissionInterceptor;
import com.dorm.modules.admin.service.management.customer.AdminCustomerService;
import com.dorm.modules.admin.service.management.finance.AdminFinanceService;
import com.dorm.modules.admin.service.management.group.AdminGroupService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

class AdminFinanceControllerTest {
    private static final AuthenticatedUser ACTOR = new AuthenticatedUser(7, "clerk", List.of("clerk"));
    private final AdminFinanceService finance = mock(AdminFinanceService.class);
    private final AdminCustomerService customers = mock(AdminCustomerService.class);
    private final AdminGroupService groups = mock(AdminGroupService.class);
    private final UserRoleMapper roles = mock(UserRoleMapper.class);
    private final MenuMapper menus = mock(MenuMapper.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        when(roles.selectActiveRolesByUserId(7L)).thenReturn(List.of(new ActiveRole(2L, "clerk", "店员")));
        grant("finance:payment:read", "finance:refund:read", "customer:read", "group:read");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR, null, List.of()));
        mvc = MockMvcBuilders.standaloneSetup(new AdminFinanceController(finance), new AdminCustomerController(customers), new AdminGroupController(groups))
                .setControllerAdvice(new ManagementExceptionAdvice(), new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(JsonMapper.builder().addModule(new JavaTimeModule()).build()))
                .addInterceptors(new PermissionInterceptor(new AdminPermissionService(roles, menus))).build();
        mvc.getDispatcherServlet().getWebApplicationContext().getBean(RequestMappingHandlerAdapter.class)
                .setParameterNameDiscoverer(new ParameterNameDiscoverer() {
                    public String[] getParameterNames(Method method) { return null; }
                    public String[] getParameterNames(Constructor<?> constructor) { return null; }
                });
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void allSensitiveWritesRequireTheirSeparatePermissionEvenWithEveryReadGrant() throws Exception {
        for (var request : List.of(post("/v1/admin/refund-requests/1/review"), post("/v1/admin/refund-requests/1/execute"),
                post("/v1/admin/payments/1/reconcile"), put("/v1/admin/customers/1/status"))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{}").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110004));
        }
        verifyNoInteractions(finance, customers, groups);
    }

    @Test
    void readsBindAllNamedFiltersWithoutCompilerParameterNames() throws Exception {
        Instant from = Instant.parse("2026-12-01T00:00:00Z"), to = Instant.parse("2026-12-14T00:00:00Z");
        when(finance.payments("10", "P-1", "wechat", "processing", "unverified", from, to, 2, 6)).thenReturn(AdminPage.of(List.of(), 2, 6, 0));
        mvc.perform(get("/v1/admin/payments").param("orderId", "10").param("merchantPaymentNo", "P-1").param("provider", "wechat")
                        .param("status", "processing").param("fundingSource", "unverified").param("createdFrom", from.toString()).param("createdTo", to.toString())
                        .param("page", "2").param("pageSize", "6").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.pagination.page").value(2));
        verify(finance).payments("10", "P-1", "wechat", "processing", "unverified", from, to, 2, 6);
        when(finance.refunds("3", "10", "1", "system", "approved", null, null, 1, 20)).thenReturn(AdminPage.of(List.of(), 1, 20, 0));
        mvc.perform(get("/v1/admin/refund-requests").param("id", "3").param("orderId", "10").param("customerId", "1")
                        .param("source", "system").param("status", "approved").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(finance).refunds("3", "10", "1", "system", "approved", null, null, 1, 20);
        when(customers.list("1", "同学", "disabled", null, null, 1, 20)).thenReturn(AdminPage.of(List.of(), 1, 20, 0));
        mvc.perform(get("/v1/admin/customers").param("id", "1").param("keyword", "同学").param("status", "disabled")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        verify(customers).list("1", "同学", "disabled", null, null, 1, 20);
        when(groups.list("2", "1", "completed", null, null, 1, 20)).thenReturn(AdminPage.of(List.of(), 1, 20, 0));
        mvc.perform(get("/v1/admin/groups").param("id", "2").param("ownerCustomerId", "1").param("status", "completed")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        verify(groups).list("2", "1", "completed", null, null, 1, 20);
    }

    @Test
    void detailPathsAndWriteIdentityBindToExplicitResourceAndTrustedPrincipal() throws Exception {
        mvc.perform(get("/v1/admin/payments/10").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        mvc.perform(get("/v1/admin/refund-requests/11").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        mvc.perform(get("/v1/admin/customers/12").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        mvc.perform(get("/v1/admin/groups/13").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk());
        verify(finance).paymentDetail(ACTOR, "10"); verify(finance).refundDetail(ACTOR, "11");
        verify(customers).detail(ACTOR, "12"); verify(groups).detail(ACTOR, "13");
        grant("finance:refund:review", "finance:refund:read");
        mvc.perform(post("/v1/admin/refund-requests/11/review").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\",\"note\":null,\"stopFulfilment\":true}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        verify(finance).review(eq(ACTOR), eq("11"), argThat(r -> r.stopFulfilment() && "approve".equals(r.decision())));
    }

    @Test
    void clientCannotClaimMoneySuccessHandlerOrReplaceCustomerCredentials() throws Exception {
        grant("finance:payment:reconcile", "finance:payment:read", "finance:refund:execute", "finance:refund:review", "finance:refund:read", "customer:status", "customer:read");
        for (var request : List.of(post("/v1/admin/payments/1/reconcile"), post("/v1/admin/refund-requests/1/execute"))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"succeeded\",\"amountCents\":500}")
                            .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        }
        mvc.perform(post("/v1/admin/refund-requests/1/review").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approve\",\"stopFulfilment\":true,\"handledBy\":\"admin:1\"}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        mvc.perform(put("/v1/admin/customers/1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"disabled\",\"reason\":\"经营调整\",\"expectedUpdatedAt\":\"2026-12-14T00:00:00Z\",\"phone\":\"13900139000\"}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        verifyNoInteractions(finance, customers, groups);
    }

    @Test
    void allTwelveRoutesRequireAuthenticatedServerIdentity() throws Exception {
        for (String url : List.of("/payments", "/payments/1", "/refund-requests", "/refund-requests/1", "/customers", "/customers/1", "/groups", "/groups/1"))
            mvc.perform(get("/v1/admin" + url)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110005));
        verifyNoInteractions(finance, customers, groups);
    }

    @Test
    void isolatedWriteGrantCannotReadThroughTheMutationResponse() throws Exception {
        grant("finance:payment:reconcile", "finance:refund:execute", "finance:refund:review", "customer:status");
        for (var request : List.of(post("/v1/admin/refund-requests/1/review"), post("/v1/admin/refund-requests/1/execute"),
                post("/v1/admin/payments/1/reconcile"), put("/v1/admin/customers/1/status"))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{}").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110004));
        }
        verifyNoInteractions(finance, customers, groups);
    }

    private void grant(String... values) {
        when(menus.selectActivePermissionsForRoleIds(List.of(2L))).thenReturn(Arrays.stream(values).map(v -> new MenuPermission(v, v)).toList());
    }
}
