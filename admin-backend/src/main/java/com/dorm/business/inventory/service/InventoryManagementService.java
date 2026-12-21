package com.dorm.business.inventory.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.inventory.entity.ManualStockMovement;
import com.dorm.business.inventory.mapper.InventoryManagementMapper;
import com.dorm.business.inventory.model.InventoryManagementModels.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
public class InventoryManagementService {
    private final InventoryManagementMapper mapper;

    public InventoryManagementService(InventoryManagementMapper mapper) { this.mapper = mapper; }

    public List<VariantBalance> variants(VariantFilter filter, int limit, long offset) {
        return mapper.variants(filter, limit, offset);
    }

    public long countVariants(VariantFilter filter) { return mapper.countVariants(filter); }

    public List<Movement> movements(MovementFilter filter, int limit, long offset) {
        return mapper.movements(filter, limit, offset);
    }

    public long countMovements(MovementFilter filter) { return mapper.countMovements(filter); }

    @Transactional
    public AdjustmentResult adjust(Adjustment change, String actorRef) {
        validate(change, actorRef);
        var before = mapper.lock(change.variantId());
        if (before == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (before.onHandQuantity() == change.targetOnHandQuantity())
            return new AdjustmentResult("unchanged", mapper.variant(change.variantId()), null);
        if (before.onHandQuantity() != change.expectedOnHandQuantity())
            throw new BusinessException(BusinessFailure.CONFLICT, "库存余额已变化，请核对当前余额和流水后重新操作");
        if (change.targetOnHandQuantity() < before.reservedQuantity())
            throw BusinessException.field("targetOnHandQuantity", "目标实存不能低于当前已占用库存");
        var now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        if (mapper.adjust(change.variantId(), change.expectedOnHandQuantity(), change.targetOnHandQuantity(), now) != 1)
            throw new BusinessException(BusinessFailure.CONFLICT, "库存余额已变化，请刷新核对");
        var movement = new ManualStockMovement(change.variantId(), change.kind(),
                change.targetOnHandQuantity() - before.onHandQuantity(), change.targetOnHandQuantity(),
                before.reservedQuantity(), change.reason().trim(), actorRef, now);
        if (mapper.movement(movement) != 1 || movement.id == null)
            throw new IllegalStateException("Inventory ledger was not persisted");
        return new AdjustmentResult("applied", mapper.variant(change.variantId()), movement.id);
    }

    private static void validate(Adjustment change, String actorRef) {
        if (change == null || change.variantId() <= 0) throw BusinessException.field("variantId", "规格ID不正确");
        if (change.expectedOnHandQuantity() < 0 || change.targetOnHandQuantity() < 0)
            throw BusinessException.field("targetOnHandQuantity", "库存必须为非负整数");
        if (change.kind() == null || !Set.of("restock", "adjust").contains(change.kind()))
            throw BusinessException.field("kind", "仅支持补货或盘点");
        if ("restock".equals(change.kind()) && change.targetOnHandQuantity() <= change.expectedOnHandQuantity())
            throw BusinessException.field("targetOnHandQuantity", "补货目标必须大于读取时实存");
        if (change.reason() == null || change.reason().isBlank() || change.reason().trim().length() > 240)
            throw BusinessException.field("reason", "原因必须为1至240个字符");
        if (actorRef == null || !actorRef.matches("admin:[1-9][0-9]{0,18}"))
            throw new IllegalArgumentException("Trusted admin reference is required");
    }
}
