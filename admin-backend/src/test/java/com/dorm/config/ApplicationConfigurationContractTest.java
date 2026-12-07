package com.dorm.config;

import org.junit.jupiter.api.Test;
import com.dorm.modules.ai.client.AiServiceClient;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.StandardEnvironment;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationConfigurationContractTest {
    @Test
    void defaultsToDevelopmentWithoutAnIdeEnvironmentVariable() {
        try (var context = configuration()) {
            assertThat(context.getEnvironment().getDefaultProfiles()).containsExactly("dev");
            assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
                    .contains("/dorm_pocket?");
            assertThat(context.getBean(AiServiceClient.class)).isNotNull();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"dev", "test", "prod"})
    void loadsEachMysqlEnvironmentAndAiClientWithoutExternalVariables(String profile) {
        try (var context = configuration(profile)) {
            var environment = context.getEnvironment();
            assertThat(environment.getActiveProfiles()).containsExactly(profile);
            assertThat(environment.getProperty("spring.datasource.url"))
                    .contains("/dorm_pocket?", "connectionTimeZone=UTC");
            assertThat(environment.getProperty("spring.datasource.driver-class-name"))
                    .isEqualTo("com.mysql.cj.jdbc.Driver");
            for (String key : List.of(
                    "spring.datasource.username", "spring.datasource.password",
                    "spring.data.redis.host", "spring.data.redis.port", "spring.data.redis.password",
                    "app.jwt.secret", "app.ai-rag.base-url", "app.ai-rag.service-token")) {
                assertThat(environment.getRequiredProperty(key)).doesNotContain("${");
            }
            assertThat(environment.getProperty("spring.flyway.enabled", Boolean.class)).isFalse();
            assertThat(environment.getProperty("dorm.jobs.enabled", Boolean.class)).isTrue();
            assertThat(environment.getProperty("dorm.payment.reconciliation-enabled", Boolean.class))
                    .isFalse();
            assertThat(context.getBean(AiServiceClient.class)).isNotNull();
        }
    }

    private ConfigurableApplicationContext configuration(String... profiles) {
        var application = new SpringApplication(ConfigurationOnly.class);
        application.setEnvironment(isolatedEnvironment());
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        var arguments = new ArrayList<String>();
        arguments.add("--spring.config.location=file:./src/main/resources/");
        if (profiles.length > 0) arguments.add("--spring.profiles.active=" + profiles[0]);
        return application.run(arguments.toArray(String[]::new));
    }

    @TestConfiguration(proxyBeanMethods = false)
    @Import(AiServiceClient.class)
    static class ConfigurationOnly {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    private StandardEnvironment isolatedEnvironment() {
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        return environment;
    }
}
