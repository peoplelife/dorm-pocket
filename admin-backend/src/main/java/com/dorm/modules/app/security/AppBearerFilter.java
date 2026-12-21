package com.dorm.modules.app.security;

import com.dorm.business.account.model.CustomerSession;
import com.dorm.business.account.service.AccountService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.common.response.Result;
import com.dorm.modules.app.error.AppError;
import com.dorm.modules.app.web.AppWeb;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class AppBearerFilter extends OncePerRequestFilter {
    private final AccountService accounts;
    private final ObjectMapper json;

    public AppBearerFilter(AccountService accounts, ObjectMapper json) {
        this.accounts = accounts;
        this.json = json;
    }

    public static String token(String authorization) {
        if (authorization == null || !authorization.matches("(?i)Bearer [A-Za-z0-9_-]{43}"))
            return null;
        return authorization.substring(7);
    }

    public static boolean publicRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length()),
                method = request.getMethod();
        if ("OPTIONS".equals(method)) return true;
        if ("POST".equals(method)
                && List.of(
                                "/v1/app/auth/register",
                                "/v1/app/auth/login",
                                "/v1/app/auth/logout",
                                "/v1/app/auth/sms-codes",
                                "/v1/app/auth/sms-login",
                                "/v1/app/auth/password-reset",
                                "/v1/app/variants/batch-query")
                        .contains(path)) return true;
        return "GET".equals(method)
                && (List.of("/v1/app/shop", "/v1/app/categories", "/v1/app/products").contains(path)
                        || path.matches("/v1/app/products/[^/]+")
                        || path.matches("/v1/app/group-invitations/[^/]+"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String authorization = request.getHeader("Authorization"), token = token(authorization);
        try {
            CustomerSession session;
            try {
                session = token == null ? null : accounts.authenticate(token);
            } catch (org.springframework.dao.DataAccessException error) {
                throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
            }
            if (session == null && !publicRequest(request)) {
                write(request, response, BusinessException.of(BusinessFailure.SESSION_EXPIRED));
                return;
            }
            if (session != null)
                SecurityContextHolder.getContext()
                        .setAuthentication(
                                new UsernamePasswordAuthenticationToken(
                                        new AppPrincipal(session.customerId(), session.tokenHash()),
                                        null,
                                        List.of()));
            chain.doFilter(request, response);
        } catch (BusinessException error) {
            write(request, response, error);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void write(
            HttpServletRequest request, HttpServletResponse response, BusinessException error)
            throws IOException {
        response.setStatus(AppError.from(error.reason()).status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(
                response.getOutputStream(),
                Result.fail(
                        AppError.from(error.reason()).code(),
                        error.getMessage(),
                        error.details(),
                        AppWeb.trace(request)));
    }
}
