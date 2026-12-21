package com.dorm.business.payment.gateway;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.payment.model.PaymentModels.Launch;

import java.time.Instant;
import java.util.List;

/** 微信、支付宝渠道占位；接入渠道后替换此适配器，订单与履约流程保持一致。 */
public final class PlaceholderPaymentGateway implements PaymentGateway {
    @Override
    public String fundingSource() { return "simulated"; }

    @Override
    public String paymentNumberPrefix() {
        return "LOCAL_P";
    }

    @Override
    public boolean supportsPasswordConfirmation() {
        return true;
    }

    @Override
    public boolean canCloseUnresolved(PaymentCommand command) {
        return localPayment(command);
    }

    @Override
    public List<String> scenes(String clientType) {
        return switch (clientType) {
            case "h5" -> List.of("wechat_h5", "alipay_wap");
            case "ios", "android" -> List.of("wechat_app", "alipay_app");
            default -> List.of();
        };
    }

    @Override
    public PaymentResult start(PaymentCommand command) {
        return query(command);
    }

    @Override
    public PaymentResult query(PaymentCommand command) {
        requireLocalPayment(command);
        if (!command.expiresAt().isAfter(Instant.now())) return close(command);
        return new PaymentResult(command.merchantPaymentNo(), command.provider(), "created",
                null, null, null,
                new Launch("password", null, null, null, null, null, null, null, null, null));
    }

    @Override
    public PaymentResult confirm(PaymentCommand command) {
        requireLocalPayment(command);
        return new PaymentResult(command.merchantPaymentNo(), command.provider(), "succeeded",
                command.amountCents(), "LOCAL_" + command.merchantPaymentNo(), Instant.now(), null);
    }

    @Override
    public PaymentResult close(PaymentCommand command) {
        requireLocalPayment(command);
        return new PaymentResult(command.merchantPaymentNo(), command.provider(), "closed",
                null, null, null, null);
    }

    private static boolean localPayment(PaymentCommand command) {
        // Existing development payment records remain payable without rewriting history.
        return command.merchantPaymentNo().startsWith("LOCAL_P")
                || command.merchantPaymentNo().startsWith("MOCK_P");
    }

    private static void requireLocalPayment(PaymentCommand command) {
        if (!localPayment(command))
            throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
    }

    @Override
    public RefundResult queryRefund(RefundCommand command) {
        throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
    }
}
