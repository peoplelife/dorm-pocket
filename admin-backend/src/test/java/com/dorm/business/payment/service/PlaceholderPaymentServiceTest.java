package com.dorm.business.payment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.service.OrderLifecycleService;
import com.dorm.business.payment.entity.PaymentEntity;
import com.dorm.business.payment.gateway.PlaceholderPaymentGateway;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.model.PaymentOrderRow;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

class PlaceholderPaymentServiceTest {
    private final PaymentMapper mapper = mock(PaymentMapper.class);
    private final InventoryService inventory = mock(InventoryService.class);
    private final OrderLifecycleService orders = mock(OrderLifecycleService.class);
    private final DeliveryService delivery = mock(DeliveryService.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final PlaceholderPaymentGateway gateway = spy(new PlaceholderPaymentGateway());
    private final PaymentService service = new PaymentService(
            mapper, gateway, inventory, null, orders, delivery, null, transactions);
    private final LocalDateTime expiry = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);

    private PaymentEntity row(String scene, String status) {
        return new PaymentEntity(7, 3, 1, "LOCAL_P7", scene, status, 890,
                "succeeded".equals(status) ? 890 : null,
                "succeeded".equals(status) ? "LOCAL_LOCAL_P7" : null,
                scene.startsWith("wechat_") ? "wechat" : "alipay", expiry,
                "succeeded".equals(status) ? expiry.minusMinutes(1) : null,
                null, expiry.minusMinutes(15), expiry.minusMinutes(15));
    }

    private void setup(String scene) {
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        var payment = new AtomicReference<>(row(scene, "processing"));
        var order = new AtomicReference<>(new PaymentOrderRow(3, null, 1,
                "pending_payment", "reserved", null, 890, expiry));
        when(mapper.payment(7)).thenAnswer(i -> payment.get());
        when(mapper.lockPayment(7)).thenAnswer(i -> payment.get());
        when(mapper.order(3)).thenAnswer(i -> order.get());
        when(mapper.lockOrder(3)).thenAnswer(i -> order.get());
        when(mapper.paymentByProvider(anyString(), anyString())).thenReturn(null);
        when(mapper.awaitingAuthorization(eq(7L), any())).thenAnswer(i -> {
            payment.set(row(scene, "created"));
            return 1;
        });
        when(mapper.succeeded(eq(7L), eq(890), anyString(), any(), any())).thenAnswer(i -> {
            payment.set(row(scene, "succeeded"));
            return 1;
        });
        doAnswer(i -> {
            order.set(new PaymentOrderRow(3, null, 1, "processing", "committed", 7L, 890, expiry));
            return null;
        }).when(orders).acceptPayment(eq(3L), eq(7L), any(), any());
    }

    @Test
    void bothShellsWaitForPasswordAndCompleteThroughTheExistingOrderTransaction() {
        for (String scene : new String[]{"wechat_h5", "alipay_wap"}) {
            reset(mapper, inventory, orders, delivery);
            setup(scene);
            var result = service.confirm(1, 7, "123456");
            assertEquals("succeeded", result.status());
            assertTrue(result.isAcceptedForOrder());
            assertEquals(890, result.receivedAmountCents());
            verify(inventory).commit(3);
            verify(delivery).prepare(eq(3L), any());
            // A repeated confirmation is a read of the same completed payment.
            assertTrue(service.confirm(1, 7, "654321").isAcceptedForOrder());
            verify(inventory, times(1)).commit(3);
        }
    }

    @Test
    void missingOrInvalidPasswordNeverMutatesThePayment() {
        for (String password : new String[]{"", "12345", "abcdef", "1234567"}) {
            assertEquals(BusinessFailure.INVALID_INPUT,
                    assertThrows(BusinessException.class, () -> service.confirm(1, 7, password)).reason());
        }
        verifyNoInteractions(mapper, inventory, orders, delivery);
    }

