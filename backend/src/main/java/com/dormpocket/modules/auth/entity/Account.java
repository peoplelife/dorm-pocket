package com.dormpocket.modules.auth.entity;

public record Account(long id, String username, String nickname, String phone, String role,
                      String status, String passwordHash) {}
