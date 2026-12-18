package com.dorm.modules.admin.dto.management.finance;

import com.dorm.business.error.BusinessException;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class AdminFinanceDtos {
    private AdminFinanceDtos() {}

    public interface WriteRequest {
        @JsonAnySetter default void unknown(String name, JsonNode ignored) {
            throw BusinessException.field(name, "不接受金额、渠道号、结果或其他未定义字段");
        }
    }

    @Schema(description = "服务端按原业务记录执行，不接受客户端交易结果")
    public record EmptyAction() implements WriteRequest {}

    @Schema(description = "退款审核，不允许修改原申请金额")
    public record Review(
            @Schema(description = "审核决定，必填approve或reject")
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotNull @Pattern(regexp = "approve|reject") String decision,
            @Schema(description = "审核备注，最多500字符，可空；reject必须非空白", nullable = true)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 500) String note,
            @Schema(description = "是否确认中止正在履约，必填；批准履约中原收款退款时须true")
            @JsonDeserialize(using = ManagementJson.BooleanValue.class) @NotNull Boolean stopFulfilment) implements WriteRequest {}

    @Schema(description = "支付事实和持久可信来源；金额整数分，时间UTC")
    public record PaymentSummary(
            @Schema(description = "支付ID，非空正整数字符串") String id,
            @Schema(description = "订单ID，非空正整数字符串") String orderId,
            @Schema(description = "付款客户ID，非空正整数字符串") String payerCustomerId,
            @Schema(description = "原商户支付号，非空") String merchantPaymentNo,
            @Schema(description = "渠道wechat或alipay") String provider,
            @Schema(description = "wechat_h5/wechat_app/alipay_wap/alipay_app") String scene,
            @Schema(description = "created/processing/succeeded/closed") String status,
            @Schema(description = "请求金额，正整数分") int requestedAmountCents,
            @Schema(description = "核验实收，非负整数分，可空", nullable = true) Integer receivedAmountCents,
            @Schema(description = "是否被订单认领用于履约") boolean accepted,
            @Schema(description = "渠道已核验成功退款总额，非负整数分") int refundedAmountCents,
            @Schema(description = "created/processing渠道退款的金额合计，非负整数分") int inFlightRefundAmountCents,
            @Schema(description = "持久来源simulated/real/unverified；旧行不按单号推定") String fundingSource,
            @Schema(description = "渠道收款流水，可空", nullable = true) String providerTransactionNo,
            @Schema(description = "UTC原支付到期时间，非空") Instant expiresAt,
            @Schema(description = "UTC渠道成功时间，可空", nullable = true) Instant succeededAt,
            @Schema(description = "UTC渠道关闭时间，可空", nullable = true) Instant closedAt,
            @Schema(description = "UTC创建时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空") Instant updatedAt) {}

    public record RefundBrief(
            @Schema(description = "退款申请ID，正整数字符串") String id,
            @Schema(description = "customer/system") String source,
            @Schema(description = "退款申请状态") String status,
            @Schema(description = "只读申请金额，正整数分") int amountCents,
            @Schema(description = "UTC创建时间") Instant createdAt) {}

    @Schema(description = "支付经营详情，不含授权/通知原文/渠道密钥")
    public record PaymentDetail(
            @Schema(description = "完整支付事实，非空") PaymentSummary payment,
            @Schema(description = "关联退款申请摘要，非空数组，最新最多100条") List<RefundBrief> refundRequests,
            @Schema(description = "受控来源/异常说明，可空", nullable = true) String safetyNote,
            @Schema(description = "状态动作提示，reconcile；仍须对应权限") List<String> allowedActions) {}

    @Schema(description = "退款申请及原始审核事实")
    public record RefundSummary(
            @Schema(description = "退款申请ID，正整数字符串") String id,
            @Schema(description = "订单ID，正整数字符串") String orderId,
            @Schema(description = "原支付ID，正整数字符串") String paymentId,
            @Schema(description = "原支付付款客户ID，正整数字符串") String customerId,
            @Schema(description = "申请客户ID，系统申请时可空", nullable = true) String requestedByCustomerId,
            @Schema(description = "来源customer/system") String source,
            @Schema(description = "原申请原因，非空，最多500字符") String reason,
            @Schema(description = "原申请金额，只读正整数分") int amountCents,
            @Schema(description = "该申请渠道成功退款累计，非负整数分") int refundedAmountCents,
            @Schema(description = "pending_review/approved/processing/succeeded/rejected/failed") String status,
            @Schema(description = "原审核备注，可空", nullable = true) String reviewNote,
            @Schema(description = "原审核处理人，如admin:ID/system，可空", nullable = true) String handledBy,
            @Schema(description = "UTC原审核时间，可空", nullable = true) Instant reviewedAt,
            @Schema(description = "UTC申请时间") Instant createdAt,
            @Schema(description = "UTC更新时间") Instant updatedAt) {}

    public record DeliveryFacts(
            @Schema(description = "preparing/delivering/delivered/stopped") String status,
            @Schema(description = "UTC开始配送时间，可空", nullable = true) Instant startedAt,
            @Schema(description = "UTC送达时间，可空", nullable = true) Instant deliveredAt,
            @Schema(description = "UTC停止配送时间，可空", nullable = true) Instant stoppedAt) {}

    public record RefundTransaction(
            @Schema(description = "渠道退款记录ID，正整数字符串") String id,
            @Schema(description = "原商户退款号，非空") String merchantRefundNo,
            @Schema(description = "渠道退款号，可空", nullable = true) String providerRefundNo,
            @Schema(description = "原路渠道wechat/alipay") String provider,
            @Schema(description = "原渠道单号创建来源：admin:ID/system:refund-reconciliation，旧行system:legacy") String initiatedBy,
            @Schema(description = "请求退款金额，正整数分") int amountCents,
            @Schema(description = "created/processing/succeeded/failed") String status,
            @Schema(description = "白名单失败标识，可空，不包含渠道原文", nullable = true) String failureCode,
            @Schema(description = "UTC创建时间") Instant createdAt,
            @Schema(description = "UTC更新时间") Instant updatedAt,
            @Schema(description = "UTC渠道确认成功时间，可空", nullable = true) Instant succeededAt) {}

    @Schema(description = "退款详情，批准不代表渠道到账")
    public record RefundDetail(
            @Schema(description = "完整原申请与审核资料，非空") RefundSummary request,
            @Schema(description = "完整原支付与来源，非空") PaymentSummary payment,
            @Schema(description = "订单独立生命周期状态") String orderLifecycleStatus,
            @Schema(description = "履约事实，可空；已送达不被退款抹除", nullable = true) DeliveryFacts delivery,
            @Schema(description = "渠道退款白名单流水，按ID升序，非空数组") List<RefundTransaction> transactions,
            @Schema(description = "状态动作提示approve/reject/execute，仍须权限与执行时校验") List<String> allowedActions) {}
}
