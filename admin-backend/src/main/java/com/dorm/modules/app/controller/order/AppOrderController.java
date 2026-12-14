package com.dorm.modules.app.controller.order;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.order.AppOrderDtos;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.order.AppOrderService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App-订单", description = "报价、事务下单、提交结果及成交快照")
public class AppOrderController {
    private final AppOrderService service;

    public AppOrderController(AppOrderService service) {
        this.service = service;
    }

    @PostMapping("/checkout/quote")
    @Operation(summary = "CK01 确认订单报价", description = "不建单、不占库存；个人单先选址，团单只允许发起人")
    public Result<AppOrderDtos.Quote> quote(
            @RequestBody AppOrderDtos.QuoteRequest body,
            @Parameter(description = "h5/ios/android")
                    @RequestHeader(value = "X-Client-Type", defaultValue = "h5")
                    String client,
            HttpServletRequest request) {
        return Result.ok(
                service.quote(AppIdentity.customerId(), body, client), AppWeb.trace(request));
    }

    @PostMapping("/orders")
    @Operation(summary = "OR01 创建订单", description = "原提交键返回首次成功原单；同一事务保存成交快照并占库存")
    public Result<AppOrderDtos.Created> create(
            @RequestBody AppOrderDtos.CreateRequest body,
            @Parameter(description = "本次购买UUID，重试沿用") @RequestHeader("Idempotency-Key") String key,
            @Parameter(description = "h5/ios/android")
                    @RequestHeader(value = "X-Client-Type", defaultValue = "h5")
                    String client,
            HttpServletRequest request,
            HttpServletResponse response) {
        var result = service.create(AppIdentity.customerId(), key, body, client);
        response.setStatus(result.created() ? 201 : 200);
        return Result.ok(result.data(), AppWeb.trace(request));
    }

    @GetMapping("/orders/submissions/{submissionKey}")
    @Operation(summary = "OR02 查询原订单提交结果")
    public Result<AppOrderDtos.Submission> submission(
            @Parameter(description = "原提交UUID") @PathVariable("submissionKey") String submissionKey,
            HttpServletRequest request) {
        return Result.ok(
                service.submission(AppIdentity.customerId(), submissionKey), AppWeb.trace(request));
    }

    @GetMapping("/orders")
    @Operation(summary = "OR03 我的订单列表")
    public Result<AppOrderDtos.Page> page(
            @Parameter(description = "all/unpaid/delivering/completed/after_sale")
                    @RequestParam(name = "tab", defaultValue = "all")
                    String tab,
            @Parameter(description = "页码，从1开始") @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "每页1～50条") @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        return Result.ok(
                service.page(AppIdentity.customerId(), tab, page, pageSize), AppWeb.trace(request));
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "OR04 订单详情及配送/退款状态", description = "付款人或未退出团成员可读；成员隐藏私密字段")
    public Result<AppOrderDtos.Detail> detail(
            @Parameter(description = "订单ID，十进制字符串") @PathVariable("orderId") String orderId,
            HttpServletRequest request) {
        return Result.ok(
                service.detail(AppIdentity.customerId(), BusinessIds.parse(orderId)),
                AppWeb.trace(request));
    }

    @PostMapping("/orders/{orderId}/cancel")
    @Operation(summary = "OR05 取消未支付订单", description = "未知支付先查关原单；释放库存只执行一次")
    public Result<AppOrderDtos.Cancelled> cancel(
            @Parameter(description = "本人付款订单ID") @PathVariable("orderId") String orderId,
            @RequestBody(required = false) AppOrderDtos.CancelRequest body,
            HttpServletRequest request) {
        return Result.ok(
                service.cancel(
                        AppIdentity.customerId(),
                        BusinessIds.parse(orderId),
                        body == null ? null : body.reason()),
                AppWeb.trace(request));
    }
}
