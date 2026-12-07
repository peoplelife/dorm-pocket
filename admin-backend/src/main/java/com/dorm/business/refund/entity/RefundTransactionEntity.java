package com.dorm.business.refund.entity;

import java.time.LocalDateTime;

public record RefundTransactionEntity(
        long id,
        long refundRequestId,
        String merchantRefundNo,
        String providerRefundNo,
        String provider,
        int amountCents,
        String status,
        LocalDateTime succeededAt,
        String failureCode,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
