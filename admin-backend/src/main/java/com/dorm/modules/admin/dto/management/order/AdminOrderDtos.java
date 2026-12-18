package com.dorm.modules.admin.dto.management.order;

import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.error.BusinessException;
import com.dorm.business.order.entity.OrderItemEntity;
import com.dorm.business.order.model.OrderDeliveryRow;
import com.dorm.business.order.model.OrderManagementModels.Facts;
import com.dorm.business.order.model.OrderManagementModels.PaymentBrief;
import com.dorm.business.order.model.OrderModels;
import com.dorm.business.order.model.OrderRefundRow;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

public final class AdminOrderDtos {
    private AdminOrderDtos() {}

    public record CloseRequest(
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 240)
            @Schema(description = "人工关单原因，1至240字符") String reason) {
        @JsonAnySetter
        public void unknown(String name, JsonNode ignored) {
            throw BusinessException.field(name, "只接受关闭原因，不接受其他订单变更字段");
        }
    }

    public record Closed(@Schema(description = "订单ID字符串") String id, String lifecycleStatus,
            Instant closedAt, String closeReason, @Schema(description = "是否本次首次关闭；false返回原事实") boolean changed) {
        public static Closed from(OrderModels.Cancelled fact, boolean changed) {
            return new Closed(fact.orderId(), fact.lifecycleStatus(), fact.closedAt(), fact.closeReason(), changed);
        }
    }

    @Schema(description = "订单成交摘要，付款/退款状态保持独立原事实")
    public record Summary(String id, String orderNo, String payerCustomerId, String groupId, String type,
            String lifecycleStatus, String inventoryStatus, String deliveryStatus, List<String> paymentStatuses,
            List<String> refundStatuses, int quantity, int totalCents, String buildingName, Instant createdAt,
            Instant paymentExpiresAt, List<String> allowedActions) {
        public static Summary from(Facts facts, List<String> actions) {
            var o = facts.order();
            return new Summary(Long.toString(o.id()), o.orderNo(), Long.toString(o.payerCustomerId()), AdminOrderDtos.id(o.groupId()),
                    o.groupId() == null ? "single" : "group", o.lifecycleStatus(), o.inventoryStatus(),
                    facts.delivery() == null ? null : facts.delivery().status(), AdminOrderDtos.paymentStatuses(facts), AdminOrderDtos.refundStatuses(facts),
                    AdminOrderDtos.quantity(facts), o.totalCents(), o.buildingName(), utc(o.createdAt()), utc(o.paymentExpiresAt()), actions);
        }
    }

    @Schema(description = "完整成交详情；未获资金权限时对应摘要字段从JSON省略")
    public record Detail(String id, String orderNo, String payerCustomerId, String groupId, String type,
            String lifecycleStatus, String inventoryStatus, String deliveryStatus, List<String> paymentStatuses,
            List<String> refundStatuses, int quantity, int totalCents, String buildingName, Instant createdAt,
            Instant paymentExpiresAt, List<String> allowedActions, List<Item> items, Money money,
            Address deliveryAddress, boolean contactVisible, String customerNote, Instant etaStart, Instant etaEnd,
            Instant paidAt, Instant completedAt, Instant closedAt, String closeReason, Delivery delivery,
            @JsonInclude(JsonInclude.Include.NON_NULL) @Schema(description = "有finance:payment:read才返回") List<Payment> payments,
            @JsonInclude(JsonInclude.Include.NON_NULL) @Schema(description = "有finance:refund:read才返回") List<Refund> refunds) {
        public static Detail from(Facts facts, boolean contactVisible, List<String> actions,
                List<Payment> payments, List<Refund> refunds) {
            var o = facts.order();
            return new Detail(Long.toString(o.id()), o.orderNo(), Long.toString(o.payerCustomerId()), AdminOrderDtos.id(o.groupId()),
                    o.groupId() == null ? "single" : "group", o.lifecycleStatus(), o.inventoryStatus(),
                    facts.delivery() == null ? null : facts.delivery().status(), AdminOrderDtos.paymentStatuses(facts), AdminOrderDtos.refundStatuses(facts),
                    AdminOrderDtos.quantity(facts), o.totalCents(), o.buildingName(), utc(o.createdAt()), utc(o.paymentExpiresAt()), actions,
                    AdminOrderDtos.items(facts), new Money(o.itemsAmountCents(), o.discountCents(), o.deliveryFeeCents(), o.totalCents()),
                    Address.from(o, contactVisible), contactVisible, contactVisible ? o.customerNote() : null,
                    utc(o.etaStart()), utc(o.etaEnd()), utc(o.paidAt()), utc(o.completedAt()), utc(o.closedAt()),
                    o.closeReason(), Delivery.from(facts.delivery(), contactVisible), payments, refunds);
        }
    }

    @Schema(name = "AdminOrderItem", description = "下单时固定的成交明细，保留选购成员归属")
    public record Item(String id, String selectedByCustomerId, String selectedByNickname, String variantId,
            String productName, String variantName, String coverImageUrl, int quantity, int unitPriceCents,
            int payableUnitPriceCents, int originalCents, int discountCents, int subtotalCents) {
        public static Item from(OrderItemEntity i) {
            return new Item(Long.toString(i.id()), Long.toString(i.selectedByCustomerId()), i.selectedByNickname(),
                    Long.toString(i.variantId()), i.productName(), i.variantName(), i.coverImageUrl(), i.quantity(),
                    i.unitPriceCents(), i.payableUnitPriceCents(), Math.multiplyExact(i.unitPriceCents(), i.quantity()),
                    Math.multiplyExact(i.unitPriceCents() - i.payableUnitPriceCents(), i.quantity()),
                    Math.multiplyExact(i.payableUnitPriceCents(), i.quantity()));
        }
    }

    public record Money(int itemsAmountCents, int discountCents, int deliveryFeeCents, int totalCents) {}

    @Schema(description = "成交收货快照；无历史隐私权限且非当前履约时姓名电话脱敏，房间隐藏")
    public record Address(String buildingName, String room, String recipientName, String recipientPhone) {
        public static Address from(OrderEntity o, boolean visible) {
            return new Address(o.buildingName(), visible ? o.room() : null,
                    visible ? o.recipientName() : maskedName(o.recipientName()),
                    visible ? o.recipientPhone() : maskedPhone(o.recipientPhone()));
        }
    }

    public record Delivery(String id, String status, String courierName, String courierPhone,
            Instant startedAt, Instant deliveredAt, Instant stoppedAt) {
        public static Delivery from(OrderDeliveryRow d, boolean visible) {
            return d == null ? null : new Delivery(Long.toString(d.id()), d.status(),
                    visible ? d.courierName() : maskedName(d.courierName()),
                    visible ? d.courierPhone() : maskedPhone(d.courierPhone()),
                    utc(d.startedAt()), utc(d.deliveredAt()), utc(d.stoppedAt()));
        }
    }

    public record Payment(String id, String status, String provider, String scene, int requestedAmountCents,
            Integer receivedAmountCents, long refundedAmountCents, boolean accepted,
            Instant createdAt, Instant succeededAt, Instant closedAt) {
        public static Payment from(PaymentBrief p, Long acceptedPaymentId) {
            return new Payment(Long.toString(p.id()), p.status(), p.provider(), p.scene(), p.requestedAmountCents(),
                    p.receivedAmountCents(), p.refundedAmountCents(), acceptedPaymentId != null && acceptedPaymentId == p.id(),
                    utc(p.createdAt()), utc(p.succeededAt()), utc(p.closedAt()));
        }
    }

    public record Refund(String id, String paymentId, String source, int amountCents, String status, Instant createdAt) {
        public static Refund from(OrderRefundRow r) {
            return new Refund(Long.toString(r.id()), Long.toString(r.paymentId()), r.source(), r.amountCents(), r.status(), utc(r.createdAt()));
        }
    }

    public static List<Item> items(Facts facts) { return facts.items().stream().map(Item::from).toList(); }
    public static int quantity(Facts facts) { return facts.items().stream().mapToInt(OrderItemEntity::quantity).sum(); }
    public static Instant utc(LocalDateTime value) { return value == null ? null : value.toInstant(ZoneOffset.UTC); }
    private static String id(Long value) { return value == null ? null : value.toString(); }
    private static List<String> paymentStatuses(Facts facts) { return facts.payments().stream().map(p -> p.status()).distinct().toList(); }
    private static List<String> refundStatuses(Facts facts) { return facts.refunds().stream().map(r -> r.status()).distinct().toList(); }

    public static String maskedName(String value) {
        if (value == null || value.isBlank()) return value;
        return value.codePointCount(0, value.length()) == 1 ? "*" : value.substring(0, value.offsetByCodePoints(0, 1)) + "**";
    }

    public static String maskedPhone(String value) {
        if (value == null || value.isBlank()) return value;
        return value.length() >= 8 ? value.substring(0, 3) + "****" + value.substring(value.length() - 4)
                : value.length() >= 5 ? value.substring(0, 1) + "****" + value.substring(value.length() - 2) : "***";
    }
}
