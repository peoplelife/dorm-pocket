package com.dorm.business.refund.model;

import java.time.LocalDateTime;
import java.util.List;

public final class RefundManagementModels {
    private RefundManagementModels() {}
    public record Query(Long id, Long orderId, Long customerId, String source, String status,
                        LocalDateTime createdFrom, LocalDateTime createdTo, int page, int pageSize) {}
    public record RefundRow(long id, long orderId, long paymentId, long customerId, Long requestedByCustomerId,
                            String source, String reason, int amountCents, int refundedAmountCents, String status,
                            String reviewNote, String handledBy, LocalDateTime reviewedAt, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record TransactionRow(long id, String merchantRefundNo, String providerRefundNo, String provider, String initiatedBy,
                                 int amountCents, String status, String failureCode, LocalDateTime createdAt,
                                 LocalDateTime updatedAt, LocalDateTime succeededAt) {}
    public record OrderFacts(String lifecycleStatus, String deliveryStatus, LocalDateTime startedAt, LocalDateTime deliveredAt, LocalDateTime stoppedAt) {}
    public record Detail(RefundRow request, OrderFacts order, List<TransactionRow> transactions, List<String> allowedActions) {}
    public record Page(List<RefundRow> list, int page, int pageSize, long total) {}
}
