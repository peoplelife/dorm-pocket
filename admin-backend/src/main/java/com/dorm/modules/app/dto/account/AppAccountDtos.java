package com.dorm.modules.app.dto.account;

import com.dorm.modules.app.web.AppInput;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.*;

import java.time.Instant;

public final class AppAccountDtos {
    private AppAccountDtos() {}

    @Schema(name = "AppRegisterRequest", description = "账号密码注册请求")
    public record RegisterRequest(
            @NotNull
                    @Schema(
                            description = "登录账号，trim后4至32位ASCII字母/数字/下划线",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String username,
            @NotNull
                    @Schema(
                            description = "密码，15至128个Unicode字符，不trim",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String password,
            @NotNull
                    @Schema(
                            description = "展示昵称，trim后1至64字符",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String nickname,
            @NotNull
                    @AssertTrue
                    @Schema(
                            description = "已阅读并同意协议，必须为true",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    Boolean acceptedTerms)
            implements AppInput {}

    @Schema(name = "AppPasswordLoginRequest", description = "账号密码登录请求")
    public record LoginRequest(
            @NotNull
                    @Schema(
                            description = "登录账号，同注册规范化",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String username,
            @NotNull
                    @Schema(
                            description = "原样密码，不trim，最多128字符",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String password)
            implements AppInput {}

    @Schema(name = "AppNicknameRequest", description = "修改本人昵称请求")
    public record NicknameRequest(
            @NotNull
                    @Schema(
                            description = "新昵称，trim后1至64字符",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String nickname)
            implements AppInput {}

    @Schema(name = "AppPasswordUpdateRequest", description = "首次设置账号密码或验证旧密码后修改")
    public record PasswordRequest(
            @Schema(description = "首次设置时必填登录账号；已有密码时禁止传") String username,
            @Schema(description = "已有密码时必填原密码；首次设置禁止传") String currentPassword,
            @NotNull
                    @Schema(
                            description = "新密码，15至128个Unicode字符",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String newPassword,
            @Schema(description = "首次设置时的set_password短信校验ID") String challengeId,
            @Schema(description = "首次设置时六位验证码字符串，保留前导0") String code)
            implements AppInput {}

    @Schema(name = "AppSmsCodeRequest", description = "请求指定用途短信验证码")
    public record SmsCodeRequest(
            @NotNull
                    @Schema(description = "中国大陆11位手机号", requiredMode = Schema.RequiredMode.REQUIRED)
                    String phone,
            @NotNull
                    @Schema(
                            description = "验证码用途：login、bind_phone、set_password、change_phone、reset_password",
                            allowableValues = {
                                "login", "bind_phone", "set_password", "change_phone", "reset_password"
                            },
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String purpose)
            implements AppInput {}

    @Schema(name = "AppSmsLoginRequest", description = "验证码登录，新号码验证后自动注册")
    public record SmsLoginRequest(
            @NotNull
                    @Schema(
                            description = "本次验证的11位手机号",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String phone,
            @NotNull
                    @Schema(
                            description = "login用途短信校验UUID",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String challengeId,
            @NotNull
                    @Schema(description = "6位数字验证码字符串", requiredMode = Schema.RequiredMode.REQUIRED)
                    String code,
            @NotNull
                    @AssertTrue
                    @Schema(
                            description = "同意协议；新号码将自动注册",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    Boolean acceptedTerms)
            implements AppInput {}

    @Schema(name = "AppPhoneBindRequest", description = "验证密码和短信后首次绑定手机号")
    public record PhoneRequest(
            @NotNull
                    @Schema(description = "待绑定的11位手机号", requiredMode = Schema.RequiredMode.REQUIRED)
                    String phone,
            @NotNull @Schema(description = "当前密码，原样验证", requiredMode = Schema.RequiredMode.REQUIRED)
                    String currentPassword,
            @NotNull
                    @Schema(
                            description = "bind_phone用途短信校验UUID",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String challengeId,
            @NotNull
                    @Schema(description = "6位数字验证码字符串", requiredMode = Schema.RequiredMode.REQUIRED)
                    String code)
            implements AppInput {}

    @Schema(name = "AppPhoneChangeRequest", description = "核验当前身份和新号码后换绑手机号，成功撤销全部会话")
    public record PhoneChangeRequest(
            @NotNull
                    @Schema(description = "新的11位手机号，不得等于原号码", requiredMode = Schema.RequiredMode.REQUIRED)
                    String phone,
            @NotNull
                    @Schema(description = "新手机号的change_phone短信校验UUID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String challengeId,
            @NotNull
                    @Schema(description = "新号码6位数字验证码字符串，保留前导0", requiredMode = Schema.RequiredMode.REQUIRED)
                    String code,
            @Schema(description = "已有密码账号必填当前密码，原样验证；无密码账号禁止传")
                    String currentPassword,
            @Schema(description = "无密码账号必填原绑定号码的change_phone短信校验UUID；已有密码账号禁止传")
                    String oldChallengeId,
            @Schema(description = "无密码账号必填原号码6位验证码；已有密码账号禁止传")
                    String oldCode)
            implements AppInput {}

    @Schema(name = "AppPasswordResetRequest", description = "使用已绑定手机号验证码重置已有账号密码，不注册或自动登录")
    public record PasswordResetRequest(
            @NotNull
                    @Schema(description = "本人已绑定的11位手机号", requiredMode = Schema.RequiredMode.REQUIRED)
                    String phone,
            @NotNull
                    @Schema(description = "reset_password用途短信校验UUID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String challengeId,
            @NotNull
                    @Schema(description = "6位数字验证码字符串，保留前导0", requiredMode = Schema.RequiredMode.REQUIRED)
                    String code,
            @NotNull
                    @Schema(description = "新密码，15至128个Unicode字符，不trim", requiredMode = Schema.RequiredMode.REQUIRED)
                    String newPassword)
            implements AppInput {}

    @Schema(name = "AppCustomer", description = "客户本人资料；不包含密码、哈希或权限")
    public record CustomerResponse(
            @Schema(description = "客户ID，十进制字符串", requiredMode = Schema.RequiredMode.REQUIRED)
                    String id,
            @Schema(description = "登录账号；手机号新账户可空", nullable = true) String username,
            @Schema(description = "展示昵称", requiredMode = Schema.RequiredMode.REQUIRED)
                    String nickname,
            @Schema(description = "本人已验证手机号；未绑定可空", nullable = true) String phone,
            @Schema(description = "是否已经设置账号密码", requiredMode = Schema.RequiredMode.REQUIRED)
                    boolean hasPassword,
            @Schema(description = "注册时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
                    Instant createdAt) {}

    @Schema(name = "AppRegistrationResponse", description = "账号密码注册结果，不含会话")
    public record Registered(
            @Schema(description = "新客户ID，十进制字符串", requiredMode = Schema.RequiredMode.REQUIRED)
                    String customerId,
            @Schema(description = "规范化后的账号", requiredMode = Schema.RequiredMode.REQUIRED)
                    String username,
            @Schema(description = "昵称", requiredMode = Schema.RequiredMode.REQUIRED)
                    String nickname,
            @Schema(description = "尚未绑定手机号，固定null", nullable = true) String phone,
            @Schema(description = "固定true", requiredMode = Schema.RequiredMode.REQUIRED)
                    boolean hasPassword,
            @Schema(description = "注册成功时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
                    Instant createdAt) {}

    @Schema(name = "AppPasswordLoginResponse", description = "客户资料及三端统一Bearer会话")
    public record LoginResponse(
            @Schema(description = "当前客户本人资料", requiredMode = Schema.RequiredMode.REQUIRED)
                    CustomerResponse customer,
            @Schema(
                            description = "三端统一非空Bearer会话令牌，只在本次登录返回",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String sessionToken,
            @Schema(description = "会话截止时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
                    Instant expiresAt) {}

    @Schema(name = "AppSmsLoginResponse", description = "验证码登录结果及是否自动注册")
    public record SmsLoginResponse(
            @Schema(description = "当前客户本人资料", requiredMode = Schema.RequiredMode.REQUIRED)
                    CustomerResponse customer,
            @Schema(description = "本次是否自动注册客户", requiredMode = Schema.RequiredMode.REQUIRED)
                    boolean isNewCustomer,
            @Schema(description = "三端统一非空Bearer会话令牌", requiredMode = Schema.RequiredMode.REQUIRED)
                    String sessionToken,
            @Schema(description = "会话截止时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
                    Instant expiresAt) {}

    @Schema(name = "AppSmsCodeResponse", description = "渠道已接受发送后的校验标识及有效时间，不含验证码")
    public record SmsCodeResponse(
            @Schema(description = "短信校验UUID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String challengeId,
            @Schema(description = "验证码到期时间，UTC", requiredMode = Schema.RequiredMode.REQUIRED)
                    Instant expiresAt,
            @Schema(description = "重发冷却秒数", requiredMode = Schema.RequiredMode.REQUIRED)
                    int resendAfterSeconds) {}
}
