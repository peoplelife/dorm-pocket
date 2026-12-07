package com.dormpocket.config;

import com.dormpocket.common.web.ApiErrors;
import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessionFilter extends OncePerRequestFilter {
    static final String INVALID_SESSION = SessionFilter.class.getName() + ".invalid";
    private final AuthService auth;
    private final AuthCookies cookies;
    private final ApiErrors errors;

    SessionFilter(AuthService auth, AuthCookies cookies, ApiErrors errors) {
        this.auth = auth;
        this.cookies = cookies;
        this.errors = errors;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            authenticate(request);
        } catch (ApiException ex) {
            errors.write(request, response, ex.status(), ex.code(), ex.getMessage());
            return;
        } catch (DataAccessException ex) {
            errors.write(request, response, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "认证服务暂不可用");
            return;
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request) {
        String session = cookies.sessionCookie(request);
        String authorization = singleHeader(request, HttpHeaders.AUTHORIZATION);
        if (authorization != null && session != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "不能同时发送会话 Cookie 与 Bearer 令牌");
        }

        String token = session;
        if (authorization != null) {
            token = authorization.regionMatches(true, 0, "Bearer ", 0, 7) ? authorization.substring(7) : "";
            if (!AuthCookies.isToken(token)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "登录状态已失效");
            }
        }
        if (token == null) {
            return;
        }
        SessionPrincipal principal = auth.authenticate(token);
        if (principal == null) {
            request.setAttribute(INVALID_SESSION, true);
            return;
        }
        var identity = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + principal.role())));
        SecurityContextHolder.getContext().setAuthentication(identity);
    }

    private static String singleHeader(HttpServletRequest request, String name) {
        List<String> values = Collections.list(request.getHeaders(name));
        if (values.size() > 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请求含有重复认证头");
        }
        return values.isEmpty() ? null : values.getFirst();
    }
}
