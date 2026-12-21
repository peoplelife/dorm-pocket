package com.dorm.business.payment.entity;

import java.time.LocalDateTime;

public record PaymentEntity(
        long id,
        long orderId,
        long payerCustomerId,
        String merchantPaymentNo,
        String scene,
        String status,
        int requestedAmountCents,
        Integer receivedAmountCents,
        String providerTransactionNo,
        String provider,
        LocalDateTime expiresAt,
        LocalDateTime succeededAt,
        LocalDateTime closedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
