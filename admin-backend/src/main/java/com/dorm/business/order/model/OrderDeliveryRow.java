package com.dorm.business.order.model;

import java.time.LocalDateTime;

public record OrderDeliveryRow(
        long id,
        long orderId,
        String status,
        String courierName,
        String courierPhone,
        LocalDateTime startedAt,
        LocalDateTime deliveredAt,
        LocalDateTime stoppedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
