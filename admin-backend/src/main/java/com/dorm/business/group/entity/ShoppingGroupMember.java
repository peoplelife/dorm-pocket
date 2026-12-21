package com.dorm.business.group.entity;

import java.time.LocalDateTime;

public record ShoppingGroupMember(
        long id,
        long groupId,
        long customerId,
        LocalDateTime joinedAt,
        LocalDateTime leftAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
