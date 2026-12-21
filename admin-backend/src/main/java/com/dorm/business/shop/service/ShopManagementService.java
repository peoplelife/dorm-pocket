package com.dorm.business.shop.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.shop.mapper.ShopManagementMapper;
import com.dorm.business.shop.model.ShopManagementModels.ManagedShop;
import com.dorm.business.shop.model.ShopManagementModels.ShopUpdate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Service
public class ShopManagementService {
    private final ShopManagementMapper mapper;

    public ShopManagementService(ShopManagementMapper mapper) { this.mapper = mapper; }

    public ManagedShop settings() {
        var current = mapper.settings();
        if (current == null) throw new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE, "店铺尚未配置");
        return current;
    }

    @Transactional
    public ManagedShop update(ShopUpdate change) {
        validate(change);
        var current = mapper.lock();
        if (current == null) throw new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE, "店铺尚未配置");
        if (!current.updatedAt().equals(change.expectedUpdatedAt()))
            throw new BusinessException(BusinessFailure.CONFLICT, "店铺设置已被修改，请刷新后重新核对");
        var now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        if (!now.isAfter(current.updatedAt())) now = current.updatedAt().plusNanos(1000);
        if (mapper.update(change, now) != 1)
            throw new BusinessException(BusinessFailure.CONFLICT, "店铺设置已被修改，请刷新后重新核对");
        return mapper.settings();
    }

    private static void validate(ShopUpdate change) {
        if (change == null || change.expectedUpdatedAt() == null)
            throw BusinessException.field("expectedUpdatedAt", "必须提交读取时的更新时间");
        if (change.name() == null || change.name().isBlank() || change.name().length() > 80)
            throw BusinessException.field("name", "店名必须为1至80个字符");
        if (change.deliveryFeeCents() < 0 || change.freeDeliveryThresholdCents() != null && change.freeDeliveryThresholdCents() < 0)
            throw BusinessException.field("deliveryFeeCents", "金额不得为负");
        if (change.etaMinMinutes() < 0 || change.etaMaxMinutes() < change.etaMinMinutes() || change.etaMaxMinutes() > 32767)
            throw BusinessException.field("etaMaxMinutes", "预计时间必须为0至32767分钟且上限不小于下限");
        if (change.paymentTimeoutMinutes() < 1 || change.paymentTimeoutMinutes() > 32767)
            throw BusinessException.field("paymentTimeoutMinutes", "付款时限必须为1至32767分钟");
        if (change.groupMinMembers() < 2 || change.groupMaxMembers() < change.groupMinMembers() || change.groupMaxMembers() > 20)
            throw BusinessException.field("groupMaxMembers", "拼单人数必须为2至20且上限不小于下限");
        if (change.groupDurationMinutes() < 1 || change.groupDurationMinutes() > 32767)
            throw BusinessException.field("groupDurationMinutes", "拼单时长必须为1至32767分钟");
        if (change.supportContact() != null && change.supportContact().length() > 200)
            throw BusinessException.field("supportContact", "客服说明最多200个字符");
        policyLink(change.userAgreementUrl(), "userAgreementUrl");
        policyLink(change.privacyPolicyUrl(), "privacyPolicyUrl");
        policyLink(change.accountClosureUrl(), "accountClosureUrl");
    }

    private static void policyLink(String value, String field) {
        if (value == null) return;
        try {
            URI uri = URI.create(value);
            if (value.length() > 2048 || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null) throw new IllegalArgumentException();
        } catch (IllegalArgumentException failure) {
            throw BusinessException.field(field, "须为不含身份凭据的http或https链接，最多2048个字符");
        }
    }
}
