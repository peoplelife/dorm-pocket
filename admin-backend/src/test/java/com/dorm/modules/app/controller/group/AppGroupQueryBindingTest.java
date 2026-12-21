package com.dorm.modules.app.controller.group;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.modules.app.dto.group.AppGroupDtos;
import com.dorm.modules.app.error.AppExceptionAdvice;
import com.dorm.modules.app.security.AppPrincipal;
import com.dorm.modules.app.service.group.AppGroupService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

class AppGroupQueryBindingTest {
    private final AppGroupService groups = mock(AppGroupService.class);
    private MockMvc mvc;

    @BeforeEach
    void withoutCompilerParameterNames() {
        mvc = MockMvcBuilders.standaloneSetup(new AppGroupController(groups))
                .setControllerAdvice(new AppExceptionAdvice())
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
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new AppPrincipal(7, new byte[32]), null, List.of()));
    }

    @AfterEach
    void clearIdentity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listBindsQueryParametersWithoutCompilerParameterNames() throws Exception {
        when(groups.page(7, "history", 2, 10))
                .thenReturn(new AppGroupDtos.Page(List.of(), 2, 10, 0));

        mvc.perform(get("/v1/app/groups")
                        .param("scope", "history")
                        .param("page", "2")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.page").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(10));

        verify(groups).page(7, "history", 2, 10);
    }
}
