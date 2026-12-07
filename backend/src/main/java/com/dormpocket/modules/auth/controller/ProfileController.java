package com.dormpocket.modules.auth.controller;

import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.modules.auth.dto.AuthDtos;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.service.AuthCookies;
import com.dormpocket.modules.auth.service.AuthRateLimit;
import com.dormpocket.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "本人账户")
public class ProfileController {
    private final AuthService auth;
    private final AuthCookies cookies;
    private final AuthRateLimit rateLimit;

    public ProfileController(AuthService auth, AuthCookies cookies, AuthRateLimit rateLimit) {
        this.auth = auth;
        this.cookies = cookies;
        this.rateLimit = rateLimit;
    }

    @GetMapping
    @Operation(summary = "读取当前账户资料")
    ApiResponse<AuthDtos.Profile> read(@Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal) {
        return ApiResponse.ok(auth.profile(principal.userId()));
    }

    @PatchMapping
    @Operation(summary = "修改当前账户昵称")
    ApiResponse<AuthDtos.Profile> update(@Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
                                       @Valid @RequestBody AuthDtos.UpdateProfile input) {
        return ApiResponse.ok(auth.updateProfile(principal.userId(), input));
    }

    @PutMapping("/password")
    @Operation(summary = "修改当前账户密码", description = "校验旧密码，成功后撤销全部会话并清除 Web Cookie。")
    ApiResponse<Void> password(@Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
                               @Valid @RequestBody AuthDtos.ChangePassword input, HttpServletResponse response) {
        rateLimit.check(response, "password:account:" + principal.userId(), 8);
        auth.changePassword(principal, input);
        cookies.clearSession(response);
        return ApiResponse.ok(null);
    }
}
