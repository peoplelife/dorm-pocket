package com.dorm.modules.app.config;

import com.dorm.business.account.service.AccountService;
import com.dorm.common.response.Result;
import com.dorm.modules.app.security.AppBearerFilter;
import com.dorm.modules.app.web.AppWeb;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class AppSecurityConfiguration {
    @Bean
    @Order(-100)
    SecurityFilterChain appSecurity(
            HttpSecurity http,
            AccountService accounts,
            ObjectMapper json,
            @Value("${dorm.app.allowed-origins:}") List<String> origins)
            throws Exception {
        return http.securityMatcher("/v1/app/**")
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(cors(origins)))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .securityContext(context -> context.requireExplicitSave(true))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .addFilterBefore(
                        new AppBearerFilter(accounts, json), AnonymousAuthenticationFilter.class)
                .exceptionHandling(
                        errors ->
                                errors.authenticationEntryPoint(
                                        (request, response, error) -> {
                                            response.setStatus(401);
                                            response.setContentType("application/json");
                                            response.setCharacterEncoding("UTF-8");
                                            json.writeValue(
                                                    response.getOutputStream(),
                                                    Result.fail(
                                                            40101,
                                                            "登录已失效，请重新登录",
                                                            null,
                                                            AppWeb.trace(request)));
                                        }))
                .build();
    }

    private CorsConfigurationSource cors(List<String> origins) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(
                origins.stream().filter(s -> !s.isBlank() && !"*".equals(s)).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "X-Client-Type",
                        "Idempotency-Key",
                        "X-Assistant-Conversation-Id",
                        "X-Assistant-Message-Id",
                        "X-Assistant-Action",
                        "X-Trace-Id"));
        config.setExposedHeaders(List.of("X-Trace-Id", "Retry-After"));
        config.setAllowCredentials(false);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/v1/app/**", config);
        return source;
    }
}
