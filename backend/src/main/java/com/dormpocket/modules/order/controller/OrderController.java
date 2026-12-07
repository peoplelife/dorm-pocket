package com.dormpocket.modules.order.controller;

import com.dormpocket.common.web.*;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.order.dto.OrderDtos.*;
import com.dormpocket.modules.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/api/v1")
    @Tag(name="结算与订单", description="仅付款人及订单选购成员可读；下单必须携带幂等键")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders=orders; }

    @PostMapping("/checkout/previews")
    @Operation(summary="预览结算", description="按当前价格与配送规则估算，不占库存")
    public ApiResponse<Preview> preview(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Valid @RequestBody CheckoutInput request) {
        return ApiResponse.ok(orders.preview(user.userId(),request));
    }

    @PostMapping("/orders")
    @Operation(summary="提交订单", description="服务端重新计算金额并原子占库存；同键同内容返回原订单")
    public ResponseEntity<ApiResponse<Order>> create(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Valid @RequestBody CheckoutInput request,
            @Parameter(required=true, description="下单幂等键，标准 36 字符 UUID") @RequestHeader(name="Idempotency-Key",required=false) String key) {
        var result=orders.create(user.userId(),request,key);
        return ResponseEntity.status(result.created()?201:200).location(URI.create("/api/v1/orders/"+result.order().id())).body(ApiResponse.ok(result.order()));
    }

    @GetMapping("/orders")
    @Operation(summary="分页查询本人订单", description="付款人或成交时选购成员可见，按创建时间倒序")
    public ApiResponse<PageResponse<Summary>> list(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Parameter(description="页码，从 1 开始") @RequestParam(defaultValue="1") @Min(1) @Max(1000000) int page,
            @Parameter(description="每页条数，1 至 100") @RequestParam(defaultValue="20") @Min(1) @Max(100) int pageSize,
            @Parameter(description="订单筛选：all/pending_payment/in_progress/completed/after_sales") @RequestParam(defaultValue="all") String tab) {
        return ApiResponse.ok(orders.list(user.userId(),page,pageSize,tab));
    }

    @GetMapping("/orders/by-idempotency-key/{key}")
    @Operation(summary="通过幂等键恢复订单", description="提交超时后查询，避免盲目重试")
    public ApiResponse<Order> byKey(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Parameter(description="原下单 UUID 幂等键") @PathVariable String key) {
        return ApiResponse.ok(orders.byKey(user.userId(),key));
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary="查询订单详情")
    public ApiResponse<Order> get(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Parameter(description="订单 ID，十进制字符串") @PathVariable String orderId) {
        return ApiResponse.ok(orders.get(user.userId(),Ids.parse(orderId)));
    }

    @PostMapping("/orders/{orderId}/cancel")
    @Operation(summary="取消未支付订单", description="付款人取消；原子释放库存，重复取消幂等")
    public ApiResponse<Order> cancel(@Parameter(hidden=true) @AuthenticationPrincipal SessionPrincipal user,
            @Parameter(description="订单 ID，十进制字符串") @PathVariable String orderId,
            @Valid @RequestBody CancelRequest request) {
        return ApiResponse.ok(orders.cancel(user.userId(),Ids.parse(orderId),request.reason()));
    }
}
