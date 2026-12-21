package com.dorm.modules.admin.dto.management.shop;

import com.dorm.business.shop.model.ShopManagementModels.ManagedShop;
import com.dorm.business.shop.model.ShopManagementModels.ShopUpdate;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public final class AdminShopDtos {
    private AdminShopDtos() {}

    @Schema(description = "店铺白名单设置完整保存；可空字段传null清空")
    public record Update(
            @NotNull @Schema(description = "读取时的UTC更新时间，冲突须重读") Instant expectedUpdatedAt,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 80) @Schema(description = "店铺名称，1至80字符") String name,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) @Schema(description = "基础配送费，整数分") Integer deliveryFeeCents,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @Min(0) @Schema(description = "免配送门槛，整数分；null禁用，0始终免费", nullable = true) Integer freeDeliveryThresholdCents,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) @Max(32767) @Schema(description = "最早送达分钟") Integer etaMinMinutes,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) @Max(32767) @Schema(description = "最晚送达分钟，不得小于最早值") Integer etaMaxMinutes,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(1) @Max(32767) @Schema(description = "付款时限，分钟") Integer paymentTimeoutMinutes,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(2) @Max(20) @Schema(description = "拼单最小人数") Integer groupMinMembers,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(2) @Max(20) @Schema(description = "拼单最大人数，不得小于最小值") Integer groupMaxMembers,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(1) @Max(32767) @Schema(description = "拼单开放时长，分钟") Integer groupDurationMinutes,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 200) @Schema(description = "客服说明，最多200字符", nullable = true) String supportContact,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) @Schema(description = "用户协议http/https链接", nullable = true) String userAgreementUrl,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) @Schema(description = "隐私政策http/https链接", nullable = true) String privacyPolicyUrl,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) @Schema(description = "注销指引http/https链接", nullable = true) String accountClosureUrl) {
        public ShopUpdate toDomain() {
            return new ShopUpdate(LocalDateTime.ofInstant(expectedUpdatedAt, ZoneOffset.UTC), name.trim(), deliveryFeeCents,
                    freeDeliveryThresholdCents, etaMinMinutes, etaMaxMinutes, paymentTimeoutMinutes, groupMinMembers,
                    groupMaxMembers, groupDurationMinutes, optional(supportContact), optional(userAgreementUrl),
                    optional(privacyPolicyUrl), optional(accountClosureUrl));
        }
    }

    @Schema(description = "店铺配置，供经营端核对保存版本")
    public record Shop(
            @Schema(description = "单店ID字符串，固定1") String id,
            @Schema(description = "店铺名称") String name,
            @Schema(description = "配送费，整数分") int deliveryFeeCents,
            @Schema(description = "免配送门槛，整数分，null禁用", nullable = true) Integer freeDeliveryThresholdCents,
            @Schema(description = "最早送达分钟") int etaMinMinutes,
            @Schema(description = "最晚送达分钟") int etaMaxMinutes,
            @Schema(description = "付款时限，分钟") int paymentTimeoutMinutes,
            @Schema(description = "拼单最小人数") int groupMinMembers,
            @Schema(description = "拼单最大人数") int groupMaxMembers,
            @Schema(description = "拼单开放时长，分钟") int groupDurationMinutes,
            @Schema(description = "客服说明", nullable = true) String supportContact,
            @Schema(description = "用户协议链接", nullable = true) String userAgreementUrl,
            @Schema(description = "隐私政策链接", nullable = true) String privacyPolicyUrl,
            @Schema(description = "注销指引链接", nullable = true) String accountClosureUrl,
            @Schema(description = "UTC更新时间；保存时作为expectedUpdatedAt") Instant updatedAt) {
        public static Shop from(ManagedShop row) {
            return new Shop(Long.toString(row.id()), row.name(), row.deliveryFeeCents(), row.freeDeliveryThresholdCents(),
                    row.etaMinMinutes(), row.etaMaxMinutes(), row.paymentTimeoutMinutes(), row.groupMinMembers(),
                    row.groupMaxMembers(), row.groupDurationMinutes(), row.supportContact(), row.userAgreementUrl(),
                    row.privacyPolicyUrl(), row.accountClosureUrl(), row.updatedAt().toInstant(ZoneOffset.UTC));
        }
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
