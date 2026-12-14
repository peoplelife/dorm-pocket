package com.dorm.modules.app.controller.account;

import static com.dorm.modules.app.dto.account.AppAccountDtos.*;

import com.dorm.common.response.Result;
import com.dorm.modules.app.security.AppBearerFilter;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.account.AppAccountService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App账户", description = "客户注册、两种登录、Bearer会话及个人资料")
public class AppAccountController {
    private final AppAccountService accounts;

    public AppAccountController(AppAccountService accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "AC01 注册账号密码客户", description = "创建普通客户，不自动登录；账号规范化后唯一")
    public Result<Registered> register(
            @Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        return Result.ok(accounts.register(body, request.getRemoteAddr()), AppWeb.trace(request));
    }

    @PostMapping("/auth/login")
    @Operation(summary = "AC02 账号密码登录", description = "H5/iOS/Android均返回非空sessionToken，不签发Cookie")
    public Result<LoginResponse> login(
            @Valid @RequestBody LoginRequest body,
            @Parameter(description = "当前端：h5、ios、android", required = true)
                    @RequestHeader("X-Client-Type")
                    String client,
            HttpServletRequest request) {
        return Result.ok(
                accounts.login(body, client, request.getRemoteAddr()), AppWeb.trace(request));
    }

    @PostMapping("/auth/logout")
    @Operation(summary = "AC03 退出当前会话", description = "撤销Bearer会话，重复或无令牌退出也成功")
    public Result<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            HttpServletRequest request) {
        accounts.logout(AppBearerFilter.token(authorization));
        return Result.ok(null, AppWeb.trace(request));
    }

    @PatchMapping("/account")
    @Operation(summary = "AC04 修改本人昵称")
    public Result<CustomerResponse> nickname(
            @Valid @RequestBody NicknameRequest body, HttpServletRequest request) {
        return Result.ok(accounts.nickname(AppIdentity.customerId(), body), AppWeb.trace(request));
    }

    @PutMapping("/account/password")
    @Operation(summary = "AC05 首次设置账号密码或修改密码", description = "成功撤销全部旧会话，不返回新令牌")
    public Result<Void> password(
            @Valid @RequestBody PasswordRequest body, HttpServletRequest request) {
        accounts.password(AppIdentity.customerId(), body);
        return Result.ok(null, AppWeb.trace(request));
    }

    @PostMapping("/auth/sms-codes")
    @Operation(
            summary = "AC06 发送短信验证码",
            description = "login/reset_password公开；bind_phone/set_password/change_phone需要客户会话；短信未配置50302")
    public Result<SmsCodeResponse> smsCode(
            @Valid @RequestBody SmsCodeRequest body, HttpServletRequest request) {
        return Result.ok(
                accounts.sendSms(body, AppIdentity.optionalCustomerId(), request.getRemoteAddr()),
                AppWeb.trace(request));
    }

    @PostMapping("/auth/sms-login")
    @Operation(summary = "AC07 验证码登录", description = "已有手机号登录原客户，新号码验证后自动注册并登录；三端Bearer")
    public Result<SmsLoginResponse> smsLogin(
            @Valid @RequestBody SmsLoginRequest body,
            @Parameter(description = "当前端：h5、ios、android", required = true)
                    @RequestHeader("X-Client-Type")
                    String client,
            HttpServletRequest request) {
        return Result.ok(
                accounts.smsLogin(body, client, request.getRemoteAddr()), AppWeb.trace(request));
    }

    @PutMapping("/account/phone")
    @Operation(summary = "AC08 首次绑定手机号", description = "验证当前密码及bind_phone验证码，不合并账户或更换已有手机号")
    public Result<CustomerResponse> phone(
            @Valid @RequestBody PhoneRequest body, HttpServletRequest request) {
        return Result.ok(accounts.bind(AppIdentity.customerId(), body), AppWeb.trace(request));
    }

    @PatchMapping("/account/phone")
    @Operation(summary = "AC09 换绑手机号", description = "验证当前密码或原号码验证码及新号验证码，不合并账户；成功撤销全部会话")
    public Result<Void> changePhone(
            @Valid @RequestBody PhoneChangeRequest body, HttpServletRequest request) {
        accounts.changePhone(AppIdentity.customerId(), body, request.getRemoteAddr());
        return Result.ok(null, AppWeb.trace(request));
    }

    @PostMapping("/auth/password-reset")
    @Operation(summary = "AC10 手机验证码重置密码", description = "仅限已绑定号码且已设置账号密码的客户；成功撤销全部会话，不签发令牌")
    public Result<Void> resetPassword(
            @Valid @RequestBody PasswordResetRequest body, HttpServletRequest request) {
        accounts.resetPassword(body, request.getRemoteAddr());
        return Result.ok(null, AppWeb.trace(request));
    }
}
