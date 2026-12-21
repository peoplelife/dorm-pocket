package com.dorm.business.refund.entity;

import java.time.LocalDateTime;

public class NewRefundRequestEntity {
    public Long id;
    public long orderId, paymentId, customerId;
    public String reason;
    public int amountCents;
    public LocalDateTime now;
}
