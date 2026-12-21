package com.dorm.modules.admin.service.management.shop;

import com.dorm.business.shop.service.ShopManagementService;
import com.dorm.business.shop.model.ShopManagementModels.ManagedShop;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.shop.AdminShopDtos.Shop;
import com.dorm.modules.admin.dto.management.shop.AdminShopDtos.Update;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class AdminShopService {
    private final ShopManagementService shop;
    private final AdminAuditService audit;

    public AdminShopService(ShopManagementService shop, AdminAuditService audit) {
        this.shop = shop;
        this.audit = audit;
    }

    public Shop settings() { return Shop.from(shop.settings()); }

    @Transactional
    public Shop update(AuthenticatedUser actor, Update request) {
        AdminAuditContext.target("shop.update", "shop", "1");
        var before = shop.settings();
        var result = shop.update(request.toDomain());
        audit.success(actor, "shop.update", "shop", "1", summary(before, result));
        return Shop.from(result);
    }

    private static String summary(ManagedShop before, ManagedShop after) {
        var changes = new ArrayList<String>();
        change(changes, "店名", before.name(), after.name());
        change(changes, "配送费(分)", before.deliveryFeeCents(), after.deliveryFeeCents());
        change(changes, "免配送门槛(分)", before.freeDeliveryThresholdCents(), after.freeDeliveryThresholdCents());
        change(changes, "最早送达分钟", before.etaMinMinutes(), after.etaMinMinutes());
        change(changes, "最晚送达分钟", before.etaMaxMinutes(), after.etaMaxMinutes());
        change(changes, "付款时限分钟", before.paymentTimeoutMinutes(), after.paymentTimeoutMinutes());
        change(changes, "拼单最小人数", before.groupMinMembers(), after.groupMinMembers());
        change(changes, "拼单最大人数", before.groupMaxMembers(), after.groupMaxMembers());
        change(changes, "拼单开放分钟", before.groupDurationMinutes(), after.groupDurationMinutes());
        if (!Objects.equals(before.supportContact(), after.supportContact())) changes.add("客服说明已更新");
        if (!Objects.equals(before.userAgreementUrl(), after.userAgreementUrl())) changes.add("用户协议入口已更新");
        if (!Objects.equals(before.privacyPolicyUrl(), after.privacyPolicyUrl())) changes.add("隐私政策入口已更新");
        if (!Objects.equals(before.accountClosureUrl(), after.accountClosureUrl())) changes.add("注销指引入口已更新");
        return changes.isEmpty() ? "核对并保存店铺规则，白名单字段值无变化" : String.join("；", changes);
    }

    private static void change(List<String> changes, String field, Object before, Object after) {
        if (!Objects.equals(before, after)) changes.add(field + "=" + before + "→" + after);
    }
}
