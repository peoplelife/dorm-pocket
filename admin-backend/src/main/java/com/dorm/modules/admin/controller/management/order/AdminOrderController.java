package com.dorm.modules.admin.controller.management.order;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.order.AdminOrderDtos.*;
import com.dorm.modules.admin.service.management.order.AdminOrderService;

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
@RequestMapping("/v1/admin/orders")
@Tag(name = "经营订单", description = "独立经营投影与受控未付款关单；保留成交及成员快照")
public class AdminOrderController {
    private final AdminOrderService service;

    public AdminOrderController(AdminOrderService service) { this.service = service; }

    @GetMapping
    @Permission("orders:read")
    @Operation(operationId = "adminOrdersPage", summary = "O01 经营订单分页", description = "订单/配送/支付/退款按各自事实筛选；无记录筛选使用none。")
    public Result<AdminPage<Summary>> page(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(description = "页码，默认1") @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "每页1至50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            @Parameter(description = "订单号字面包含，最多40字符") @RequestParam(name = "orderNo", required = false) String orderNo,
            @Parameter(description = "付款客户正整数ID字符串") @RequestParam(name = "payerCustomerId", required = false) String payerCustomerId,
            @Parameter(description = "single或group") @RequestParam(name = "type", required = false) String type,
            @Parameter(description = "订单独立阶段") @RequestParam(name = "lifecycleStatus", required = false) String lifecycleStatus,
            @Parameter(description = "配送阶段；none表示无配送任务") @RequestParam(name = "deliveryStatus", required = false) String deliveryStatus,
            @Parameter(description = "存在相应付款状态；none表示无付款记录") @RequestParam(name = "paymentStatus", required = false) String paymentStatus,
            @Parameter(description = "存在相应退款申请状态；none表示无申请") @RequestParam(name = "refundStatus", required = false) String refundStatus,
            @Parameter(description = "UTC创建起点，包含边界") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @Parameter(description = "UTC创建终点，包含边界") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.page(actor, page, pageSize, orderNo, payerCustomerId, type, lifecycleStatus,
                deliveryStatus, paymentStatus, refundStatus, createdFrom, createdTo), traceId);
    }

    @GetMapping("/{id}")
    @Permission("orders:read")
    @Operation(operationId = "adminOrderDetail", summary = "O02 成交订单详情", description = "当前履约所需隐私可见；历史隐私及付款/退款摘要分别按实时权限投影。")
    public Result<Detail> detail(@PathVariable(name = "id") String id,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.detail(actor, id), traceId);
    }

    @PostMapping("/{id}/close")
    @Permission("orders:close")
    @Operation(operationId = "adminOrderClose", summary = "O03 关闭明确未付款订单", description = "先在事务外核实/关闭原渠道单；未决不释放。重复返回原关闭事实，变更与库存、审计同事务。")
    public Result<Closed> close(@PathVariable(name = "id") String id, @Valid @RequestBody CloseRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.close(actor, id, request), traceId);
    }
}
