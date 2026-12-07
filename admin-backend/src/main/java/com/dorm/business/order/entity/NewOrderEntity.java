package com.dorm.business.order.entity;

import java.time.LocalDateTime;

public class NewOrderEntity {
    public Long id;
    public String orderNo;
    public long payerCustomerId;
    public Long groupId;
    public String submissionKey;
    public int itemsAmountCents, discountCents, deliveryFeeCents, totalCents;
    public LocalDateTime paymentExpiresAt, etaStart, etaEnd, now;
    public String customerNote,
            buildingName,
            room,
            recipientName,
            recipientPhone,
            pricingRulesSnapshot;
}
