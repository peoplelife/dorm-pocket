package com.dorm.modules.admin.controller.management.inventory;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.inventory.AdminInventoryDtos.*;
import com.dorm.modules.admin.service.management.inventory.AdminInventoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "经营库存", description = "余额、补货盘点和只读库存流水；不提供增量重放")
public class AdminInventoryController {
    private final AdminInventoryService service;

    public AdminInventoryController(AdminInventoryService service) { this.service = service; }

    @GetMapping("/inventory/variants")
    @Permission("inventory:stock:read")
    @Operation(operationId = "adminInventoryVariants", summary = "I01 分页查询规格实存、占用与可售")
    public Result<AdminPage<Balance>> variants(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(name = "variantId", required = false) String variantId,
            @RequestParam(name = "productId", required = false) String productId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "soldOut", required = false) Boolean soldOut,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.variants(page, pageSize, variantId, productId, keyword, soldOut), traceId);
    }

    @PostMapping("/inventory/adjustments")
    @Permission("inventory:stock:adjust")
    @Operation(operationId = "adminInventoryAdjust", summary = "I02 锁行补货或盘点", description = "目标已达到仅返回unchanged且无新流水；预期余额变化返回冲突。余额、流水与成功审计同事务提交。超时后应先查询余额和流水核对。")
    public Result<Adjusted> adjust(@Valid @RequestBody Adjust request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.adjust(actor, request), traceId);
    }

    @GetMapping("/stock-movements")
    @Permission("inventory:movement:read")
    @Operation(operationId = "adminStockMovements", summary = "I03 分页查询不可变库存流水")
    public Result<AdminPage<StockMovement>> movements(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            @RequestParam(name = "variantId", required = false) String variantId,
            @RequestParam(name = "orderId", required = false) String orderId,
            @RequestParam(name = "actorRef", required = false) String actorRef,
            @RequestParam(name = "kind", required = false) String kind,
            @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.movements(page, pageSize, variantId, orderId, actorRef, kind, createdFrom, createdTo), traceId);
    }
}
