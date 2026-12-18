package com.dorm.business.payment.service;

import static org.junit.jupiter.api.Assertions.*;

import com.dorm.business.delivery.mapper.DeliveryMapper;
import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.service.OrderLifecycleService;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.gateway.PlaceholderPaymentGateway;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.model.PaymentModels.PaymentStatusResponse;
import com.dorm.business.refund.mapper.RefundMapper;
import com.dorm.business.refund.service.RefundService;
import com.dorm.business.refund.service.SystemRefundService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class PaymentMySqlTest {
    private MySqlTestSupport db;
    private PaymentService service;
    private RefundService refunds;
    private InventoryService inventory;
    private TestGateway gateway;
    private OrderLifecycleService orderLifecycle;
    private DeliveryService delivery;

    @BeforeEach
    void setup() throws Exception {
        db = new MySqlTestSupport();
        gateway = new TestGateway();
        inventory = new InventoryService(db.mapper(InventoryMapper.class));
        orderLifecycle = new OrderLifecycleService(db.mapper(OrderMapper.class));
        delivery = new DeliveryService(db.mapper(DeliveryMapper.class), orderLifecycle);
        service =
                new PaymentService(
                        db.mapper(PaymentMapper.class),
                        gateway,
                        inventory,
                        new GroupLifecycleService(db.mapper(GroupMapper.class)),
                        orderLifecycle,
                        delivery,
                        new SystemRefundService(db.mapper(RefundMapper.class)),
                        db.transactions);
        refunds =
                new RefundService(
                        db.mapper(RefundMapper.class),
                        new PaymentAccountingService(db.mapper(PaymentMapper.class)),
                        gateway,
                        delivery,
                        orderLifecycle,
                        db.transactions);
        db.jdbc.update(
                "INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800000001','付款人','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,'13800000002','他人','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO categories(id,name,enabled,sort_order,created_at,updated_at) VALUES(1,'零食',1,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO products(id,category_id,name,cover_image_url,status,sort_order,created_at,updated_at) VALUES(1,1,'饼干','https://example.test/biscuit.jpg','active',0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO product_variants(id,product_id,name,price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(1,1,'原味',1000,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        order(1);
    }

    @AfterEach
    void close() throws Exception {
        if (db != null) db.close();
    }

    private void order(long id) {
        db.jdbc.update(
                "INSERT INTO orders(id,order_no,payer_customer_id,submission_key,lifecycle_status,inventory_status,items_amount_cents,discount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) "
                        + "VALUES(?,?,1,?,'pending_payment','reserved',2000,0,0,2000,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 MINUTE),'一号楼','付款人','13800000001',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 MINUTE),JSON_OBJECT('deliveryFeeCents',0,'freeDeliveryThresholdCents',NULL),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                id,
                "ORDER" + id,
                UUID.randomUUID().toString());
        db.jdbc.update(
                "INSERT INTO order_items(order_id,selected_by_customer_id,selected_by_nickname,variant_id,product_name,variant_name,quantity,unit_price_cents,payable_unit_price_cents,created_at) VALUES(?,1,'付款人',1,'饼干','原味',2,1000,1000,UTC_TIMESTAMP(6))",
                id);
        db.jdbc.update(
                "UPDATE product_variants SET reserved_quantity=reserved_quantity+2 WHERE id=1");
    }

    private PaymentService mockService() {
        return mockService(db.mapper(PaymentMapper.class));
    }

    private PaymentService mockService(PaymentMapper mapper) {
        return new PaymentService(mapper, new PlaceholderPaymentGateway(),
                inventory, new GroupLifecycleService(db.mapper(GroupMapper.class)), orderLifecycle,
                delivery, new SystemRefundService(db.mapper(RefundMapper.class)), db.transactions);
    }

    @Test
    void concurrentMockConfirmationOnlyCommitsStockAndPreparesDeliveryOnce() throws Exception {
        var mock = mockService();
        long id = Long.parseLong(mock.create(1, 1, "h5", "wechat_h5").response().paymentId());
        assertEquals("pending_payment", db.jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        CountDownLatch beforeOrderLock = new CountDownLatch(1);
        CountDownLatch allowOrderLock = new CountDownLatch(1);
        PaymentMapper delegate = db.mapper(PaymentMapper.class);
        PaymentMapper waiting = (PaymentMapper) Proxy.newProxyInstance(
                PaymentMapper.class.getClassLoader(), new Class<?>[] {PaymentMapper.class},
                (proxy, method, arguments) -> {
                    if ("lockOrder".equals(method.getName())) {
                        beforeOrderLock.countDown();
                        if (!allowOrderLock.await(10, TimeUnit.SECONDS))
                            throw new IllegalStateException("confirmation order lock test timed out");
                    }
                    try {
                        return method.invoke(delegate, arguments);
                    } catch (InvocationTargetException failure) {
                        throw failure.getCause();
                    }
                });
        var waitingConfirmation = mockService(waiting);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<PaymentStatusResponse> result = executor.submit(() -> waitingConfirmation.confirm(1, id, "654321"));
            try {
                // The waiting request has read the old payment/order before the other commits.
                assertTrue(beforeOrderLock.await(10, TimeUnit.SECONDS));
                assertTrue(mock.confirm(1, id, "123456").isAcceptedForOrder());
            } finally {
                allowOrderLock.countDown();
            }
            var repeated = result.get(10, TimeUnit.SECONDS);
            assertEquals("succeeded", repeated.status());
            assertTrue(repeated.isAcceptedForOrder());
        }
        assertEquals(1, count("payments"));
        assertEquals(1, count("deliveries"));
        assertEquals(8, db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(0, db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(1, db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE kind='sale'", Integer.class));
    }

    @Test
    void switchingMockMethodClosesOldPaymentAndOnlyTheNewPaymentCanComplete() {
        var mock = mockService();
        long old = Long.parseLong(mock.create(1, 1, "h5", "wechat_h5").response().paymentId());
        long current = Long.parseLong(mock.create(1, 1, "h5", "alipay_wap").response().paymentId());
        assertNotEquals(old, current);
        assertEquals("closed", mock.status(1, old).status());
        assertThrows(BusinessException.class, () -> mock.confirm(1, old, "123456"));
        assertTrue(mock.confirm(1, current, "123456").isAcceptedForOrder());
        assertEquals(1, count("deliveries"));
    }

    @Test
    void sameSceneConcurrentRequestsReuseOneMerchantPaymentAndUnknownOutcomeCannotChangeScene()
            throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var calls =
                    executor.invokeAll(
                            List.of(
                                    () ->
                                            service.create(1, 1, "h5", "wechat_h5")
                                                    .response()
                                                    .paymentId(),
                                    () ->
                                            service.create(1, 1, "h5", "wechat_h5")
                                                    .response()
                                                    .paymentId()));
            assertEquals(calls.get(0).get(), calls.get(1).get());
        }
        assertEquals(1, count("payments"));
        assertEquals(1, gateway.starts.get());
        assertEquals(
                BusinessFailure.PAYMENT_UNCONFIRMED,
                assertThrows(
                                BusinessException.class,
                                () -> service.create(1, 1, "h5", "alipay_wap"))
                        .reason());
    }

    @Test
    void duplicateVerifiedReceiptOnlyDeductsStockAndCreatesDeliveryOnce() {
        var created = service.create(1, 1, "h5", "wechat_h5");
        long id = Long.parseLong(created.response().paymentId());
        gateway.pay = true;
        service.reconcile(id);
        service.reconcile(id);
        assertTrue(service.status(1, id).isAcceptedForOrder());
        assertEquals(
                "processing",
                db.jdbc.queryForObject(
                        "SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        assertEquals(
                8,
                db.jdbc.queryForObject(
                        "SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(
                0,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT COUNT(*) FROM stock_movements WHERE kind='sale'", Integer.class));
        assertEquals(1, count("deliveries"));
        assertEquals(
                BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.status(2, id)).reason());
    }

    @Test
    void lateReceiptRecordsRealMoneyAndOnlyOneSystemRefundWithoutReopeningOrder() {
        long id = Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        service.ensureClosable(1);
        db.tx(
                () -> {
                    inventory.release(1, "system:order");
                    db.jdbc.update(
                            "UPDATE orders SET lifecycle_status='closed',closed_at=UTC_TIMESTAMP(6),close_reason='取消' WHERE id=1");
                });
        gateway.pay = true;
        service.reconcile(id);
        service.reconcile(id);
        assertEquals("succeeded", service.status(1, id).status());
        assertFalse(service.status(1, id).isAcceptedForOrder());
        assertEquals(
                "closed",
                db.jdbc.queryForObject(
                        "SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        assertEquals(
                10,
                db.jdbc.queryForObject(
                        "SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(0, count("deliveries"));
        assertEquals(1, count("refund_requests"));
        assertEquals(
                "system",
                db.jdbc.queryForObject("SELECT source FROM refund_requests", String.class));
    }

    @Test
    void changedAmountCannotBeUsedForFulfilmentAndRefundIsForActualReceipt() {
        long id = Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        gateway.pay = true;
        gateway.received = 1900;
        service.reconcile(id);
        assertFalse(service.status(1, id).isAcceptedForOrder());
        assertEquals(
                1900,
                db.jdbc.queryForObject("SELECT amount_cents FROM refund_requests", Integer.class));
        assertEquals(
                10,
                db.jdbc.queryForObject(
                        "SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(0, count("deliveries"));
    }

    @Test
    void absentChannelStatusIsDependencyFailureAndNeverConfirmsPaymentOrRefund() {
        long payment =
                Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        gateway.paymentStatusMissing = true;
        assertEquals(
                BusinessFailure.DEPENDENCY_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> service.reconcile(payment)).reason());
        assertEquals(
                "pending_payment",
                db.jdbc.queryForObject(
                        "SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        assertEquals(0, count("deliveries"));
        gateway.paymentStatusMissing = false;
        gateway.pay = true;
        service.reconcile(payment);
        long refundId = Long.parseLong(refunds.create(1, 1, "申请退款").refundRequestId());
        refunds.review(refundId, true, "staff:1", "同意", true);
        gateway.refundStatusMissing = true;
        assertEquals(
                BusinessFailure.DEPENDENCY_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> refunds.executeApproved(refundId))
                        .reason());
        assertEquals(0, refunds.detail(1, refundId).refundedAmountCents());
        assertEquals("processing", refunds.detail(1, refundId).status());
    }

    @Test
    void refundTimeoutQueriesOriginalMerchantNumberAndConfirmedRefundNeverRestocksOrPaysTwice() {
        long payment =
                Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        gateway.pay = true;
        service.reconcile(payment);
        var request = refunds.create(1, 1, "缺货退款");
        long refundId = Long.parseLong(request.refundRequestId());
        assertEquals(
                BusinessFailure.REFUND_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> refunds.create(1, 1, "重复申请")).reason());
        assertEquals(
                BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> refunds.detail(2, refundId)).reason());
        assertEquals(
                BusinessFailure.INVALID_ORDER_STATE,
                assertThrows(
                                BusinessException.class,
                                () -> refunds.review(refundId, true, "staff:1", "同意", false))
                        .reason());
        refunds.review(refundId, true, "staff:1", "同意", true);
        gateway.timeoutRefund = true;
        assertEquals(
                BusinessFailure.DEPENDENCY_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> refunds.executeApproved(refundId))
                        .reason());
        String merchant =
                db.jdbc.queryForObject(
                        "SELECT merchant_refund_no FROM refund_transactions", String.class);
        assertEquals("processing", refunds.detail(1, refundId).status());
        assertEquals(0, refunds.detail(1, refundId).refundedAmountCents());
        gateway.refundSucceeded = true;
        refunds.executeApproved(refundId);
        refunds.executeApproved(refundId);
        assertEquals(1, count("refund_transactions"));
        assertEquals(merchant, gateway.lastRefund.merchantRefundNo());
        assertEquals("succeeded", refunds.detail(1, refundId).status());
        assertEquals(2000, refunds.detail(1, refundId).refundedAmountCents());
        assertEquals(
                "closed",
                db.jdbc.queryForObject(
                        "SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        assertEquals(
                8,
                db.jdbc.queryForObject(
                        "SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(
                BusinessFailure.REFUND_UNAVAILABLE,
                assertThrows(BusinessException.class, () -> refunds.create(1, 1, "已全额退款"))
                        .reason());
    }

    @Test
    void refundQuotaIsReadAfterWaitingForTheOrderLock() throws Exception {
        long payment =
                Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        gateway.pay = true;
        service.reconcile(payment);
        long refundId = Long.parseLong(refunds.create(1, 1, "退款申请").refundRequestId());
        refunds.review(refundId, true, "staff:1", "同意", true);
        refunds.executeApproved(refundId);
        CountDownLatch beforeOrderLock = new CountDownLatch(1);
        CountDownLatch allowOrderLock = new CountDownLatch(1);
        PaymentMapper delegate = db.mapper(PaymentMapper.class);
        PaymentMapper waiting =
                (PaymentMapper)
                        Proxy.newProxyInstance(
                                PaymentMapper.class.getClassLoader(),
                                new Class<?>[] {PaymentMapper.class},
                                (proxy, method, arguments) -> {
                                    if ("lockOrder".equals(method.getName())) {
                                        beforeOrderLock.countDown();
                                        if (!allowOrderLock.await(10, TimeUnit.SECONDS))
                                            throw new IllegalStateException(
                                                    "order lock test timed out");
                                    }
                                    try {
                                        return method.invoke(delegate, arguments);
                                    } catch (InvocationTargetException failure) {
                                        throw failure.getCause();
                                    }
                                });
        RefundService applicant =
                new RefundService(
                        db.mapper(RefundMapper.class),
                        new PaymentAccountingService(waiting),
                        gateway,
                        delivery,
                        orderLifecycle,
                        db.transactions);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<BusinessFailure> result =
                    executor.submit(
                            () ->
                                    assertThrows(
                                                    BusinessException.class,
                                                    () -> applicant.create(1, 1, "并发再次申请"))
                                            .reason());
            try {
                assertTrue(beforeOrderLock.await(10, TimeUnit.SECONDS));
                gateway.refundSucceeded = true;
                refunds.executeApproved(refundId);
            } finally {
                allowOrderLock.countDown();
            }
            assertEquals(BusinessFailure.REFUND_UNAVAILABLE, result.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, count("refund_requests"));
    }

    @Test
    void refundAfterDeliveryPreservesCompletedDeliveryAndNeverRestocks() {
        long payment =
                Long.parseLong(service.create(1, 1, "h5", "wechat_h5").response().paymentId());
        gateway.pay = true;
        service.reconcile(payment);
        db.tx(() -> delivery.start(1, "配送员", "13800000003"));
        db.tx(() -> delivery.delivered(1));
        long refundId = Long.parseLong(refunds.create(1, 1, "售后退款").refundRequestId());
        refunds.review(refundId, true, "staff:1", "同意", false);
        gateway.refundSucceeded = true;
        refunds.executeApproved(refundId);
        assertEquals("succeeded", refunds.detail(1, refundId).status());
        assertEquals(
                "completed",
                db.jdbc.queryForObject(
                        "SELECT lifecycle_status FROM orders WHERE id=1", String.class));
        assertEquals(
                "delivered",
                db.jdbc.queryForObject(
                        "SELECT status FROM deliveries WHERE order_id=1", String.class));
        assertEquals(
                8,
                db.jdbc.queryForObject(
                        "SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(
                0,
                db.jdbc.queryForObject(
                        "SELECT COUNT(*) FROM stock_movements WHERE kind='restock'",
                        Integer.class));
    }

    private int count(String table) {
        if (!List.of("payments", "deliveries", "refund_requests", "refund_transactions")
                .contains(table)) throw new IllegalArgumentException();
        return db.jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private static final class TestGateway implements PaymentGateway {
        final AtomicInteger starts = new AtomicInteger();
        volatile boolean pay,
                timeoutRefund,
                refundSucceeded,
                paymentStatusMissing,
                refundStatusMissing;
        volatile int received = 2000;
        volatile RefundCommand lastRefund;

        public List<String> scenes(String client) {
            return "h5".equals(client)
                    ? List.of("wechat_h5", "alipay_wap")
                    : List.of("wechat_app", "alipay_app");
        }

        public PaymentResult start(PaymentCommand c) {
            starts.incrementAndGet();
            return pending(c);
        }

        public PaymentResult query(PaymentCommand c) {
            if (paymentStatusMissing)
                return new PaymentResult(
                        c.merchantPaymentNo(), c.provider(), null, null, null, null, null);
            return pay ? success(c) : pending(c);
        }

        public PaymentResult close(PaymentCommand c) {
            return pay
                    ? success(c)
                    : new PaymentResult(
                            c.merchantPaymentNo(), c.provider(), "closed", null, null, null, null);
        }

        public RefundResult refund(RefundCommand c) {
            lastRefund = c;
            if (timeoutRefund) throw new IllegalStateException("test-only timeout");
            return queryRefund(c);
        }

        public RefundResult queryRefund(RefundCommand c) {
            lastRefund = c;
            return new RefundResult(
                    c.merchantRefundNo(),
                    c.provider(),
                    refundStatusMissing ? null : refundSucceeded ? "succeeded" : "processing",
                    c.amountCents(),
                    refundSucceeded ? "provider-refund-" + c.merchantRefundNo() : null,
                    refundSucceeded ? Instant.now() : null,
                    null);
        }

        private PaymentResult pending(PaymentCommand c) {
            return new PaymentResult(
                    c.merchantPaymentNo(), c.provider(), "processing", null, null, null, null);
        }

        private PaymentResult success(PaymentCommand c) {
            return new PaymentResult(
                    c.merchantPaymentNo(),
                    c.provider(),
                    "succeeded",
                    received,
                    "provider-payment-" + c.merchantPaymentNo(),
                    Instant.now(),
                    null);
        }
    }
}
