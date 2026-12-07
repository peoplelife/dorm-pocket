package com.dormpocket.config;

import com.dormpocket.common.web.ApiErrors;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, AuthService auth, AuthCookies cookies, ApiErrors errors) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/store",
                                "/api/v1/service-locations", "/api/v1/categories", "/api/v1/products", "/api/v1/products/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/logout").permitAll()
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, ex) -> {
                            boolean expired = Boolean.TRUE.equals(request.getAttribute(SessionFilter.INVALID_SESSION));
                            errors.write(request, response, HttpStatus.UNAUTHORIZED,
                                    expired ? "SESSION_EXPIRED" : "AUTH_REQUIRED", expired ? "登录状态已失效" : "请先登录");
                        })
                        .accessDeniedHandler((request, response, ex) ->
                                errors.write(request, response, HttpStatus.FORBIDDEN, "FORBIDDEN", "无权执行此操作")))
                .addFilterBefore(new SessionFilter(auth, cookies, errors), AnonymousAuthenticationFilter.class)
                .build();
    }
}
