package com.dorm.business.shop.entity;

public record ShopSettings(
        long id,
        String name,
        int deliveryFeeCents,
        Integer freeDeliveryThresholdCents,
        int etaMinMinutes,
        int etaMaxMinutes,
        int paymentTimeoutMinutes,
        int groupMinMembers,
        int groupMaxMembers,
        int groupDurationMinutes,
        String supportContact,
        String userAgreementUrl,
        String privacyPolicyUrl,
        String accountClosureUrl) {}
