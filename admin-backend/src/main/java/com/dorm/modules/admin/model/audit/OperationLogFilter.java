package com.dorm.modules.admin.model.audit;

import java.time.LocalDateTime;

public record OperationLogFilter(
        String actorRef,
        String objectType,
        String objectId,
        String action,
        String result,
        String traceId,
        LocalDateTime createdFrom,
        LocalDateTime createdTo) {}
