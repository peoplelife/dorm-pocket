package com.dorm.modules.app.dto.shop;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public final class AppShopDtos {
    private AppShopDtos() {}

    @Schema(name = "AppGroupRules")
    public record GroupRules(
            @Schema(description = "最低不同成员数") int minMembers,
            @Schema(description = "最高成员数") int maxMembers,
            @Schema(description = "开放时长，分钟") int durationMinutes) {}

    @Schema(name = "AppShop")
    public record ShopResponse(
            @Schema(description = "店铺名称") String name,
            @Schema(description = "店铺配置及下单选项是否齐备，不代表已接通支付") boolean canOrder,
            @Schema(description = "不可下单原因，可空", nullable = true) String unavailableReason,
            @Schema(description = "基础配送费，整数分") int deliveryFeeCents,
            @Schema(description = "优惠后商品金额免配送门槛，整数分，可空", nullable = true)
                    Integer freeDeliveryThresholdCents,
            @Schema(description = "预计送达最短分钟数") int etaMinMinutes,
            @Schema(description = "预计送达最长分钟数") int etaMaxMinutes,
            @Schema(description = "支付时限，分钟") int paymentTimeoutMinutes,
            @Schema(description = "新团规则") GroupRules groupRules,
            @Schema(description = "当前端可选的支付场景；微信、支付宝当前通过渠道占位完成付款流程，不发生真实扣款") List<String> paymentScenes,
            @Schema(description = "客服联系说明，可空", nullable = true) String supportContact,
            @Schema(description = "用户协议地址，可空", nullable = true) String userAgreementUrl,
            @Schema(description = "隐私政策地址，可空", nullable = true) String privacyPolicyUrl,
            @Schema(description = "注销指引地址，可空", nullable = true) String accountClosureUrl) {}
}
