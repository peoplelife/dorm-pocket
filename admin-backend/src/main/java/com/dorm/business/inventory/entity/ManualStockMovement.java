package com.dorm.business.inventory.entity;

import java.time.LocalDateTime;

/** Insert-only ledger entity; id is populated by the database generated key. */
public final class ManualStockMovement {
    public Long id;
    public final long variantId;
    public final String kind;
    public final int onHandDelta;
    public final int onHandAfter;
    public final int reservedAfter;
    public final String reason;
    public final String actorRef;
    public final LocalDateTime createdAt;

    public ManualStockMovement(long variantId, String kind, int onHandDelta, int onHandAfter,
            int reservedAfter, String reason, String actorRef, LocalDateTime createdAt) {
        this.variantId = variantId;
        this.kind = kind;
        this.onHandDelta = onHandDelta;
        this.onHandAfter = onHandAfter;
        this.reservedAfter = reservedAfter;
        this.reason = reason;
        this.actorRef = actorRef;
        this.createdAt = createdAt;
    }
}
