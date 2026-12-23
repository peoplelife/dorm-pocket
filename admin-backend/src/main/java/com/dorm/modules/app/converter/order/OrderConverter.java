package com.dorm.modules.app.converter.order;

import com.dorm.business.order.model.OrderModels;
import com.dorm.modules.app.dto.order.AppOrderDtos;

public final class OrderConverter {
    private OrderConverter() {}

    public static OrderModels.ItemInput toDomain(AppOrderDtos.ItemInput value) {
        if (value == null) return null;
        return new OrderModels.ItemInput(value.variantId(), value.quantity());
    }

    public static OrderModels.QuoteRequest toDomain(AppOrderDtos.QuoteRequest value) {
        if (value == null) return null;
        return new OrderModels.QuoteRequest(
                value.mode(),
                value.addressId(),
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toDomain).toList(),
                value.groupId());
    }

    public static OrderModels.ConfirmationItem toDomain(AppOrderDtos.ConfirmationItem value) {
        if (value == null) return null;
        return new OrderModels.ConfirmationItem(
                value.selectedByCustomerId(),
                value.variantId(),
                value.quantity(),
                value.unitPriceCents(),
                value.payableUnitPriceCents());
    }

    public static OrderModels.Money toDomain(AppOrderDtos.Money value) {
        if (value == null) return null;
        return new OrderModels.Money(
                value.itemsAmountCents(),
                value.discountCents(),
                value.deliveryFeeCents(),
                value.totalCents());
    }

    public static OrderModels.Confirmation toDomain(AppOrderDtos.Confirmation value) {
        if (value == null) return null;
        return new OrderModels.Confirmation(
                value.groupVersion(),
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toDomain).toList(),
                toDomain(value.money()));
    }

    public static OrderModels.CreateRequest toDomain(AppOrderDtos.CreateRequest value) {
        if (value == null) return null;
        return new OrderModels.CreateRequest(
                value.mode(),
                value.addressId(),
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toDomain).toList(),
                value.groupId(),
                value.customerNote(),
                toDomain(value.confirmation()),
                value.clearCart());
    }

    public static AppOrderDtos.Address toResponse(OrderModels.Address value) {
        if (value == null) return null;
        return new AppOrderDtos.Address(
                value.buildingName(), value.room(), value.recipientName(), value.recipientPhone());
    }

    public static AppOrderDtos.QuoteItem toResponse(OrderModels.QuoteItem value) {
        if (value == null) return null;
        return new AppOrderDtos.QuoteItem(
                value.selectedByCustomerId(),
                value.selectedByNickname(),
                value.variantId(),
                value.productName(),
                value.variantName(),
                value.coverImageUrl(),
                value.quantity(),
                value.unitPriceCents(),
                value.payableUnitPriceCents(),
                value.lineAmountCents(),
                value.lineDiscountCents(),
                value.linePayableCents());
    }

    public static AppOrderDtos.Money toResponse(OrderModels.Money value) {
        if (value == null) return null;
        return new AppOrderDtos.Money(
                value.itemsAmountCents(),
                value.discountCents(),
                value.deliveryFeeCents(),
                value.totalCents());
    }

    public static AppOrderDtos.Quote toResponse(OrderModels.Quote value) {
        if (value == null) return null;
        return new AppOrderDtos.Quote(
                value.mode(),
                value.groupId(),
                value.groupVersion(),
                toResponse(value.deliveryAddress()),
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toResponse).toList(),
                toResponse(value.money()),
                value.etaStart(),
                value.etaEnd(),
                value.paymentScenes());
    }

    public static AppOrderDtos.Created toResponse(OrderModels.Created value) {
        if (value == null) return null;
        return new AppOrderDtos.Created(
                value.orderId(),
                value.orderNo(),
                value.lifecycleStatus(),
                value.totalCents(),
                value.paymentExpiresAt());
    }

    public static AppOrderDtos.Submission toResponse(OrderModels.Submission value) {
        if (value == null) return null;
        return new AppOrderDtos.Submission(
                value.state(),
                value.orderId(),
                value.orderNo(),
                value.lifecycleStatus(),
                value.totalCents(),
                value.paymentExpiresAt());
    }

    public static AppOrderDtos.OrderItem toResponse(OrderModels.OrderItem value) {
        if (value == null) return null;
        return new AppOrderDtos.OrderItem(
                value.id(),
                value.selectedByCustomerId(),
                value.selectedByNickname(),
                value.variantId(),
                value.productName(),
                value.variantName(),
                value.coverImageUrl(),
                value.quantity(),
                value.unitPriceCents(),
                value.payableUnitPriceCents(),
                value.lineAmountCents(),
                value.lineDiscountCents(),
                value.linePayableCents());
    }

    public static AppOrderDtos.Delivery toResponse(OrderModels.Delivery value) {
        if (value == null) return null;
        return new AppOrderDtos.Delivery(
                value.courierName(),
                value.courierPhone(),
                value.startedAt(),
                value.deliveredAt(),
                value.stoppedAt());
    }

    public static AppOrderDtos.RefundSummary toResponse(OrderModels.RefundSummary value) {
        if (value == null) return null;
        return new AppOrderDtos.RefundSummary(
                value.id(), value.source(), value.amountCents(), value.status(), value.createdAt());
    }

    public static AppOrderDtos.Detail toResponse(OrderModels.Detail value) {
        if (value == null) return null;
        return new AppOrderDtos.Detail(
                value.id(),
                value.orderNo(),
                value.groupId(),
                value.isPayer(),
                value.lifecycleStatus(),
                value.displayStatus(),
                value.paymentStatus(),
                value.deliveryStatus(),
                value.refundStatus(),
                toResponse(value.deliveryAddress()),
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toResponse).toList(),
                toResponse(value.money()),
                value.receivedAmountCents(),
                value.refundedAmountCents(),
                value.customerNote(),
                value.etaStart(),
                value.etaEnd(),
                value.paymentExpiresAt(),
                value.createdAt(),
                value.paidAt(),
                value.completedAt(),
                value.closedAt(),
                value.closeReason(),
                toResponse(value.delivery()),
                value.refunds() == null
                        ? null
                        : value.refunds().stream().map(OrderConverter::toResponse).toList(),
                value.latestPaymentId(),
                value.allowedActions());
    }

    public static AppOrderDtos.ItemPreview toResponse(OrderModels.ItemPreview value) {
        if (value == null) return null;
        return new AppOrderDtos.ItemPreview(
                value.productName(), value.variantName(), value.coverImageUrl(), value.quantity());
    }

    public static AppOrderDtos.Summary toResponse(OrderModels.Summary value) {
        if (value == null) return null;
        return new AppOrderDtos.Summary(
                value.id(),
                value.orderNo(),
                value.groupId(),
                value.isPayer(),
                value.lifecycleStatus(),
                value.displayStatus(),
                value.paymentStatus(),
                value.deliveryStatus(),
                value.refundStatus(),
                value.itemCount(),
                value.itemPreviews() == null
                        ? null
                        : value.itemPreviews().stream().map(OrderConverter::toResponse).toList(),
                value.totalCents(),
                value.createdAt(),
                value.paymentExpiresAt(),
                value.allowedActions());
    }

    public static AppOrderDtos.Page toResponse(OrderModels.Page value) {
        if (value == null) return null;
        return new AppOrderDtos.Page(
                value.items() == null
                        ? null
                        : value.items().stream().map(OrderConverter::toResponse).toList(),
                value.page(),
                value.pageSize(),
                value.total());
    }

    public static AppOrderDtos.Cancelled toResponse(OrderModels.Cancelled value) {
        if (value == null) return null;
        return new AppOrderDtos.Cancelled(
                value.orderId(), value.lifecycleStatus(), value.closedAt(), value.closeReason());
    }
}
