package com.dorm.business.order.service;


import static org.junit.jupiter.api.Assertions.*;

import com.dorm.business.error.BusinessException;
import com.dorm.business.order.model.OrderModels;

import org.junit.jupiter.api.Test;

import java.util.List;

class OrderPricingTest {
    @Test
    void groupDiscountDoesNotGetSubtractedTwiceAndThresholdUsesPayableGoods() {
        var lines =
                List.of(
                        new OrderModels.QuoteItem(
                                "1", "同学", "3", "薯片", "原味", null, 2, 500, 400, 1000, 200, 800));
        assertEquals(
                new OrderModels.Money(1000, 200, 100, 900), OrderPricing.money(lines, 100, 900));
        assertEquals(new OrderModels.Money(1000, 200, 0, 800), OrderPricing.money(lines, 100, 800));
    }

    @Test
    void amountsOutsideMysqlIntAreRejectedBeforeTruncation() {
        var lines =
                List.of(
                        new OrderModels.QuoteItem(
                                "1",
                                "同学",
                                "3",
                                "商品",
                                "规格",
                                null,
                                99,
                                Integer.MAX_VALUE,
                                Integer.MAX_VALUE,
                                0,
                                0,
                                0));
        assertThrows(BusinessException.class, () -> OrderPricing.money(lines, 0, null));
    }

    @Test
    void confirmationMustMatchEachMemberVariantAndUnitPriceNotOnlyTotal() {
        var money = new OrderModels.Money(1000, 200, 100, 900);
        var line =
                new OrderModels.QuoteItem(
                        "1", "同学", "3", "薯片", "原味", null, 2, 500, 400, 1000, 200, 800);
        var wrong =
                new OrderModels.Confirmation(
                        null,
                        List.of(new OrderModels.ConfirmationItem("2", "3", 2, 500, 400)),
                        money);
        assertThrows(
                BusinessException.class,
                () -> OrderPricing.confirm(null, List.of(line), money, wrong));
        assertDoesNotThrow(
                () ->
                        OrderPricing.confirm(
                                null,
                                List.of(line),
                                money,
                                new OrderModels.Confirmation(
                                        null,
                                        List.of(
                                                new OrderModels.ConfirmationItem(
                                                        "1", "3", 2, 500, 400)),
                                        money)));
    }
}
