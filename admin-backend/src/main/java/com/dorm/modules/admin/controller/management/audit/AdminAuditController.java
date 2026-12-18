package com.dorm.modules.admin.controller.management.audit;

import com.dorm.common.response.Result;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.audit.AdminAuditDtos.OperationLog;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/v1/admin/operation-logs")
@Tag(name = "经营操作审计", description = "只读查询，不提供编辑或删除")
public class AdminAuditController {
    private final AdminAuditService service;

    public AdminAuditController(AdminAuditService service) { this.service = service; }

    @GetMapping
    @Permission("system:operation-log:read")
    @Operation(operationId = "adminOperationLogPage", summary = "L01 分页查询操作审计")
    public Result<AdminPage<OperationLog>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(name = "actorRef", required = false) String actorRef,
            @RequestParam(name = "objectType", required = false) String objectType,
            @RequestParam(name = "objectId", required = false) String objectId,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "result", required = false) String result,
            @RequestParam(name = "traceId", required = false) String filterTraceId,
            @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.page(page, pageSize, actorRef, objectType, objectId, action, result,
                filterTraceId, createdFrom, createdTo), traceId);
    }

    @GetMapping("/{id}")
    @Permission("system:operation-log:read")
    @Operation(operationId = "adminOperationLogDetail", summary = "L02 查询受控审计详情")
    public Result<OperationLog> detail(@PathVariable(name = "id") String id,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.detail(id), traceId);
    }
}
