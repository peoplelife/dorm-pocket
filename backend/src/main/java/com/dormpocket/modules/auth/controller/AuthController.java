package com.dormpocket.modules.auth.controller;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.modules.auth.dto.AuthDtos;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthRateLimit;
import com.dormpocket.modules.auth.service.AuthService;
import com.dormpocket.modules.auth.service.CredentialsPolicy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "账户认证")
public class AuthController {
    private final AuthService auth;
    private final AuthCookies cookies;
    private final AuthRateLimit rateLimit;

    public AuthController(AuthService auth, AuthCookies cookies, AuthRateLimit rateLimit) {
        this.auth = auth;
        this.cookies = cookies;
        this.rateLimit = rateLimit;
    }

    @PostMapping("/register")
    @Operation(summary = "注册学生账户", description = "注册成功后需另行登录。")
    ResponseEntity<ApiResponse<AuthDtos.User>> register(@Valid @RequestBody AuthDtos.Register input,
                                                        HttpServletRequest request, HttpServletResponse response) {
        rateLimit.check(response, "credentials:global", 250);
        rateLimit.check(response, "register:source:" + request.getRemoteAddr(), 8);
        return ResponseEntity.created(URI.create("/api/v1/me")).body(ApiResponse.ok(auth.register(input)));
    }

    @PostMapping("/login")
    @Operation(summary = "使用账号和密码登录", description = "Web 通过 Cookie 建立会话；仅 App 登录响应包含 sessionToken。")
    ApiResponse<AuthDtos.Session> login(@Valid @RequestBody AuthDtos.Login input,
                                       @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
                                       HttpServletRequest request, HttpServletResponse response) {
        String webSession = cookies.sessionCookie(request);
        boolean web = switch (input.clientType()) {
            case "web" -> true;
            case "app" -> false;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "clientType 必须为 web 或 app");
        };
        if (web) {
            if (request.getHeader(HttpHeaders.AUTHORIZATION) != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Web 登录不得携带 Bearer 令牌");
            }
        } else if (webSession != null || AuthCookies.browserRequest(request)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "浏览器须使用 Web 登录");
        }

        rateLimit.check(response, "credentials:global", 250);
        rateLimit.check(response, "login:source:" + request.getRemoteAddr(), 40);
        rateLimit.check(response, "login:account:" + CredentialsPolicy.username(input.username()), 8);
        AuthDtos.Session issued = auth.login(input);
        if (!web) {
            return ApiResponse.ok(issued);
        }
        auth.logout(principal);
        cookies.startSession(response, issued.sessionToken(), AuthService.SESSION_AGE);
        return ApiResponse.ok(new AuthDtos.Session(issued.user(), issued.expiresAt(), null));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "撤销当前会话。会话已撤销或已清除时可以重复提交。")
    ApiResponse<Void> logout(@Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
                             HttpServletResponse response) {
        auth.logout(principal);
        cookies.clearSession(response);
        return ApiResponse.ok(null);
    }
}
