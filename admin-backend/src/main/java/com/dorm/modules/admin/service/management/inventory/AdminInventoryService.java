package com.dorm.modules.admin.service.management.inventory;

import com.dorm.business.inventory.model.InventoryManagementModels.MovementFilter;
import com.dorm.business.inventory.model.InventoryManagementModels.VariantFilter;
import com.dorm.business.inventory.service.InventoryManagementService;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.inventory.AdminInventoryDtos.*;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
public class AdminInventoryService {
    private final InventoryManagementService inventory;
    private final AdminAuditService audit;

    public AdminInventoryService(InventoryManagementService inventory, AdminAuditService audit) {
        this.inventory = inventory;
        this.audit = audit;
    }

    public AdminPage<Balance> variants(int page, int pageSize, String variantId, String productId, String keyword, Boolean soldOut) {
        AdminManagementInputs.page(page, pageSize);
        var filter = new VariantFilter(AdminManagementInputs.optionalId(variantId, "variantId"),
                AdminManagementInputs.optionalId(productId, "productId"),
                AdminManagementInputs.optional(keyword, "keyword", 160), soldOut);
        return AdminPage.of(inventory.variants(filter, pageSize, ((long) page - 1) * pageSize).stream()
                .map(Balance::from).toList(), page, pageSize, inventory.countVariants(filter));
    }

    @Transactional
    public Adjusted adjust(AuthenticatedUser actor, Adjust request) {
        var command = request.toDomain();
        AdminAuditContext.target("inventory.adjust", "variant", Long.toString(command.variantId()));
        var result = inventory.adjust(command, "admin:" + actor.id());
        if ("applied".equals(result.status())) {
            audit.success(actor, "inventory.adjust", "variant", request.variantId(),
                    "类型=" + request.kind() + "；实存=" + request.expectedOnHandQuantity() + "→" + request.targetOnHandQuantity()
                            + "；占用=" + result.balance().reservedQuantity() + "；流水=" + result.movementId()
                            + "；原因=" + request.reason().trim());
        }
        return Adjusted.from(result);
    }

    public AdminPage<StockMovement> movements(int page, int pageSize, String variantId, String orderId, String actorRef,
            String kind, Instant createdFrom, Instant createdTo) {
        AdminManagementInputs.page(page, pageSize);
        AdminManagementInputs.period(createdFrom, createdTo);
        var filter = new MovementFilter(AdminManagementInputs.optionalId(variantId, "variantId"),
                AdminManagementInputs.optionalId(orderId, "orderId"), AdminManagementInputs.optional(actorRef, "actorRef", 80),
                AdminManagementInputs.choice(kind, "kind", Set.of("restock", "adjust", "reserve", "release", "sale")),
                AdminManagementInputs.utc(createdFrom), AdminManagementInputs.utc(createdTo));
        return AdminPage.of(inventory.movements(filter, pageSize, ((long) page - 1) * pageSize).stream()
                .map(StockMovement::from).toList(), page, pageSize, inventory.countMovements(filter));
    }
}
