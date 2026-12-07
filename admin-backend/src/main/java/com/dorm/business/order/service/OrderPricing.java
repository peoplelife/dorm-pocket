package com.dorm.business.order.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.order.model.OrderModels;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

final class OrderPricing {
    private OrderPricing() {}

    static int cents(long value) {
        if (value < 0 || value > Integer.MAX_VALUE)
            throw BusinessException.field("money", "订单金额超出支持范围");
        return (int) value;
    }

    static OrderModels.Money money(List<OrderModels.QuoteItem> items, int fee, Integer threshold) {
        long original = 0, payable = 0;
        for (var item : items) {
            original += (long) item.unitPriceCents() * item.quantity();
            payable += (long) item.payableUnitPriceCents() * item.quantity();
        }
        int delivery = threshold != null && payable >= threshold ? 0 : fee;
        return new OrderModels.Money(
                cents(original), cents(original - payable), delivery, cents(payable + delivery));
    }

    static void confirm(
            String version,
            List<OrderModels.QuoteItem> lines,
            OrderModels.Money money,
            OrderModels.Confirmation confirmation) {
        if (confirmation == null || confirmation.items() == null || confirmation.money() == null)
            throw BusinessException.field("confirmation", "请确认当前报价");
        if (!Objects.equals(version, confirmation.groupVersion()))
            throw BusinessException.of(BusinessFailure.GROUP_CHANGED);
        Comparator<OrderModels.ConfirmationItem> order =
                Comparator.comparing(
                                OrderModels.ConfirmationItem::selectedByCustomerId,
                                Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(
                                OrderModels.ConfirmationItem::variantId,
                                Comparator.nullsFirst(Comparator.naturalOrder()));
        var expected =
                lines.stream()
                        .map(
                                i ->
                                        new OrderModels.ConfirmationItem(
                                                i.selectedByCustomerId(),
                                                i.variantId(),
                                                i.quantity(),
                                                i.unitPriceCents(),
                                                i.payableUnitPriceCents()))
                        .sorted(order)
                        .toList();
        if (confirmation.items().stream().anyMatch(Objects::isNull)
                || !money.equals(confirmation.money())
                || !expected.equals(confirmation.items().stream().sorted(order).toList()))
            throw BusinessException.of(BusinessFailure.PRICE_CHANGED);
    }
}
