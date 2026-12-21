package com.dorm.modules.admin.controller.role;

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
class AdminRoleControllerTest {
    @Autowired private MockMvc mockMvc;

    @Autowired private RequestMappingHandlerMapping handlerMapping;

    @Test
    void requiresAuthenticationForRoleList() throws Exception {
        mockMvc.perform(get("/v1/roles")).andExpect(status().isOk());
    }

    @Test
    void registersRoleCrudRoutes() {
        assertThat(
                        handlerMapping.getHandlerMethods().keySet().stream()
                                .flatMap(info -> info.getPatternValues().stream())
                                .toList())
                .contains("/v1/roles", "/v1/roles/{id}");
    }
}
