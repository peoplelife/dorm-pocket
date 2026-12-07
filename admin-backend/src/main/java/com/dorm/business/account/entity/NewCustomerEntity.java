package com.dorm.business.account.entity;

import java.time.LocalDateTime;

public class NewCustomerEntity {
    public Long id;
    public String username;
    public String passwordHash;
    public String phone;
    public String nickname;
    public LocalDateTime createdAt;
}
