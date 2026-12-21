package com.dorm.business.shop.service;

import static com.dorm.business.shop.model.ShopModels.*;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.mapper.ShopMapper;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ShopService {
    private final ShopMapper mapper;
    private final PaymentGateway gateway;

    public ShopService(ShopMapper mapper, PaymentGateway gateway) {
        this.mapper = mapper;
        this.gateway = gateway;
    }

    public ShopSettings settings() {
        var settings = mapper.settings();
        if (settings == null)
            throw new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE, "店铺尚未配置");
        return settings;
    }

    public static String client(String value) {
        if (!List.of("h5", "ios", "android").contains(value))
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "客户端类型不正确");
        return value;
    }

    public ShopResponse shop(String clientType) {
        var s = settings();
        var scenes = List.copyOf(gateway.scenes(client(clientType)));
        boolean ready =
                s.name() != null
                        && !s.name().isBlank()
                        && s.deliveryFeeCents() >= 0
                        && s.etaMinMinutes() >= 0
                        && s.etaMaxMinutes() >= s.etaMinMinutes()
                        && s.paymentTimeoutMinutes() > 0
                        && s.groupMinMembers() >= 2
                        && s.groupMaxMembers() >= s.groupMinMembers()
                        && s.groupMaxMembers() <= 20
                        && s.groupDurationMinutes() > 0
                        && !scenes.isEmpty();
        return new ShopResponse(
                s.name(),
                ready,
                ready ? null : "店铺配置或当前端支付方式尚未就绪",
                s.deliveryFeeCents(),
                s.freeDeliveryThresholdCents(),
                s.etaMinMinutes(),
                s.etaMaxMinutes(),
                s.paymentTimeoutMinutes(),
                new GroupRules(s.groupMinMembers(), s.groupMaxMembers(), s.groupDurationMinutes()),
                scenes,
                s.supportContact(),
                s.userAgreementUrl(),
                s.privacyPolicyUrl(),
                s.accountClosureUrl());
    }
}
