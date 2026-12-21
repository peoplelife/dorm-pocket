package com.dorm.modules.app.security;

/** A customer principal is deliberately distinct from the template staff JWT principal. */
public record AppPrincipal(long customerId, byte[] tokenHash) {}
