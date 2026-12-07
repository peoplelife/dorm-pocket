package com.dorm.business.refund.entity;

import java.time.LocalDateTime;

public class NewRefundTransactionEntity {
    public Long id;
    public long refundRequestId;
    public String merchantRefundNo, provider;
    public int amountCents;
    public LocalDateTime now;
}
