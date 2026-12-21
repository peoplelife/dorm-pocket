package com.dorm.business.payment.model;

import java.time.LocalDateTime;

public record PaymentOrderRow(
        long id,
        Long groupId,
        long payerCustomerId,
        String lifecycleStatus,
        String inventoryStatus,
        Long acceptedPaymentId,
        int totalCents,
        LocalDateTime paymentExpiresAt) {}
