package com.dorm.modules.app.dto.refund;

import com.dorm.modules.app.web.AppInput;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class AppRefundDtos {
    private AppRefundDtos() {}

    @Schema(name = "AppRefundCreateRequest", description = "提交人工审核退款申请的输入")
    public record CreateRefundRequest(
            @NotBlank @Size(max = 500) @Schema(description = "退款原因，去首尾空白后1至500字符，不接受金额或渠道")
                    String reason)
            implements AppInput {}

    @Schema(name = "AppRefundCreated", description = "新建售后申请结果，不代表已经退款")
    public record RefundCreated(
            @Schema(description = "新建退款申请ID") String refundRequestId,
            @Schema(description = "申请状态，创建为pending_review") String status,
            @Schema(description = "服务端计算申请金额，整数分，不代表已经到账") int amountCents,
            @Schema(description = "申请UTC时间") Instant createdAt) {}

    @Schema(name = "AppRefundTransaction", description = "单次渠道退款的实际进度")
    public record RefundTransaction(
            @Schema(description = "渠道退款记录ID") String id,
            @Schema(description = "该次请求退款金额，整数分") int amountCents,
            @Schema(description = "渠道状态：created/processing/succeeded/failed") String status,
            @Schema(description = "渠道退款请求UTC创建时间") Instant createdAt,
            @Schema(description = "渠道确认成功UTC时间，未成功为null", nullable = true) Instant succeededAt) {}

    @Schema(name = "AppRefundDetail", description = "退款申请与真实渠道处理结果")
    public record RefundDetail(
            @Schema(description = "退款申请ID") String id,
            @Schema(description = "关联订单ID") String orderId,
            @Schema(description = "来源：customer/system") String source,
            @Schema(description = "申请原因") String reason,
            @Schema(description = "申请退款金额，整数分") int amountCents,
            @Schema(description = "本申请渠道已经确认成功的金额合计，整数分") int refundedAmountCents,
            @Schema(
                            description =
                                    "审核及处理状态：pending_review/approved/processing/succeeded/rejected/failed")
                    String status,
            @Schema(description = "当前退款状态的用户说明") String statusMessage,
            @Schema(description = "人工审核说明，未审核为null", nullable = true) String reviewNote,
            @Schema(description = "退款申请UTC时间") Instant createdAt,
            @Schema(description = "完成审核UTC时间，未审核为null", nullable = true) Instant reviewedAt,
            @Schema(description = "本申请的渠道退款记录，按ID升序") List<RefundTransaction> transactions) {}
}
