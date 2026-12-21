package com.dorm.business.order.entity;

import java.time.LocalDateTime;

public record OrderEntity(
        long id,
        String orderNo,
        long payerCustomerId,
        Long groupId,
        String submissionKey,
        String lifecycleStatus,
        String inventoryStatus,
        Long acceptedPaymentId,
        int itemsAmountCents,
        int discountCents,
        int deliveryFeeCents,
        int totalCents,
        LocalDateTime paymentExpiresAt,
        LocalDateTime paidAt,
        LocalDateTime completedAt,
        LocalDateTime closedAt,
        String closeReason,
        String customerNote,
        String buildingName,
        String room,
        String recipientName,
        String recipientPhone,
        LocalDateTime etaStart,
        LocalDateTime etaEnd,
        String pricingRulesSnapshot,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
