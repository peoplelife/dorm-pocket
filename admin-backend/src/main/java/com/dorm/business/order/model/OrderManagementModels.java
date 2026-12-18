package com.dorm.business.order.model;

import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.order.entity.OrderItemEntity;

import java.time.LocalDateTime;
import java.util.List;

public final class OrderManagementModels {
    private OrderManagementModels() {}

    public record Filter(String orderNo, Long payerCustomerId, String type, String lifecycleStatus,
            String deliveryStatus, String paymentStatus, String refundStatus,
            LocalDateTime createdFrom, LocalDateTime createdTo) {}

    public record Facts(OrderEntity order, List<OrderItemEntity> items, OrderDeliveryRow delivery,
            List<OrderPaymentRow> payments, List<OrderRefundRow> refunds) {}

    public record Page(List<Facts> list, long total) {}

    public record PaymentBrief(long id, String status, String provider, String scene,
            int requestedAmountCents, Integer receivedAmountCents, long refundedAmountCents,
            LocalDateTime createdAt, LocalDateTime succeededAt, LocalDateTime closedAt) {}
}
