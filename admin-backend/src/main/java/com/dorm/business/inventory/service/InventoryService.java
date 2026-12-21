package com.dorm.business.inventory.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.inventory.mapper.InventoryMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class InventoryService {
    private final InventoryMapper mapper;

    public InventoryService(InventoryMapper mapper) {
        this.mapper = mapper;
    }

    /** Caller locks group/order first; balances and ledger participate in that same transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(long orderId, String actorRef) {
        var now = LocalDateTime.now(ZoneOffset.UTC);
        for (var row : mapper.quantities(orderId)) {
            var before = mapper.lock(row.variantId());
            if (before == null || mapper.reserve(row.variantId(), row.quantity(), now) != 1)
                throw BusinessException.of(BusinessFailure.OUT_OF_STOCK);
            mapper.movement(
                    row.variantId(),
                    orderId,
                    "reserve",
                    0,
                    row.quantity(),
                    before.onHandQuantity(),
                    before.reservedQuantity() + row.quantity(),
                    "订单占用",
                    actorRef,
                    now);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void commit(long orderId) {
        finish(orderId, true, "system:order");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void release(long orderId, String actorRef) {
        finish(orderId, false, actorRef);
    }

    private void finish(long orderId, boolean paid, String actorRef) {
        if (!"reserved".equals(mapper.lockOrder(orderId))) return;
        var now = LocalDateTime.now(ZoneOffset.UTC);
        for (var row : mapper.quantities(orderId)) {
            var before = mapper.lock(row.variantId());
            if (before == null) throw BusinessException.of(BusinessFailure.INTERNAL_ERROR);
            int changed =
                    paid
                            ? mapper.commit(row.variantId(), row.quantity(), now)
                            : mapper.release(row.variantId(), row.quantity(), now);
            if (changed != 1)
                throw new BusinessException(BusinessFailure.INTERNAL_ERROR, "库存记录不一致，请联系客服");
            mapper.movement(
                    row.variantId(),
                    orderId,
                    paid ? "sale" : "release",
                    paid ? -row.quantity() : 0,
                    -row.quantity(),
                    before.onHandQuantity() - (paid ? row.quantity() : 0),
                    before.reservedQuantity() - row.quantity(),
                    paid ? "付款实扣" : "订单关闭释放",
                    actorRef,
                    now);
        }
        mapper.status(orderId, paid ? "committed" : "released", now);
    }
}
