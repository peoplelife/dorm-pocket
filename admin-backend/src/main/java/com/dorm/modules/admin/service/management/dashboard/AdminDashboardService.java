package com.dorm.modules.admin.service.management.dashboard;

import com.dorm.business.delivery.service.DeliveryManagementService;
import com.dorm.business.inventory.model.InventoryManagementModels.VariantFilter;
import com.dorm.business.inventory.service.InventoryManagementService;
import com.dorm.business.payment.model.PaymentManagementModels;
import com.dorm.business.payment.service.PaymentManagementService;
import com.dorm.business.refund.model.RefundManagementModels;
import com.dorm.business.refund.service.RefundManagementService;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.dashboard.AdminDashboardDtos.*;
import com.dorm.modules.admin.service.management.order.AdminFulfilmentAccess;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AdminDashboardService {
    private final DeliveryManagementService delivery;
    private final InventoryManagementService inventory;
    private final PaymentManagementService payments;
    private final RefundManagementService refunds;
    private final AdminFulfilmentAccess access;

    public AdminDashboardService(DeliveryManagementService delivery, InventoryManagementService inventory,
            PaymentManagementService payments, RefundManagementService refunds, AdminFulfilmentAccess access) {
        this.delivery = delivery;
        this.inventory = inventory;
        this.payments = payments;
        this.refunds = refunds;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Todos todos(AuthenticatedUser actor) {
        var items = new ArrayList<Todo>();
        if (access.has(actor, "delivery:read")) {
            items.add(new Todo("preparing", "待备货", delivery.countActive("preparing"), "/delivery/tasks", Map.of("status", "preparing")));
            items.add(new Todo("delivering", "配送中", delivery.countActive("delivering"), "/delivery/tasks", Map.of("status", "delivering")));
        }
        if (access.has(actor, "inventory:stock:read"))
            items.add(new Todo("soldOut", "售罄规格", inventory.countVariants(new VariantFilter(null, null, null, true)),
                    "/inventory/variants", Map.of("soldOut", "true")));
        if (access.has(actor, "finance:payment:read"))
            items.add(new Todo("paymentProcessing", "支付结果未决",
                    payments.count(new PaymentManagementModels.Query(null, null, null, "processing", null, null, null, 1, 1)),
                    "/payments", Map.of("status", "processing")));
        if (access.has(actor, "finance:refund:read")) {
            items.add(refundTodo("refundPendingReview", "退款待审核", "pending_review"));
            items.add(refundTodo("refundApproved", "退款待执行", "approved"));
            items.add(refundTodo("refundProcessing", "退款处理中", "processing"));
            items.add(refundTodo("refundFailed", "退款失败", "failed"));
        }
        return new Todos(List.copyOf(items));
    }

    private Todo refundTodo(String key, String title, String status) {
        long count = refunds.count(new RefundManagementModels.Query(null, null, null, null, status, null, null, 1, 1));
        return new Todo(key, title, count, "/refunds", Map.of("status", status));
    }
}
