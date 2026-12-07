package com.dorm.business.address.entity;

import java.time.LocalDateTime;

public record CustomerAddress(
        long id,
        long customerId,
        String buildingName,
        String room,
        String recipientName,
        String recipientPhone,
        boolean isDefault,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
