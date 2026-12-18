package com.dorm.business.payment.entity;

import java.time.LocalDateTime;

public class NewPaymentEntity {
    public Long id;
    public long orderId, payerCustomerId;
    public String merchantPaymentNo, scene, provider;
    public String fundingSource = "unverified";
    public int amountCents;
    public LocalDateTime expiresAt, now;
}
