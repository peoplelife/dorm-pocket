package com.dorm.modules.admin.model.audit;

import java.time.LocalDateTime;

public record OperationLogRow(
        long id,
        String actorRef,
        String actorName,
        String action,
        String objectType,
        String objectId,
        String summary,
        String result,
        String failureCategory,
        String traceId,
        LocalDateTime createdAt) {}
