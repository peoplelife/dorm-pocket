package com.dorm.business.cart.entity;

import java.time.LocalDateTime;

public record CartItemEntity(
        long id,
        long customerId,
        long variantId,
        int quantity,
        boolean selected,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
