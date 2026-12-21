package com.dorm.business.refund.entity;

import java.time.LocalDateTime;

public record RefundRequestEntity(
        long id,
        long orderId,
        long paymentId,
        Long requestedByCustomerId,
        String source,
        String reason,
        int amountCents,
        String status,
        String reviewNote,
        LocalDateTime reviewedAt,
        String handledBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
