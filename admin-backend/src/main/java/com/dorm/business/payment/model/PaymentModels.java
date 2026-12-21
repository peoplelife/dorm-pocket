package com.dorm.business.payment.model;

import java.time.Instant;

public final class PaymentModels {
    private PaymentModels() {}

    public record CreatePaymentRequest(String scene) {}

    public record Launch(
            String type,
            String appId,
            String partnerId,
            String prepayId,
            String packageValue,
            String nonceStr,
            String timeStamp,
            String sign,
            String orderString,
            String redirectUrl) {}

    public record PaymentResponse(
            String paymentId,
            String orderId,
            String status,
            String scene,
            int amountCents,
            Instant expiresAt,
            Launch launch) {}

    public record PaymentStatusResponse(
            String id,
            String orderId,
            String scene,
            String status,
            int requestedAmountCents,
            Integer receivedAmountCents,
            Instant succeededAt,
            Instant expiresAt,
            boolean isAcceptedForOrder,
            boolean canStartNewPayment) {}

    public record PreparedPayment(PaymentResponse response, boolean created) {}
}
