package com.dorm.business.payment.gateway;

import com.dorm.business.payment.model.PaymentModels.Launch;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import java.time.Instant;
import java.util.List;

/** Lists payment options; only a configured server-side adapter may produce verified results. */
public interface PaymentGateway {
    List<String> scenes(String clientType);

    /** Persisted at payment creation; adapters must never infer this from merchant number/profile. */
    default String fundingSource() { return "unverified"; }

    /** Reject an unavailable channel before creating any durable payment record. */
    default void requireConfigured() {}

    default String paymentNumberPrefix() {
        return "P";
    }

    /** Real channels authorize payment through their own SDK or hosted page. */
    default boolean supportsPasswordConfirmation() {
        return false;
    }

    /** Whether this adapter can close an unsubmitted payment without an external request. */
    default boolean canCloseUnresolved(PaymentCommand command) {
        return false;
    }

    default PaymentResult confirm(PaymentCommand command) {
        throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
    }

    PaymentResult start(PaymentCommand command);

    PaymentResult query(PaymentCommand command);

    PaymentResult close(PaymentCommand command);

    RefundResult refund(RefundCommand command);

    RefundResult queryRefund(RefundCommand command);

    record PaymentCommand(
            String merchantPaymentNo,
            String orderId,
            String scene,
            String provider,
            int amountCents,
            Instant expiresAt) {}

    record PaymentResult(
            String merchantPaymentNo,
            String provider,
            String status,
            Integer receivedAmountCents,
            String providerTransactionNo,
            Instant succeededAt,
            Launch launch) {}

    record RefundCommand(
            String merchantRefundNo,
            String merchantPaymentNo,
            String provider,
            String providerTransactionNo,
            int amountCents) {}

    record RefundResult(
            String merchantRefundNo,
            String provider,
            String status,
            int amountCents,
            String providerRefundNo,
            Instant succeededAt,
            String failureCode) {}
}
