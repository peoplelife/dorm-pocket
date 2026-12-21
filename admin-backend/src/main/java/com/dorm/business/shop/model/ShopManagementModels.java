package com.dorm.business.shop.model;

import java.time.LocalDateTime;

public final class ShopManagementModels {
    private ShopManagementModels() {}

    public record ManagedShop(long id, String name, int deliveryFeeCents, Integer freeDeliveryThresholdCents,
            int etaMinMinutes, int etaMaxMinutes, int paymentTimeoutMinutes, int groupMinMembers,
            int groupMaxMembers, int groupDurationMinutes, String supportContact, String userAgreementUrl,
            String privacyPolicyUrl, String accountClosureUrl, LocalDateTime updatedAt) {}

    public record ShopUpdate(LocalDateTime expectedUpdatedAt, String name, int deliveryFeeCents,
            Integer freeDeliveryThresholdCents, int etaMinMinutes, int etaMaxMinutes, int paymentTimeoutMinutes,
            int groupMinMembers, int groupMaxMembers, int groupDurationMinutes, String supportContact,
            String userAgreementUrl, String privacyPolicyUrl, String accountClosureUrl) {}
}
