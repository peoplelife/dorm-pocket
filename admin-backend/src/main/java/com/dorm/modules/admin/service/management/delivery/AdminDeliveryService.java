package com.dorm.modules.admin.service.management.delivery;

import com.dorm.business.delivery.model.DeliveryManagementModels.Filter;
import com.dorm.business.delivery.service.DeliveryManagementService;
import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.order.service.OrderManagementService;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.delivery.AdminDeliveryDtos.*;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.order.AdminFulfilmentAccess;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
public class AdminDeliveryService {
    private final DeliveryManagementService reads;
    private final OrderManagementService orders;
    private final DeliveryService delivery;
    private final AdminAuditService audit;
    private final AdminFulfilmentAccess access;

    public AdminDeliveryService(DeliveryManagementService reads, OrderManagementService orders,
            DeliveryService delivery, AdminAuditService audit, AdminFulfilmentAccess access) {
        this.reads = reads;
        this.orders = orders;
        this.delivery = delivery;
        this.audit = audit;
        this.access = access;
    }

    public AdminPage<Task> page(AuthenticatedUser actor, int page, int pageSize, String status, String orderNo,
            String buildingName, Instant createdFrom, Instant createdTo) {
        AdminManagementInputs.page(page, pageSize);
        AdminManagementInputs.period(createdFrom, createdTo);
        var filter = new Filter(AdminManagementInputs.choice(status, "status", Set.of("preparing", "delivering", "delivered", "stopped")),
                AdminManagementInputs.optional(orderNo, "orderNo", 40), AdminManagementInputs.optional(buildingName, "buildingName", 80),
                AdminManagementInputs.utc(createdFrom), AdminManagementInputs.utc(createdTo));
        var capabilities = access.capabilities(actor);
        var result = reads.page(filter, pageSize, ((long) page - 1) * pageSize);
        return AdminPage.of(result.list().stream().map(f -> Task.from(f, capabilities.contactVisible(f), capabilities.actions(f))).toList(), page, pageSize, result.total());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Changed start(AuthenticatedUser actor, String id, Start request) {
        long orderId = AdminManagementInputs.id(id, "orderId");
        AdminAuditContext.target("delivery.start", "order", Long.toString(orderId));
        boolean changed = delivery.startManaged(orderId, request.courierName(), request.courierPhone());
        if (changed) audit.success(actor, "delivery.start", "order", Long.toString(orderId), "原待备货任务开始配送；配送联系人已保存，不记录完整联系电话");
        var facts = orders.detail(orderId);
        return Changed.from(facts.delivery(), access.capabilities(actor).contactVisible(facts), changed);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Changed complete(AuthenticatedUser actor, String id) {
        long orderId = AdminManagementInputs.id(id, "orderId");
        AdminAuditContext.target("delivery.complete", "order", Long.toString(orderId));
        boolean changed = delivery.deliveredManaged(orderId);
        if (changed) audit.success(actor, "delivery.complete", "order", Long.toString(orderId), "确认原配送任务送达，订单与配送同时完成");
        var facts = orders.detail(orderId);
        return Changed.from(facts.delivery(), access.capabilities(actor).contactVisible(facts), changed);
    }
}
