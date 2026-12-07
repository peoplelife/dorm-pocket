package com.dorm.business.account.model;

/** Validated database session; independent of HTTP authentication. */
public record CustomerSession(long customerId, byte[] tokenHash) {}
