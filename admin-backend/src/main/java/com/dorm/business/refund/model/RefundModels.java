package com.dorm.business.refund.model;

import java.time.Instant;
import java.util.List;

public final class RefundModels {
    private RefundModels() {}

    public record CreateRefundRequest(String reason) {}

    public record RefundCreated(
            String refundRequestId, String status, int amountCents, Instant createdAt) {}

    public record RefundTransaction(
            String id, int amountCents, String status, Instant createdAt, Instant succeededAt) {}

    public record RefundDetail(
            String id,
            String orderId,
            String source,
            String reason,
            int amountCents,
            int refundedAmountCents,
            String status,
            String statusMessage,
            String reviewNote,
            Instant createdAt,
            Instant reviewedAt,
            List<RefundTransaction> transactions) {}
}
