package com.dorm.business.shop.model;

import java.util.List;

public final class ShopModels {
    private ShopModels() {}

    public record GroupRules(int minMembers, int maxMembers, int durationMinutes) {}

    public record ShopResponse(
            String name,
            boolean canOrder,
            String unavailableReason,
            int deliveryFeeCents,
            Integer freeDeliveryThresholdCents,
            int etaMinMinutes,
            int etaMaxMinutes,
            int paymentTimeoutMinutes,
            GroupRules groupRules,
            List<String> paymentScenes,
            String supportContact,
            String userAgreementUrl,
            String privacyPolicyUrl,
            String accountClosureUrl) {}
}
