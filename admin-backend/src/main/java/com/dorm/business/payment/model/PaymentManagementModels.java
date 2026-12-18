package com.dorm.business.payment.model;

import java.time.LocalDateTime;
import java.util.List;

public final class PaymentManagementModels {
    private PaymentManagementModels() {}
    public record Query(Long orderId, String merchantPaymentNo, String provider, String status, String fundingSource,
                        LocalDateTime createdFrom, LocalDateTime createdTo, int page, int pageSize) {}
    public record PaymentRow(long id, long orderId, long payerCustomerId, String merchantPaymentNo, String provider,
                             String scene, String status, int requestedAmountCents, Integer receivedAmountCents,
                             boolean accepted, int refundedAmountCents, int inFlightRefundAmountCents, String fundingSource,
                             String providerTransactionNo, LocalDateTime expiresAt, LocalDateTime succeededAt,
                             LocalDateTime closedAt, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record RefundBrief(long id, String source, String status, int amountCents, LocalDateTime createdAt) {}
    public record Detail(PaymentRow payment, List<RefundBrief> refundRequests, String safetyNote, List<String> allowedActions) {}
    public record Page(List<PaymentRow> list, int page, int pageSize, long total) {}
}
