package com.dorm.business.order.model;

import java.time.Instant;
import java.util.List;

public final class OrderModels {
    private OrderModels() {}

    public record ItemInput(String variantId, Integer quantity) {}

    public record QuoteRequest(
            String mode, String addressId, List<ItemInput> items, String groupId) {}

    public record ConfirmationItem(
            String selectedByCustomerId,
            String variantId,
            Integer quantity,
            Integer unitPriceCents,
            Integer payableUnitPriceCents) {}

    public record Confirmation(String groupVersion, List<ConfirmationItem> items, Money money) {}

    public record CreateRequest(
            String mode,
            String addressId,
            List<ItemInput> items,
            String groupId,
            String customerNote,
            Confirmation confirmation,
            Boolean clearCart) {}

    public record Address(
            String buildingName, String room, String recipientName, String recipientPhone) {}

    public record Money(
            int itemsAmountCents, int discountCents, int deliveryFeeCents, int totalCents) {}

    public record QuoteItem(
            String selectedByCustomerId,
            String selectedByNickname,
            String variantId,
            String productName,
            String variantName,
            String coverImageUrl,
            int quantity,
            int unitPriceCents,
            int payableUnitPriceCents,
            int lineAmountCents,
            int lineDiscountCents,
            int linePayableCents) {}

    public record Quote(
            String mode,
            String groupId,
            String groupVersion,
            Address deliveryAddress,
            List<QuoteItem> items,
            Money money,
            Instant etaStart,
            Instant etaEnd,
            List<String> paymentScenes) {}

    public record Created(
            String orderId,
            String orderNo,
            String lifecycleStatus,
            int totalCents,
            Instant paymentExpiresAt) {}

    public record Submission(
            String state,
            String orderId,
            String orderNo,
            String lifecycleStatus,
            Integer totalCents,
            Instant paymentExpiresAt) {}

    public record CancelRequest(String reason) {}

    public record Cancelled(
            String orderId, String lifecycleStatus, Instant closedAt, String closeReason) {}

    public record ItemPreview(
            String productName, String variantName, String coverImageUrl, int quantity) {}

    public record OrderItem(
            String id,
            String selectedByCustomerId,
            String selectedByNickname,
            String variantId,
            String productName,
            String variantName,
            String coverImageUrl,
            int quantity,
            int unitPriceCents,
            int payableUnitPriceCents,
            int lineAmountCents,
            int lineDiscountCents,
            int linePayableCents) {}

    public record RefundSummary(
            String id, String source, int amountCents, String status, Instant createdAt) {}

    public record Delivery(
            String courierName,
            String courierPhone,
            Instant startedAt,
            Instant deliveredAt,
            Instant stoppedAt) {}

    public record Summary(
            String id,
            String orderNo,
            String groupId,
            boolean isPayer,
            String lifecycleStatus,
            String displayStatus,
            String paymentStatus,
            String deliveryStatus,
            String refundStatus,
            int itemCount,
            List<ItemPreview> itemPreviews,
            int totalCents,
            Instant createdAt,
            Instant paymentExpiresAt,
            List<String> allowedActions) {}

    public record Page(List<Summary> items, int page, int pageSize, long total) {}

    public record Detail(
            String id,
            String orderNo,
            String groupId,
            boolean isPayer,
            String lifecycleStatus,
            String displayStatus,
            String paymentStatus,
            String deliveryStatus,
            String refundStatus,
            Address deliveryAddress,
            List<OrderItem> items,
            Money money,
            long receivedAmountCents,
            long refundedAmountCents,
            String customerNote,
            Instant etaStart,
            Instant etaEnd,
            Instant paymentExpiresAt,
            Instant createdAt,
            Instant paidAt,
            Instant completedAt,
            Instant closedAt,
            String closeReason,
            Delivery delivery,
            List<RefundSummary> refunds,
            String latestPaymentId,
            List<String> allowedActions) {}
}
