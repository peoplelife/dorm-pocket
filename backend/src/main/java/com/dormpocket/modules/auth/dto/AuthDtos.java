package com.dormpocket.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record Register(
            @NotNull @Schema(title = "登录账号", description = "去除首尾空白后为 4～32 位 ASCII 字母、数字或下划线；统一转小写", example = "room302") String username,
            @NotNull @Schema(title = "注册密码", description = "15～128 个字符，原样保留空格和大小写", accessMode = Schema.AccessMode.WRITE_ONLY) String password,
            @NotNull @Schema(title = "展示昵称", description = "1～64 个字符，可重复", example = "阿眠同学") String nickname) {}

    public record Login(
            @NotNull @Schema(title = "登录账号", description = "按注册时相同规则规范化", example = "room302") String username,
            @NotNull @Schema(title = "登录密码", description = "提交原密码，不自动去除空格", accessMode = Schema.AccessMode.WRITE_ONLY) String password,
            @NotNull @Schema(title = "客户端类型", description = "web 使用同源会话 Cookie，app 使用 Bearer 会话令牌", allowableValues = {"web", "app"}) String clientType) {}

    public record ChangePassword(
            @NotNull @Schema(title = "当前密码", description = "用于重新核验本人身份的现有密码", accessMode = Schema.AccessMode.WRITE_ONLY) String currentPassword,
            @NotNull @Schema(title = "新密码", description = "15～128 个字符；成功后全部旧会话失效", accessMode = Schema.AccessMode.WRITE_ONLY) String newPassword) {}

    public record UpdateProfile(
            @NotNull @Schema(title = "展示昵称", description = "1～64 个字符", example = "阿眠同学") String nickname) {}

    public record User(
            @Schema(title = "用户 ID", description = "用户主键，十进制字符串", example = "101") String id,
            @Schema(title = "登录账号", description = "已规范化的小写登录账号") String username,
            @Schema(title = "展示昵称", description = "对其他用户可见的昵称") String nickname,
            @Schema(title = "账户角色", description = "由服务端分配的角色", allowableValues = {"student", "operator", "courier"}) String role) {}

    public record Profile(
            @Schema(title = "用户 ID", description = "用户主键，十进制字符串", example = "101") String id,
            @Schema(title = "登录账号", description = "已规范化的小写登录账号") String username,
            @Schema(title = "展示昵称", description = "对其他用户可见的昵称") String nickname,
            @Schema(title = "账户角色", description = "由服务端分配的角色", allowableValues = {"student", "operator", "courier"}) String role,
            @Schema(title = "联系电话", description = "仅本人资料可读；未设置时为 null，不用于登录") String phone) {}

    public record Session(
            @Schema(title = "登录用户", description = "当前登录的用户概要") User user,
            @Schema(title = "会话到期时间", description = "UTC ISO 8601 时间", example = "2026-11-21T07:00:00Z") Instant expiresAt,
            @JsonInclude(JsonInclude.Include.NON_NULL)
            @Schema(title = "App 会话令牌", description = "仅 App 登录成功时返回一次；Web 登录响应没有此字段") String sessionToken) {}

}
