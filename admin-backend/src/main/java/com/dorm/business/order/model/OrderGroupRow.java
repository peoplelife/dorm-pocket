package com.dorm.business.order.model;

import java.time.LocalDateTime;

public record OrderGroupRow(
        long id,
        long hostCustomerId,
        String status,
        long version,
        int minMembers,
        int maxMembers,
        LocalDateTime expiresAt,
        String buildingName,
        String room,
        String recipientName,
        String recipientPhone) {}
