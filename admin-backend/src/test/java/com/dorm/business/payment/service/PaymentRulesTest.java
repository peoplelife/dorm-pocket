package com.dorm.business.payment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.payment.gateway.PaymentGateway;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.List;

class PaymentRulesTest {
    @Test
    void placeholderListsWechatAndAlipayForEachClientButNeverCharges() {
        PaymentGateway gateway = new DisabledPaymentGateway();
        assertEquals(List.of("wechat_h5", "alipay_wap"), gateway.scenes("h5"));
        assertEquals(List.of("wechat_app", "alipay_app"), gateway.scenes("ios"));
        assertEquals(List.of("wechat_app", "alipay_app"), gateway.scenes("android"));
        assertTrue(gateway.scenes("unknown").isEmpty());
        assertThrows(
                RuntimeException.class,
                () ->
                        gateway.start(
                                new PaymentGateway.PaymentCommand(
                                        "P1",
                                        "1",
                                        "wechat_h5",
                                        "wechat",
                                        2000,
                                        Instant.parse("2026-11-26T12:00:00Z"))));
    }

    @Test
    void placeholderPaymentRejectsBeforeStartingATransactionOrWritingAnUnresolvedRecord() {
        var mapper = mock(PaymentMapper.class);
        var transactions = mock(PlatformTransactionManager.class);
        var service = new PaymentService(
                mapper, new DisabledPaymentGateway(), null, null, null, null, null, transactions);
        for (String scene : List.of("wechat_h5", "alipay_wap")) {
            var failure = assertThrows(BusinessException.class, () -> service.create(1, 1, "h5", scene));
            assertEquals(BusinessFailure.FEATURE_UNAVAILABLE, failure.reason());
            assertEquals("支付暂未接入，请稍后再试", failure.getMessage());
        }
        verifyNoInteractions(mapper, transactions);
    }

    @Test
    void nativeSceneCannotBeUsedByBrowserAndUnknownClientIsRejected() {
        assertTrue(PaymentRules.sceneMatchesClient("wechat_h5", "h5"));
        assertTrue(PaymentRules.sceneMatchesClient("wechat_app", "ios"));
        assertFalse(PaymentRules.sceneMatchesClient("wechat_app", "h5"));
        assertFalse(PaymentRules.sceneMatchesClient("alipay_wap", "android"));
        assertFalse(PaymentRules.sceneMatchesClient("wechat_app", "unknown"));
        assertFalse(PaymentRules.sceneMatchesClient(null, "h5"));
        assertFalse(PaymentRules.sceneMatchesClient("wechat_app", null));
    }

    @Test
    void refundBudgetCountsConfirmedAndInFlightMoney() {
        assertEquals(500, PaymentRules.remaining(2000, 1000, 500));
        assertThrows(RuntimeException.class, () -> PaymentRules.remaining(2000, 1500, 600));
    }

    @Test
    void receiptOnlyFulfilsOpenReservedOrderWithExactAmountAndTimelyPayment() {
        Instant expiry = Instant.parse("2026-11-26T12:00:00Z");
        assertTrue(
                PaymentRules.canAccept(
                        "pending_payment",
                        "reserved",
                        null,
                        2000,
                        2000,
                        expiry.minusSeconds(1),
                        expiry));
        assertFalse(
                PaymentRules.canAccept(
                        "closed", "released", null, 2000, 2000, expiry.minusSeconds(1), expiry));
        assertFalse(
                PaymentRules.canAccept(
                        "pending_payment",
                        "reserved",
                        null,
                        2000,
                        1999,
                        expiry.minusSeconds(1),
                        expiry));
        assertFalse(
                PaymentRules.canAccept(
                        "pending_payment",
                        "reserved",
                        5L,
                        2000,
                        2000,
                        expiry.minusSeconds(1),
                        expiry));
        assertFalse(
                PaymentRules.canAccept(
                        "pending_payment",
                        "reserved",
                        null,
                        2000,
                        2000,
                        expiry.plusSeconds(1),
                        expiry));
    }
}