    @Test
    void anotherCustomerCannotConfirmThePayment() {
        setup("wechat_h5");
        assertEquals(BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.confirm(2, 7, "123456")).reason());
        verifyNoInteractions(inventory, orders, delivery);
    }

    @Test
    void expiredOrClosedOrderCannotBePaid() {
        setup("alipay_wap");
        when(mapper.lockOrder(3)).thenReturn(new PaymentOrderRow(3, null, 1,
                "closed", "released", null, 890, expiry));
        assertEquals(BusinessFailure.INVALID_ORDER_STATE,
                assertThrows(BusinessException.class, () -> service.confirm(1, 7, "123456")).reason());
        verifyNoInteractions(inventory, orders, delivery);
    }

    @Test
    void expiredPaymentAndClosedPaymentCannotCompleteAnOpenOrder() {
        setup("wechat_h5");
        when(mapper.lockOrder(3)).thenReturn(new PaymentOrderRow(3, null, 1,
                "pending_payment", "reserved", null, 890, expiry.minusHours(1)));
        assertEquals(BusinessFailure.INVALID_ORDER_STATE,
                assertThrows(BusinessException.class, () -> service.confirm(1, 7, "123456")).reason());
        setup("wechat_h5");
        when(mapper.lockPayment(7)).thenReturn(row("wechat_h5", "closed"));
        assertEquals(BusinessFailure.INVALID_ORDER_STATE,
                assertThrows(BusinessException.class, () -> service.confirm(1, 7, "123456")).reason());
        verifyNoInteractions(inventory, orders, delivery);
    }

    @Test
    void sdkGatewayCannotUseThePasswordConfirmationEndpoint() {
        var real = new PaymentService(mapper, new DisabledPaymentGateway(), inventory,
                null, orders, delivery, null, transactions);
        assertEquals(BusinessFailure.FEATURE_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> real.confirm(1, 7, "123456")).reason());
        verifyNoInteractions(mapper, inventory, orders, delivery);
    }

    @Test
    void startAndQueryOfferAuthorizationWithoutClaimingPayment() {
        var gateway = new PlaceholderPaymentGateway();
        for (String scene : new String[]{"wechat_h5", "alipay_wap", "wechat_app", "alipay_app"}) {
            var command = new PaymentGateway.PaymentCommand("LOCAL_P1", "1", scene,
                    scene.startsWith("wechat_") ? "wechat" : "alipay", 890, Instant.now().plusSeconds(900));
            assertEquals("created", gateway.start(command).status());
            assertEquals("created", gateway.query(command).status());
            assertEquals("password", gateway.query(command).launch().type());
            assertNull(gateway.query(command).receivedAmountCents());
            assertEquals("closed", gateway.close(command).status());
        }
        assertThrows(BusinessException.class, () -> gateway.confirm(
                new PaymentGateway.PaymentCommand("REAL_P1", "1", "wechat_h5", "wechat", 890, Instant.now())));
    }

    @Test
    void queryingAnUnconfirmedPasswordPaymentKeepsItReadyForAuthorization() {
        setup("wechat_h5");
        // Existing unconfirmed records may still carry the former processing status.
        assertEquals("created", service.status(1, 7).status());
        verify(mapper).awaitingAuthorization(eq(7L), any());
        verify(mapper, never()).processing(anyLong(), any());
        verifyNoInteractions(inventory, orders, delivery);
    }

    @Test
    void anotherCustomerCannotTriggerAChannelQuery() {
        setup("wechat_h5");
        assertEquals(BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.status(2, 7)).reason());
        verifyNoInteractions(gateway, inventory, orders, delivery);
        verify(mapper, never()).lockPayment(anyLong());
    }

    @Test
    void completedPaymentIsReadWithoutAnotherChannelQuery() {
        setup("wechat_h5");
        service.confirm(1, 7, "123456");
        var result = service.status(1, 7);
        assertEquals("succeeded", result.status());
        assertTrue(result.isAcceptedForOrder());
        assertEquals(890, result.receivedAmountCents());
        verify(gateway, never()).query(any());
        verify(inventory, times(1)).commit(3);
    }

    @Test
    void queryingAnUnresolvedChannelKeepsProcessingUntilVerifiedReceipt() {
        setup("wechat_h5");
        PaymentGateway channel = mock(PaymentGateway.class);
        var queried = new PaymentService(mapper, channel, inventory, null, orders, delivery, null, transactions);
        when(channel.query(any())).thenReturn(new PaymentGateway.PaymentResult(
                "LOCAL_P7", "wechat", "processing", null, null, null, null));
        assertEquals("processing", queried.status(1, 7).status());
        verifyNoInteractions(inventory, orders, delivery);
        var orderOfCalls = inOrder(channel, transactions);
        orderOfCalls.verify(channel).query(any());
        orderOfCalls.verify(transactions).getTransaction(any());
        when(channel.query(any())).thenReturn(new PaymentGateway.PaymentResult(
                "LOCAL_P7", "wechat", "succeeded", 890, "CHANNEL_7", Instant.now(), null));
        var paid = queried.status(1, 7);
        assertEquals("succeeded", paid.status());
        assertTrue(paid.isAcceptedForOrder());
        assertTrue(queried.status(1, 7).isAcceptedForOrder());
        verify(inventory, times(1)).commit(3);
        verify(delivery, times(1)).prepare(eq(3L), any());
        verify(mapper, never()).awaitingAuthorization(anyLong(), any());
    }

    @Test
    void aChannelQueryFailureDoesNotInventACompletedPayment() {
        setup("wechat_h5");
        doThrow(new IllegalStateException("channel unavailable")).when(gateway).query(any());
        assertEquals(BusinessFailure.DEPENDENCY_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> service.status(1, 7)).reason());
        assertEquals("processing", mapper.payment(7).status());
        verifyNoInteractions(inventory, orders, delivery);
    }

    @Test
    void aSlowUnconfirmedQueryCannotRevertAConcurrentSuccessfulConfirmation() {
        setup("wechat_h5");
        doAnswer(invocation -> {
            service.confirm(1, 7, "123456");
            return invocation.callRealMethod();
        }).when(gateway).query(any());
        var paid = service.status(1, 7);
        assertEquals("succeeded", paid.status());
        assertTrue(paid.isAcceptedForOrder());
        verify(mapper, never()).awaitingAuthorization(anyLong(), any());
        verify(inventory, times(1)).commit(3);
    }
}
