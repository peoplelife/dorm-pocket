package com.dorm.modules.admin.service.management.order;

import com.dorm.business.order.model.OrderManagementModels.Filter;
import com.dorm.business.order.service.OrderManagementService;
import com.dorm.business.order.service.OrderService;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.order.AdminOrderDtos.*;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
public class AdminOrderService {
    private final OrderManagementService reads;
    private final OrderService orders;
    private final AdminAuditService audit;
    private final AdminFulfilmentAccess access;

    public AdminOrderService(OrderManagementService reads, OrderService orders, AdminAuditService audit, AdminFulfilmentAccess access) {
        this.reads = reads;
        this.orders = orders;
        this.audit = audit;
        this.access = access;
    }

    public AdminPage<Summary> page(AuthenticatedUser actor, int page, int pageSize, String orderNo,
            String payerCustomerId, String type, String lifecycleStatus, String deliveryStatus,
            String paymentStatus, String refundStatus, Instant createdFrom, Instant createdTo) {
        AdminManagementInputs.page(page, pageSize);
        AdminManagementInputs.period(createdFrom, createdTo);
        var filter = new Filter(AdminManagementInputs.optional(orderNo, "orderNo", 40),
                AdminManagementInputs.optionalId(payerCustomerId, "payerCustomerId"),
                AdminManagementInputs.choice(type, "type", Set.of("single", "group")),
                AdminManagementInputs.choice(lifecycleStatus, "lifecycleStatus", Set.of("pending_payment", "processing", "completed", "closed")),
                AdminManagementInputs.choice(deliveryStatus, "deliveryStatus", Set.of("none", "preparing", "delivering", "delivered", "stopped")),
                AdminManagementInputs.choice(paymentStatus, "paymentStatus", Set.of("none", "created", "processing", "succeeded", "closed")),
                AdminManagementInputs.choice(refundStatus, "refundStatus", Set.of("none", "pending_review", "approved", "processing", "succeeded", "rejected", "failed")),
                AdminManagementInputs.utc(createdFrom), AdminManagementInputs.utc(createdTo));
        var capabilities = access.capabilities(actor);
        var result = reads.page(filter, pageSize, ((long) page - 1) * pageSize);
        return AdminPage.of(result.list().stream().map(f -> Summary.from(f, capabilities.actions(f))).toList(), page, pageSize, result.total());
    }

    @Transactional(readOnly = true)
    public Detail detail(AuthenticatedUser actor, String id) {
        long orderId = AdminManagementInputs.id(id, "id");
        var capabilities = access.capabilities(actor);
        var facts = reads.detail(orderId);
        var payments = capabilities.payments() ? reads.payments(orderId).stream()
                .map(p -> Payment.from(p, facts.order().acceptedPaymentId())).toList() : null;
        var refunds = capabilities.refunds() ? facts.refunds().stream().map(Refund::from).toList() : null;
        return Detail.from(facts, capabilities.contactVisible(facts), capabilities.actions(facts), payments, refunds);
    }

    /** No outer transaction: ensureClosable performs external channel work before shared locks. */
    public Closed close(AuthenticatedUser actor, String id, CloseRequest request) {
        long orderId = AdminManagementInputs.id(id, "id");
        AdminAuditContext.target("orders.close", "order", Long.toString(orderId));
        boolean[] changed = {false};
        var result = orders.managementClose(orderId, request.reason(), "admin:" + actor.id(), () -> {
            audit.success(actor, "orders.close", "order", Long.toString(orderId), "关闭明确未付款订单；原因=" + request.reason().trim());
            changed[0] = true;
        });
        return Closed.from(result, changed[0]);
    }
}
