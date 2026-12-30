package com.dorm.modules.app.security;

import com.dorm.business.error.BusinessException;
import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.web.AppWeb;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class AssistantServiceFilter extends OncePerRequestFilter {
    private final String serviceToken;
    private final ObjectMapper json;
    public AssistantServiceFilter(String serviceToken, ObjectMapper json) { this.serviceToken=serviceToken; this.json=json; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String token = request.getHeader("X-Service-Token");
        if (serviceToken == null || serviceToken.isBlank() || token == null || !MessageDigest.isEqual(serviceToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))
                || !"app_customer".equals(request.getHeader("X-Actor-Type"))) {
            reject(request,response,401,40101,"内部服务身份验证失败"); return;
        }
        AssistantPrincipal principal;
        try {
            long customerId = BusinessIds.parse(request.getHeader("X-Customer-Id"));
            String client = request.getHeader("X-Client-Type");
            String trace = request.getHeader("X-Trace-Id");
            String deadlineText = request.getHeader("X-Deadline-At");
            if (client == null || !Set.of("h5","ios","android").contains(client) || trace == null || !trace.matches("[A-Za-z0-9._:-]{1,128}")
                    || deadlineText == null || !deadlineText.endsWith("Z")) throw new IllegalArgumentException();
            Instant deadline = Instant.parse(deadlineText);
            if (!deadline.isAfter(Instant.now())) { reject(request,response,503,50301,"助手回复超时，请稍后再试"); return; }
            principal = new AssistantPrincipal(customerId,client,trace,deadline);
        } catch (IllegalArgumentException | java.time.DateTimeException | BusinessException e) { reject(request,response,400,40001,"内部请求参数不正确"); return; }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        SecurityContextHolder.setContext(context);
        try { chain.doFilter(request,response); } finally { SecurityContextHolder.clearContext(); }
    }
    private void reject(HttpServletRequest request,HttpServletResponse response,int status,int code,String message) throws IOException {
        response.setStatus(status); response.setCharacterEncoding("UTF-8"); response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), Result.fail(code,message,null,AppWeb.trace(request)));
    }
}
