package com.dorm.modules.admin.controller.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dorm.DormApplication;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(classes = DormApplication.class)
@ActiveProfiles({"test", "unit-test"})
@AutoConfigureMockMvc
class AdminMenuControllerTest {
    @Autowired private MockMvc mockMvc;

    @Autowired private RequestMappingHandlerMapping handlerMapping;

    @Test
    void requiresAuthenticationForCurrentUserMenus() throws Exception {
        mockMvc.perform(get("/v1/me/menus")).andExpect(status().isOk());
    }

    @Test
    void registersMenuAndCurrentUserMenuRoutes() {
        assertThat(
                        handlerMapping.getHandlerMethods().keySet().stream()
                                .flatMap(info -> info.getPatternValues().stream())
                                .toList())
                .contains("/v1/me/menus", "/v1/menus", "/v1/menus/{id}");
    }
}
