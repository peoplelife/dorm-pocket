package com.dorm.modules.app.service.shop;

import com.dorm.business.shop.model.ShopModels;
import com.dorm.business.shop.service.ShopService;
import com.dorm.modules.app.dto.shop.AppShopDtos;

import org.springframework.stereotype.Service;

@Service
public class AppShopService {
    private final ShopService service;

    public AppShopService(ShopService service) {
        this.service = service;
    }

    public AppShopDtos.ShopResponse shop(String clientType) {
        return toShopResponse(service.shop(clientType));
    }

    private static AppShopDtos.GroupRules toGroupRules(ShopModels.GroupRules value) {
        if (value == null) {
            return null;
        }
        return new AppShopDtos.GroupRules(
                value.minMembers(), value.maxMembers(), value.durationMinutes());
    }

    private static AppShopDtos.ShopResponse toShopResponse(ShopModels.ShopResponse value) {
        if (value == null) {
            return null;
        }
        return new AppShopDtos.ShopResponse(
                value.name(),
                value.canOrder(),
                value.unavailableReason(),
                value.deliveryFeeCents(),
                value.freeDeliveryThresholdCents(),
                value.etaMinMinutes(),
                value.etaMaxMinutes(),
                value.paymentTimeoutMinutes(),
                toGroupRules(value.groupRules()),
                value.paymentScenes(),
                value.supportContact(),
                value.userAgreementUrl(),
                value.privacyPolicyUrl(),
                value.accountClosureUrl());
    }
}
