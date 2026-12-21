package com.dorm.modules.admin.controller.management.finance;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.finance.AdminFinanceDtos.*;
import com.dorm.modules.admin.service.management.finance.AdminFinanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@Validated
@RequestMapping("/v1/admin")
@Tag(name = "经营售后与资金", description = "原退款审核、渠道执行与付款核验；不接受人工指定到账结果")
public class AdminFinanceController {
    private final AdminFinanceService finance;
    public AdminFinanceController(AdminFinanceService finance) { this.finance = finance; }

    @GetMapping("/refund-requests")
    @Permission("finance:refund:read")
    @Operation(summary = "R01 退款申请列表", description = "按真实申请状态和来源查询，金额只读，默认每页20，最大50。")
    public Result<AdminPage<RefundSummary>> refunds(
            @Parameter(description = "精确申请ID，可省略") @RequestParam(name = "id", required = false) String id,
            @Parameter(description = "订单ID，可省略") @RequestParam(name = "orderId", required = false) String orderId,
            @Parameter(description = "原付款客户ID，可省略") @RequestParam(name = "customerId", required = false) String customerId,
            @Parameter(description = "customer/system，可省略") @RequestParam(name = "source", required = false) String source,
            @Parameter(description = "pending_review/approved/processing/succeeded/rejected/failed，可省略") @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "UTC创建时间下界，可省略") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "UTC创建时间上界，可省略") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @Parameter(description = "页码从1开始，默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.refunds(id, orderId, customerId, source, status, from, to, page, size), trace);
    }
    @GetMapping("/refund-requests/{id}")
    @Permission("finance:refund:read")
    @Operation(summary = "R02 退款经营详情", description = "原申请、审核人/备注、支付与履约事实和白名单渠道退款流水，不提供渠道原始通知。")
    public Result<RefundDetail> refund(
            @Parameter(description = "退款申请ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.refundDetail(actor, id), trace);
    }
    @PostMapping("/refund-requests/{id}/review")
    @Permission({"finance:refund:review", "finance:refund:read"})
    @Operation(summary = "R03 审核原退款申请", description = "拒绝必须原因，批准正在履约原收款退款须确认停配；相同已记录决定重放保留原审核人和备注；成功审计与停配/审核同事务。")
    public Result<RefundDetail> review(
            @Parameter(description = "退款申请ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody Review input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.review(actor, id, input), trace);
    }
    @PostMapping("/refund-requests/{id}/execute")
    @Permission({"finance:refund:execute", "finance:refund:read"})
    @Operation(summary = "R04 触发或核验原退款", description = "JSON正文{}；原商户号复用，未知保持在途，每个持久阶段同事务审计；渠道网络不在事务内，占位渠道不伪造成功。")
    public Result<RefundDetail> execute(
            @Parameter(description = "退款申请ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody EmptyAction input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.execute(actor, id), trace);
    }
    @GetMapping("/payments")
    @Permission("finance:payment:read")
    @Operation(summary = "F01 支付经营列表", description = "资金来源取持久可信列，旧数据unverified，金额整数分，不返回可重放授权信息。")
    public Result<AdminPage<PaymentSummary>> payments(
            @Parameter(description = "订单ID，可省略") @RequestParam(name = "orderId", required = false) String orderId,
            @Parameter(description = "原商户支付号精确匹配，最多64字符，可省略") @RequestParam(name = "merchantPaymentNo", required = false) @Size(max = 64) String merchant,
            @Parameter(description = "wechat/alipay，可省略") @RequestParam(name = "provider", required = false) String provider,
            @Parameter(description = "created/processing/succeeded/closed，可省略") @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "simulated/real/unverified，可省略") @RequestParam(name = "fundingSource", required = false) String source,
            @Parameter(description = "UTC创建时间下界，可省略") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "UTC创建时间上界，可省略") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @Parameter(description = "页码从1开始，默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.payments(orderId, merchant, provider, status, source, from, to, page, size), trace);
    }
    @GetMapping("/payments/{id}")
    @Permission("finance:payment:read")
    @Operation(summary = "F02 原支付经营详情", description = "核验收款、认领、退款汇总、来源与安全异常说明；无渠道证书或通知原文。")
    public Result<PaymentDetail> payment(
            @Parameter(description = "支付ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.paymentDetail(actor, id), trace);
    }
    @PostMapping("/payments/{id}/reconcile")
    @Permission({"finance:payment:reconcile", "finance:payment:read"})
    @Operation(summary = "F03 服务端核验原支付", description = "JSON正文{}，不接受金额或成功声明，不重新建支付；渠道请求事务外，状态应用和人工审计同事务。")
    public Result<PaymentDetail> reconcile(
            @Parameter(description = "支付ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody EmptyAction input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(finance.reconcile(actor, id), trace);
    }
}
