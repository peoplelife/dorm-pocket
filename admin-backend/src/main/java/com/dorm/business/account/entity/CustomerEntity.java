package com.dorm.business.account.entity;

import java.time.LocalDateTime;

public record CustomerEntity(
        long id,
        String username,
        String passwordHash,
        String phone,
        String nickname,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
