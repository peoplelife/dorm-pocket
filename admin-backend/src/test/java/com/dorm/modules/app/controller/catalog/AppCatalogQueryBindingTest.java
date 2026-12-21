package com.dorm.modules.app.controller.catalog;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.modules.app.dto.catalog.AppCatalogDtos;
import com.dorm.modules.app.error.AppExceptionAdvice;
import com.dorm.modules.app.service.catalog.AppCatalogService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

class AppCatalogQueryBindingTest {
    private final AppCatalogService catalog = mock(AppCatalogService.class);
    private MockMvc mvc;

    @BeforeEach
    void withoutCompilerParameterNames() {
        var conversion = new DefaultFormattingConversionService();
        conversion.addConverter(new AppCatalogSortByConverter());
        mvc = MockMvcBuilders.standaloneSetup(new AppCatalogController(catalog))
                .setControllerAdvice(new AppExceptionAdvice())
                .setConversionService(conversion)
                .build();
        var adapter = mvc.getDispatcherServlet().getWebApplicationContext()
                .getBean(RequestMappingHandlerAdapter.class);
        adapter.setParameterNameDiscoverer(new ParameterNameDiscoverer() {
            @Override
            public String[] getParameterNames(Method method) {
                return null;
            }

            @Override
            public String[] getParameterNames(Constructor<?> constructor) {
                return null;
            }
        });
    }

    @Test
    void homeProductRequestBindsWithoutCompilerParameterNames() throws Exception {
        when(catalog.products(null, null, AppCatalogDtos.SortBy.DEFAULT, 1, 6))
                .thenReturn(new AppCatalogDtos.ProductPage(List.of(), 1, 6, 0));

        mvc.perform(get("/v1/app/products").param("page", "1").param("pageSize", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.pageSize").value(6));
        verify(catalog).products(null, null, AppCatalogDtos.SortBy.DEFAULT, 1, 6);
    }

    @Test
    void filteringAndBothSortModesKeepExplicitQueryValues() throws Exception {
        for (var sort : List.of(AppCatalogDtos.SortBy.SALES, AppCatalogDtos.SortBy.GROUP_PRICE)) {
            when(catalog.products("10", "海盐", sort, 2, 12))
                    .thenReturn(new AppCatalogDtos.ProductPage(List.of(), 2, 12, 0));
            mvc.perform(get("/v1/app/products")
                            .param("categoryId", "10").param("keyword", "海盐")
                            .param("sortBy", sort.value()).param("page", "2").param("pageSize", "12"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.page").value(2));
            verify(catalog).products("10", "海盐", sort, 2, 12);
        }
    }

    @Test
    void productDetailBindsPathWithoutCompilerParameterNames() throws Exception {
        when(catalog.detail(101)).thenReturn(new AppCatalogDtos.ProductDetail(
                "101", "10", "海盐薯片", null, "/chips.png", "1001", List.of()));
        mvc.perform(get("/v1/app/products/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("101"));
        verify(catalog).detail(101);
    }

    @Test
    void invalidSortAndPageStillReturnControlledBadRequest() throws Exception {
        mvc.perform(get("/v1/app/products").param("sortBy", "invalid"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40001));
        mvc.perform(get("/v1/app/products").param("page", "invalid"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(40001));
        verifyNoInteractions(catalog);
    }
}
