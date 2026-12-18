package com.dorm.modules.admin.controller.management.delivery;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.delivery.AdminDeliveryDtos.*;
import com.dorm.modules.admin.service.management.delivery.AdminDeliveryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "经营配送", description = "已有付款任务的备货、配送与送达；不提供人工接单或任意改状态")
public class AdminDeliveryController {
    private final AdminDeliveryService service;

    public AdminDeliveryController(AdminDeliveryService service) { this.service = service; }

    @GetMapping("/deliveries")
    @Permission("delivery:read")
    @Operation(operationId = "adminDeliveriesPage", summary = "D01 配送工作台分页")
    public Result<AdminPage<Task>> page(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(description = "页码，默认1") @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "每页1至50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            @Parameter(description = "preparing/delivering/delivered/stopped") @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "订单号字面包含") @RequestParam(name = "orderNo", required = false) String orderNo,
            @Parameter(description = "用户填写楼栋文字字面包含") @RequestParam(name = "buildingName", required = false) String buildingName,
            @Parameter(description = "UTC任务创建起点") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @Parameter(description = "UTC任务创建终点") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.page(actor, page, pageSize, status, orderNo, buildingName, createdFrom, createdTo), traceId);
    }

    @PostMapping("/orders/{orderId}/delivery/start")
    @Permission("delivery:start")
    @Operation(operationId = "adminDeliveryStart", summary = "D02 开始配送", description = "从待备货进入配送；重复不覆盖原联系人，成功变更与审计同事务。")
    public Result<Changed> start(@PathVariable(name = "orderId") String orderId, @Valid @RequestBody Start request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.start(actor, orderId, request), traceId);
    }

    @PostMapping("/orders/{orderId}/delivery/complete")
    @Permission("delivery:complete")
    @Operation(operationId = "adminDeliveryComplete", summary = "D03 确认送达", description = "无正文或{}；订单、配送和审计同事务完成。重复返回原事实，停止任务不可送达。")
    public Result<Changed> complete(@PathVariable(name = "orderId") String orderId,
            @Valid @RequestBody(required = false) Complete request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.complete(actor, orderId), traceId);
    }
}
