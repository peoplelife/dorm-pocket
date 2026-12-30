package com.dorm.modules.app.config;

import com.dorm.modules.app.security.AssistantServiceFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class AssistantSecurityConfiguration {
    @Bean @Order(-110)
    SecurityFilterChain assistantToolsSecurity(HttpSecurity http, ObjectMapper json,
            @Value("${app.ai-rag.service-token:}") String serviceToken) throws Exception {
        return http.securityMatcher("/internal/ai/assistant/**")
                .csrf(csrf -> csrf.disable()).cors(cors -> cors.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable()).securityContext(c -> c.requireExplicitSave(true))
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .addFilterBefore(new AssistantServiceFilter(serviceToken,json), AnonymousAuthenticationFilter.class).build();
    }
}
