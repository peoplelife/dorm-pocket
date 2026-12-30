package com.dorm.modules.app.security;

import java.time.Instant;

/** Service-authenticated runtime identity; never authenticates an App Bearer route. */
public record AssistantPrincipal(long customerId, String clientType, String traceId, Instant deadline) {}
