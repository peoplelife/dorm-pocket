package com.dorm.modules.app.dto.payment;

import com.dorm.modules.app.web.AppInput;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;

public final class AppPaymentDtos {
    private AppPaymentDtos() {}

    @Schema(name = "AppPaymentCreateRequest", description = "创建或复用订单支付的输入")
    public record CreatePaymentRequest(
            @NotBlank
                    @Pattern(regexp = "wechat_app|wechat_h5|alipay_app|alipay_wap")
                    @Schema(description = "支付场景，必须为当前端实际开通的场景")
                    String scene)
            implements AppInput {}

    @Schema(name = "AppPaymentConfirmRequest", description = "密码确认型渠道的付款确认输入；真实外部渠道由官方SDK或托管页面授权")
    public record PaymentConfirmRequest(
            @NotBlank @Pattern(regexp = "[0-9]{6}")
            @Schema(description = "六位支付确认输入；仅占位渠道验证格式，不保存、不记录，不接收第三方真实支付密码")
            String password) implements AppInput {}

    @Schema(name = "AppPaymentLaunch", description = "支付授权参数：站内密码、原生SDK或网页跳转")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Launch(
            @Schema(description = "参数分支：password/wechat_app/alipay_app/redirect；password无其他参数") String type,
            @Schema(description = "微信开放平台App标识，仅wechat_app") String appId,
            @Schema(description = "微信商户号，仅wechat_app") String partnerId,
            @Schema(description = "微信预支付标识，仅wechat_app") String prepayId,
            @Schema(description = "微信SDK package值，仅wechat_app") String packageValue,
            @Schema(description = "拉起随机串，仅wechat_app") String nonceStr,
            @Schema(description = "签名时间戳字符串，仅wechat_app") String timeStamp,
            @Schema(description = "本次拉起签名，不是私钥，仅wechat_app") String sign,
            @Schema(description = "支付宝签名订单串，仅alipay_app") String orderString,
            @Schema(description = "服务端取得的渠道支付地址，仅redirect") String redirectUrl) {}

    @Schema(name = "AppPaymentCreated", description = "新建或恢复支付的结果")
    public record PaymentResponse(
            @Schema(description = "本次或复用的支付记录ID") String paymentId,
            @Schema(description = "所属订单ID") String orderId,
            @Schema(description = "支付状态：created/processing/succeeded/closed") String status,
            @Schema(description = "实际支付场景") String scene,
            @Schema(description = "请求收款金额，整数分") int amountCents,
            @Schema(description = "支付截止UTC时间") Instant expiresAt,
            @Schema(description = "可拉起的临时渠道参数，未决或终态为null", nullable = true) Launch launch) {}

    @Schema(name = "AppPaymentStatus", description = "服务端核验后的支付状态")
    public record PaymentStatusResponse(
            @Schema(description = "支付记录ID") String id,
            @Schema(description = "关联订单ID") String orderId,
            @Schema(description = "实际支付场景") String scene,
            @Schema(description = "支付状态：created/processing/succeeded/closed") String status,
            @Schema(description = "原请求收款金额，整数分") int requestedAmountCents,
            @Schema(description = "渠道核验实收，整数分，未确认时null", nullable = true)
                    Integer receivedAmountCents,
            @Schema(description = "渠道核验收款UTC时间", nullable = true) Instant succeededAt,
            @Schema(description = "原支付截止时间") Instant expiresAt,
            @Schema(description = "是否为订单唯一履约付款") boolean isAcceptedForOrder,
            @Schema(description = "该支付已明确关单且订单仍可付款时为true") boolean canStartNewPayment) {}

    public record PreparedPayment(PaymentResponse response, boolean created) {}
}
