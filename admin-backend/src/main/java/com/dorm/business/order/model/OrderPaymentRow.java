package com.dorm.business.order.model;


public record OrderPaymentRow(
        long id,
        long orderId,
        String status,
        Integer receivedAmountCents,
        long refundedAmountCents) {}
