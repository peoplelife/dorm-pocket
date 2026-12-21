package com.dorm.business.group.entity;

import java.time.LocalDateTime;

public record ShoppingGroup(
        long id,
        long hostCustomerId,
        String invitationCode,
        String status,
        long version,
        int minMembers,
        int maxMembers,
        LocalDateTime expiresAt,
        String buildingName,
        String room,
        String recipientName,
        String recipientPhone,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
