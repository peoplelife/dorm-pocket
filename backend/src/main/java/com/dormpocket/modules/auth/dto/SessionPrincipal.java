package com.dormpocket.modules.auth.dto;

public record SessionPrincipal(long userId, String role, long sessionId) {}
