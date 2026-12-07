package com.dorm.business.order.model;

import java.time.LocalDateTime;

public record OrderRefundRow(
        long id,
        long orderId,
        long paymentId,
        String source,
        int amountCents,
        String status,
        LocalDateTime createdAt) {}
