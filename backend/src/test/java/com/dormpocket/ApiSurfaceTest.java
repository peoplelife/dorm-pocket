package com.dormpocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class ApiSurfaceTest {
    @Test
    void onlyUserEndpointsAreRegistered() throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        try (var context = new StaticWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            for (var definition : scanner.findCandidateComponents("com.dormpocket.modules")) {
                var controller = Class.forName(definition.getBeanClassName());
                var constructor = controller.getConstructors()[0];
                var dependencies = Arrays.stream(constructor.getParameterTypes())
                        .map(type -> mock(type)).toArray();
                context.getBeanFactory().registerSingleton(controller.getName(),
                        constructor.newInstance(dependencies));
            }
            context.refresh();
            var mappings = new RequestMappingHandlerMapping();
            mappings.setApplicationContext(context);
            mappings.afterPropertiesSet();

            var endpoints = mappings.getHandlerMethods().keySet();
            assertThat(endpoints).noneMatch(mapping -> mapping.getPatternValues().stream()
                    .anyMatch(path -> path.startsWith("/api/v1/admin")));
            assertThat(endpoints).hasSize(30);
            assertThat(endpoints.stream().flatMap(mapping -> mapping.getPatternValues().stream()))
                    .contains("/api/v1/auth/login", "/api/v1/products", "/api/v1/me/addresses",
                            "/api/v1/group-buys", "/api/v1/orders");
        }
    }
}
