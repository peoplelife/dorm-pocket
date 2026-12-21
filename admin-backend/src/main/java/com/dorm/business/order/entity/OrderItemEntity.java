package com.dorm.business.order.entity;

import java.time.LocalDateTime;

public record OrderItemEntity(
        long id,
        long orderId,
        long selectedByCustomerId,
        String selectedByNickname,
        long variantId,
        String productName,
        String variantName,
        String coverImageUrl,
        int quantity,
        int unitPriceCents,
        int payableUnitPriceCents,
        LocalDateTime createdAt) {}
