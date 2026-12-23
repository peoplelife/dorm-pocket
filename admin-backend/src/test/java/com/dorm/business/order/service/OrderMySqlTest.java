package com.dorm.business.order.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.model.OrderModels;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.shop.mapper.ShopMapper;
import com.dorm.business.shop.service.ShopService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.*;
import java.util.concurrent.*;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class OrderMySqlTest {
    MySqlTestSupport db;
    OrderService orders;

    @BeforeEach
    void start() throws Exception {
        db = new MySqlTestSupport();
        db.jdbc.update(
                "INSERT INTO customers(id,username,password_hash,nickname,status,created_at,updated_at) VALUES(1,'student1','test-hash','一号','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,'student2','test-hash','二号','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO customer_addresses(id,customer_id,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(1,1,'一号楼','101','张同学','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO shop_settings(id,name,delivery_fee_cents,eta_min_minutes,eta_max_minutes,payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,created_at,updated_at) VALUES(1,'测试店铺',100,10,20,15,2,6,30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO categories(id,name,created_at,updated_at) VALUES(1,'零食',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'薯片','https://example.test/chips.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO product_variants(id,product_id,name,price_cents,group_price_cents,on_hand_quantity,created_at,updated_at) VALUES(1,1,'原味',500,400,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        var gateway = new DisabledPaymentGateway();
        var inventory = new InventoryService(db.mapper(InventoryMapper.class));
        orders =
                new OrderService(
                        db.mapper(OrderMapper.class),
                        new ShopService(db.mapper(ShopMapper.class), gateway),
                        gateway,
                        mock(PaymentService.class),
                        inventory,
                        new GroupLifecycleService(db.mapper(GroupMapper.class)),
                        mock(CartService.class),
                        db.transactions);
    }

    @AfterEach
    void stop() throws Exception {
        if (db != null) db.close();
    }

    OrderModels.Quote quote() {
        return orders.quote(
                1,
                new OrderModels.QuoteRequest(
                        "individual", "1", List.of(new OrderModels.ItemInput("1", 1)), null),
                "h5");
    }

    OrderModels.CreateRequest request(OrderModels.Quote quote) {
        return new OrderModels.CreateRequest(
                "individual",
                "1",
                List.of(new OrderModels.ItemInput("1", 1)),
                null,
                "不要辣",
                new OrderModels.Confirmation(
                        null,
                        quote.items().stream()
                                .map(
                                        i ->
                                                new OrderModels.ConfirmationItem(
                                                        i.selectedByCustomerId(),
                                                        i.variantId(),
                                                        i.quantity(),
                                                        i.unitPriceCents(),
                                                        i.payableUnitPriceCents()))
                                .toList(),
                        quote.money()), false);
    }

    @Test
    void placeholderChannelsReturnARealQuoteAndCreateOnlyAnUnpaidOrder() {
        var quote = quote();
        assertEquals(List.of("wechat_h5", "alipay_wap"), quote.paymentScenes());
        assertEquals(600, quote.money().totalCents());
        assertEquals(0, db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class));
        var created = orders.create(1, UUID.randomUUID().toString(), request(quote), "h5");
        assertEquals("pending_payment", created.data().lifecycleStatus());
        assertEquals("customer:1", db.jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE kind='reserve'", String.class));
        assertEquals(0, db.jdbc.queryForObject("SELECT COUNT(*) FROM payments", Integer.class));
        assertEquals(0, db.jdbc.queryForObject("SELECT COUNT(*) FROM deliveries", Integer.class));
        orders.cancel(1, Long.parseLong(created.data().orderId()), null);
        assertEquals("customer:1", db.jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE kind='release'", String.class));
        assertEquals(0, db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class));
    }

    @Test
    void concurrentSameKeyCreatesOneOrderAndOneReservationAndClosedReplayReturnsOriginal()
            throws Exception {
        var body = request(quote());
        String key = UUID.randomUUID().toString();
        var pool = Executors.newFixedThreadPool(2);
        var gate = new CountDownLatch(1);
        Callable<OrderService.Creation> submit =
                () -> {
                    gate.await();
                    return orders.create(1, key, body, "h5");
                };
        var one = pool.submit(submit);
        var two = pool.submit(submit);
        gate.countDown();
        try {
            assertEquals(
                    one.get(20, TimeUnit.SECONDS).data().orderId(),
                    two.get(20, TimeUnit.SECONDS).data().orderId());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, db.jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT COUNT(*) FROM stock_movements WHERE kind='reserve'",
                        Integer.class));
        var original = orders.submission(1, key);
        orders.cancel(1, Long.parseLong(original.orderId()), null);
        var replay =
                orders.create(
                        1,
                        key,
                        new OrderModels.CreateRequest(
                                "individual", "999", List.of(), null, "changed", null, false),
                        "h5");
        assertFalse(replay.created());
        assertEquals("closed", replay.data().lifecycleStatus());
        assertEquals(original.orderId(), replay.data().orderId());
        orders.cancel(1, Long.parseLong(original.orderId()), null);
        assertEquals(
                0,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT COUNT(*) FROM stock_movements WHERE kind='release'",
                        Integer.class));
    }

    @Test
    void lastUnitTwoDifferentSubmissionsCannotOversell() throws Exception {
        var body = request(quote());
        var pool = Executors.newFixedThreadPool(2);
        var gate = new CountDownLatch(1);
        Callable<Boolean> submit =
                () -> {
                    gate.await();
                    try {
                        orders.create(1, UUID.randomUUID().toString(), body, "h5");
                        return true;
                    } catch (BusinessException e) {
                        assertEquals(BusinessFailure.OUT_OF_STOCK, e.reason());
                        return false;
                    }
                };
        var one = pool.submit(submit);
        var two = pool.submit(submit);
        gate.countDown();
        try {
            assertNotEquals(one.get(20, TimeUnit.SECONDS), two.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, db.jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
    }

    @Test
    void changedPricesRollbackAndHistoryUsesSnapshotWithOwnership() {
        var body = request(quote());
        db.jdbc.update("UPDATE product_variants SET price_cents=600 WHERE id=1");
        assertEquals(
                BusinessFailure.PRICE_CHANGED,
                assertThrows(
                                BusinessException.class,
                                () -> orders.create(1, UUID.randomUUID().toString(), body, "h5"))
                        .reason());
        assertEquals(0, db.jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        assertEquals(
                0,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants", Integer.class));
        var result = orders.create(1, UUID.randomUUID().toString(), request(quote()), "h5");
        long id = Long.parseLong(result.data().orderId());
        db.jdbc.update("UPDATE products SET name='修改后' WHERE id=1");
        db.jdbc.update("UPDATE customer_addresses SET room='999' WHERE id=1");
        assertEquals("薯片", orders.detail(1, id).items().getFirst().productName());
        assertEquals("101", orders.detail(1, id).deliveryAddress().room());
        assertEquals(
                BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> orders.detail(2, id)).reason());
        assertEquals(
                "not_found",
                orders.submission(
                                2,
                                db.jdbc.queryForObject(
                                        "SELECT submission_key FROM orders", String.class))
                        .state());
        assertEquals(1, orders.page(1, "all", 1, 20).items().size());
    }

    @Test
    void expiredOrdersKeepCustomerReservationAndSystemReleaseActors() {
        long order = createOrder();
        db.jdbc.update("UPDATE orders SET payment_expires_at=DATE_SUB(UTC_TIMESTAMP(6),INTERVAL 1 MINUTE) WHERE id=?", order);
        orders.expire();
        assertEquals("customer:1", db.jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE kind='reserve'", String.class));
        assertEquals("system:order", db.jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE kind='release'", String.class));
    }

    private long createOrder() {
        return Long.parseLong(
                orders.create(1, UUID.randomUUID().toString(), request(quote()), "h5")
                        .data()
                        .orderId());
    }

    private void receipt(long payment, long order) {
        db.jdbc.update(
                "INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,received_amount_cents,provider_transaction_no,provider,expires_at,succeeded_at,created_at,updated_at) VALUES(?,?,1,?,'alipay_wap','succeeded',600,600,?,'alipay',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 15 MINUTE),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                payment,
                order,
                "merchant" + payment,
                "channel" + payment);
    }

    private void refunded(long payment, long order) {
        db.jdbc.update(
                "INSERT INTO refund_requests(id,order_id,payment_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(?,?,?,'system','异常收款',600,'succeeded',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                payment,
                order,
                payment);
        db.jdbc.update(
                "INSERT INTO refund_transactions(refund_request_id,merchant_refund_no,provider_refund_no,provider,amount_cents,status,succeeded_at,created_at,updated_at) VALUES(?,?,?,'alipay',600,'succeeded',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                payment,
                "refund" + payment,
                "providerRefund" + payment);
    }

    @Test
    void extraReceiptRefundDoesNotHideRefundActionForAcceptedPayment() {
        long order = createOrder();
        receipt(1, order);
        receipt(2, order);
        refunded(2, order);
        db.tx(
                () -> {
                    new InventoryService(db.mapper(InventoryMapper.class)).commit(order);
                    db.jdbc.update(
                            "UPDATE orders SET accepted_payment_id=1,lifecycle_status='processing',paid_at=UTC_TIMESTAMP(6) WHERE id=?",
                            order);
                });
        assertTrue(orders.detail(1, order).allowedActions().contains("request_refund"));
        assertTrue(
                orders.page(1, "all", 1, 20)
                        .items()
                        .getFirst()
                        .allowedActions()
                        .contains("request_refund"));
    }

    @Test
    void abnormalReceiptBlocksCancellationUntilThatReceiptIsFullyRefunded() {
        long order = createOrder();
        receipt(1, order);
        assertEquals(
                BusinessFailure.PAYMENT_UNCONFIRMED,
                assertThrows(BusinessException.class, () -> orders.cancel(1, order, null))
                        .reason());
        assertEquals(
                1,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
        refunded(1, order);
        assertEquals("closed", orders.cancel(1, order, null).lifecycleStatus());
        assertEquals(
                0,
                db.jdbc.queryForObject(
                        "SELECT reserved_quantity FROM product_variants WHERE id=1",
                        Integer.class));
    }

    @Test
    void extraReceiptRefundInProgressDoesNotBlockAcceptedPaymentRefundEntry() {
        long order = createOrder();
        receipt(1, order);
        receipt(2, order);
        db.tx(
                () -> {
                    new InventoryService(db.mapper(InventoryMapper.class)).commit(order);
                    db.jdbc.update(
                            "UPDATE orders SET accepted_payment_id=1,lifecycle_status='processing',paid_at=UTC_TIMESTAMP(6) WHERE id=?",
                            order);
                });
        db.jdbc.update(
                "INSERT INTO refund_requests(order_id,payment_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(?,2,'system','异常收款',600,'approved',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                order);
        assertTrue(orders.detail(1, order).allowedActions().contains("request_refund"));
        assertTrue(
                orders.page(1, "all", 1, 20)
                        .items()
                        .getFirst()
                        .allowedActions()
                        .contains("request_refund"));
    }

    @Test
    void groupOrderUsesGroupPricesPreservesMembersAndHidesPayerPrivateFields() {
        db.jdbc.update("UPDATE product_variants SET on_hand_quantity=2 WHERE id=1");
        db.jdbc.update(
                "INSERT INTO shopping_groups(id,host_customer_id,invitation_code,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(1,1,?,2,6,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 MINUTE),'一号楼','101','张同学','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                UUID.randomUUID().toString().replace("-", ""));
        db.jdbc.update(
                "INSERT INTO shopping_group_members(id,group_id,customer_id,joined_at,created_at,updated_at) VALUES(1,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,1,2,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO shopping_group_items(group_id,member_id,variant_id,quantity,created_at,updated_at) VALUES(1,1,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(1,2,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        var quote = orders.quote(1, new OrderModels.QuoteRequest("group", null, null, "1"), "h5");
        assertEquals(900, quote.money().totalCents());
        var confirmation =
                new OrderModels.Confirmation(
                        quote.groupVersion(),
                        quote.items().stream()
                                .map(
                                        i ->
                                                new OrderModels.ConfirmationItem(
                                                        i.selectedByCustomerId(),
                                                        i.variantId(),
                                                        i.quantity(),
                                                        i.unitPriceCents(),
                                                        i.payableUnitPriceCents()))
                                .toList(),
                        quote.money());
        long order =
                Long.parseLong(
                        orders.create(
                                        1,
                                        UUID.randomUUID().toString(),
                                        new OrderModels.CreateRequest(
                                                "group", null, null, "1", "秘密备注", confirmation, false),
                                        "h5")
                                .data()
                                .orderId());
        var member = orders.detail(2, order);
        assertFalse(member.isPayer());
        assertEquals(2, member.items().size());
        assertNull(member.deliveryAddress().recipientPhone());
        assertNull(member.deliveryAddress().recipientName());
        assertNull(member.deliveryAddress().room());
        assertNull(member.customerNote());
        assertEquals(List.of("contact_support"), member.allowedActions());
        assertEquals(
                BusinessFailure.NOT_FOUND,
                assertThrows(BusinessException.class, () -> orders.cancel(2, order, null))
                        .reason());
        assertEquals(
                "locked",
                db.jdbc.queryForObject(
                        "SELECT status FROM shopping_groups WHERE id=1", String.class));
    }
}
