package com.dormpocket.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {
    static final String KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String id = UUID.randomUUID().toString();
        request.setAttribute(KEY, id);
        response.setHeader("X-Request-Id", id);
        MDC.put(KEY, id);
        try {
            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/v1/")) {
                response.setHeader("Cache-Control", "no-store");
            }
            chain.doFilter(request, response);
        } finally {
            MDC.remove(KEY);
        }
    }
}
