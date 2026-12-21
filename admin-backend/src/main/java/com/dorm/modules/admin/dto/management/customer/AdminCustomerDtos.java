package com.dorm.modules.admin.dto.management.customer;

import com.dorm.business.error.BusinessException;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class AdminCustomerDtos {
    private AdminCustomerDtos() {}

    @Schema(description = "客户状态调整；不提供改绑、改密或账号合并")
    public record StatusChange(
            @Schema(description = "必填，实际客户状态active或disabled")
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotNull @Pattern(regexp = "active|disabled") String status,
            @Schema(description = "必填原因，1～240字符且非空白")
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 240) String reason,
            @Schema(description = "必填，上次读取的UTC更新时间，原样回传微秒") @NotNull Instant expectedUpdatedAt) {
        @JsonAnySetter public void unknown(String name, JsonNode ignored) {
            throw BusinessException.field(name, "不支持的客户操作字段");
        }
    }

    @Schema(description = "客户经营基础资料，默认脱敏，不含账号凭据")
    public record CustomerSummary(
            @Schema(description = "客户ID，非空正整数字符串") String id,
            @Schema(description = "密码登录账号，可空", nullable = true) String username,
            @Schema(description = "昵称，非空") String nickname,
            @Schema(description = "已验证手机号，默认仅显示前三/后四位，可空", nullable = true) String phone,
            @Schema(description = "实际客户状态active/disabled") String status,
            @Schema(description = "UTC注册时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空") Instant updatedAt) {}

    public record OrderBrief(
            @Schema(description = "订单ID，正整数字符串") String id,
            @Schema(description = "订单生命周期pending_payment/processing/completed/closed") String lifecycleStatus,
            @Schema(description = "订单应付金额，非负整数分") int totalCents,
            @Schema(description = "UTC下单时间") Instant createdAt) {}

    public record GroupBrief(
            @Schema(description = "拼单ID，正整数字符串") String id,
            @Schema(description = "open/locked/completed/expired/cancelled") String status,
            @Schema(description = "UTC开团时间") Instant createdAt) {}

    public record CustomerDetail(
            @Schema(description = "脱敏客户资料，非空") CustomerSummary customer,
            @Schema(description = "实时orders:read授权时返回最新最多5条订单，无权为null", nullable = true) List<OrderBrief> recentOrders,
            @Schema(description = "实时group:read授权时返回最新最多5条参与拼单，无权为null", nullable = true) List<GroupBrief> recentGroups) {}
}
