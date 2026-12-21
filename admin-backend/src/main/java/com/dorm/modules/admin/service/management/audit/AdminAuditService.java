package com.dorm.modules.admin.service.management.audit;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.audit.AdminAuditDtos.OperationLog;
import com.dorm.modules.admin.mapper.audit.AdminAuditMapper;
import com.dorm.modules.admin.model.audit.OperationLogFilter;
import com.dorm.modules.admin.service.management.AdminManagementInputs;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
public class AdminAuditService {
    private final AdminAuditMapper mapper;

    public AdminAuditService(AdminAuditMapper mapper) {
        this.mapper = mapper;
    }

    /** Failure propagates so the caller's business change and its audit cannot diverge. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void success(AuthenticatedUser actor, String action, String objectType, String objectId, String summary) {
        write(actor, action, objectType, objectId, summary, "success", null);
    }

    /** Must be invoked through this bean after the business transaction has rolled back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failed(AuthenticatedUser actor, String action, String objectType, String objectId,
            String summary, String failureCategory) {
        if (failureCategory == null || !failureCategory.matches("[A-Za-z0-9_.:-]{1,64}"))
            throw new IllegalArgumentException("A controlled failure category is required");
        write(actor, action, objectType, objectId, summary, "failed", failureCategory);
    }

    private void write(AuthenticatedUser actor, String action, String objectType, String objectId,
            String summary, String result, String failureCategory) {
        if (actor == null || actor.id() <= 0) throw new IllegalArgumentException("Trusted admin identity is required");
        controlled(action, 100, "action");
        controlled(objectType, 50, "objectType");
        if (objectId != null) controlled(objectId, 64, "objectId");
        if (summary == null || summary.isBlank() || summary.length() > 2000)
            throw new IllegalArgumentException("A bounded, whitelisted summary is required");
        String name = actor.username();
        if (name == null || name.isBlank() || name.length() > 100)
            throw new IllegalArgumentException("A trusted account name is required");
        String traceId = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            Object value = attributes.getRequest().getAttribute(TraceIdFilter.ATTRIBUTE_NAME);
            if (value != null && value.toString().matches("[A-Za-z0-9._:-]{1,128}")) traceId = value.toString();
        }
        if (mapper.insert("admin:" + actor.id(), name, action, objectType, objectId, summary,
                result, failureCategory, traceId, LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS)) != 1)
            throw new IllegalStateException("Audit was not persisted");
    }

    private static void controlled(String value, int max, String field) {
        if (value == null || value.isBlank() || value.length() > max || !value.matches("[A-Za-z0-9_.:-]+"))
            throw new IllegalArgumentException("Invalid controlled audit " + field);
    }

    public AdminPage<OperationLog> page(int page, int pageSize, String actorRef, String objectType,
            String objectId, String action, String result, String traceId, Instant createdFrom, Instant createdTo) {
        AdminManagementInputs.page(page, pageSize);
        AdminManagementInputs.period(createdFrom, createdTo);
        var filter = new OperationLogFilter(
                AdminManagementInputs.optional(actorRef, "actorRef", 100),
                AdminManagementInputs.optional(objectType, "objectType", 50),
                AdminManagementInputs.optional(objectId, "objectId", 64),
                AdminManagementInputs.optional(action, "action", 100),
                AdminManagementInputs.choice(result, "result", Set.of("success", "failed")),
                AdminManagementInputs.optional(traceId, "traceId", 128),
                AdminManagementInputs.utc(createdFrom), AdminManagementInputs.utc(createdTo));
        return AdminPage.of(mapper.page(filter, pageSize, ((long) page - 1) * pageSize).stream()
                .map(OperationLog::from).toList(), page, pageSize, mapper.count(filter));
    }

    public OperationLog detail(String id) {
        var row = mapper.detail(AdminManagementInputs.id(id, "id"));
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return OperationLog.from(row);
    }
}
