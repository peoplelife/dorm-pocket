package com.dorm.modules.admin.controller.management.catalog;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.common.exception.GlobalExceptionHandler;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.catalog.AdminCatalogDtos;
import com.dorm.modules.admin.error.ManagementExceptionAdvice;
import com.dorm.modules.admin.mapper.MenuMapper;
import com.dorm.modules.admin.mapper.UserRoleMapper;
import com.dorm.modules.admin.model.security.ActiveRole;
import com.dorm.modules.admin.model.security.MenuPermission;
import com.dorm.modules.admin.security.AdminPermissionService;
import com.dorm.modules.admin.security.JwtAuthenticationFilter;
import com.dorm.modules.admin.security.PermissionInterceptor;
import com.dorm.modules.admin.service.management.catalog.AdminCatalogService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;

class AdminCatalogControllerTest {
    private static final AuthenticatedUser ACTOR = new AuthenticatedUser(7, "clerk", List.of("clerk"));
    private final AdminCatalogService catalog = mock(AdminCatalogService.class);
    private final UserRoleMapper userRoles = mock(UserRoleMapper.class);
    private final MenuMapper menus = mock(MenuMapper.class);
    private MockMvc mvc;

    @BeforeEach
    void mvcWithoutCompilerNames() {
        when(userRoles.selectActiveRolesByUserId(7L)).thenReturn(List.of(new ActiveRole(2L, "clerk", "店员")));
        grant("catalog:category:read", "catalog:product:read");
        mvc = MockMvcBuilders.standaloneSetup(new AdminCatalogController(catalog))
                .setControllerAdvice(new ManagementExceptionAdvice(), new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(JsonMapper.builder().addModule(new JavaTimeModule()).build()))
                .addInterceptors(new PermissionInterceptor(new AdminPermissionService(userRoles, menus)))
                .build();
        var adapter = mvc.getDispatcherServlet().getWebApplicationContext().getBean(RequestMappingHandlerAdapter.class);
        adapter.setParameterNameDiscoverer(new ParameterNameDiscoverer() {
            public String[] getParameterNames(Method method) { return null; }
            public String[] getParameterNames(Constructor<?> constructor) { return null; }
        });
    }

    @Test
    void queryAndDetailBindingsPreserveExplicitFiltersWithoutCompilerNames() throws Exception {
        var category = new AdminCatalogDtos.Category("10", "饮品", null, 2, false, Instant.EPOCH, Instant.EPOCH);
        when(catalog.categories("饮", false, 2, 6)).thenReturn(AdminPage.of(List.of(category), 2, 6, 7));
        mvc.perform(get("/v1/admin/categories").param("name", "饮").param("enabled", "false")
                        .param("page", "2").param("pageSize", "6").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.list[0].id").value("10"))
                .andExpect(jsonPath("$.data.pagination.totalPages").value(2));
        var detail = new AdminCatalogDtos.ProductDetail("101", "10", "饮品", "咖啡", null, null, "draft", 0,
                Instant.EPOCH, Instant.EPOCH, null, List.of(), List.of("update", "activate", "createVariant"));
        when(catalog.detail("101")).thenReturn(detail);
        mvc.perform(get("/v1/admin/products/101").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value("101"));
        when(catalog.products("咖", "10", "draft", 1, 20)).thenReturn(AdminPage.of(List.of(), 1, 20, 0));
        mvc.perform(get("/v1/admin/products").param("name", "咖").param("categoryId", "10").param("status", "draft")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.pagination.pageSize").value(20));
        verify(catalog).products("咖", "10", "draft", 1, 20);
    }

    @Test
    void readOnlyClerkCannotCreateEditChangeStatusOrVariantMetadata() throws Exception {
        for (var request : List.of(post("/v1/admin/categories"), patch("/v1/admin/categories/1"),
                post("/v1/admin/products"), patch("/v1/admin/products/1"), put("/v1/admin/products/1/status"),
                post("/v1/admin/products/1/variants"), patch("/v1/admin/variants/10"), put("/v1/admin/variants/10/enabled"))) {
            mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{}")
                            .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110004));
        }
        verifyNoInteractions(catalog);
    }

    @Test
    void rejectsStockFieldsAndInvalidMissingFieldsBeforeWritingMetadata() throws Exception {
        grant("catalog:variant:update");
        mvc.perform(patch("/v1/admin/variants/10").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"原味\",\"priceCents\":500,\"groupPriceCents\":null,\"expectedUpdatedAt\":\"2026-12-14T00:00:00Z\",\"onHandQuantity\":999}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        mvc.perform(patch("/v1/admin/variants/10").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"原味\",\"priceCents\":0}").requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        verifyNoInteractions(catalog);
    }

    @Test
    void rejectsFractionalPricesAndNumericIdsRatherThanCoercingThem() throws Exception {
        grant("catalog:variant:update", "catalog:product:create");
        mvc.perform(patch("/v1/admin/variants/10").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"原味\",\"priceCents\":500.5,\"expectedUpdatedAt\":\"2026-12-14T00:00:00Z\"}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        mvc.perform(post("/v1/admin/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\":10,\"name\":\"咖啡\",\"sortOrder\":0}")
                        .requestAttr(JwtAuthenticationFilter.USER_ATTRIBUTE, ACTOR))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        verifyNoInteractions(catalog);
    }

    @Test
    void anonymousManagementReadRequiresTrustedIdentity() throws Exception {
        mvc.perform(get("/v1/admin/products")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110005));
        verifyNoInteractions(catalog);
    }

    private void grant(String... permissions) {
        when(menus.selectActivePermissionsForRoleIds(List.of(2L)))
                .thenReturn(java.util.Arrays.stream(permissions).map(p -> new MenuPermission(p, p)).toList());
    }
}
