package com.dorm.business.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.dorm.business.delivery.mapper.DeliveryMapper;
import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.payment.gateway.PlaceholderPaymentGateway;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.service.PaymentAccountingService;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.refund.mapper.RefundMapper;
import com.dorm.business.refund.service.RefundService;
import com.dorm.business.refund.service.SystemRefundService;
import com.dorm.business.shop.service.ShopService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Disposable InnoDB execution for the new management entry into existing transaction rules. */
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class FulfilmentManagementMySqlTest {
    private MySqlTestSupport db;
    private OrderService orders;
    private PaymentService payments;
    private DeliveryService delivery;
    private RefundService refunds;

    @BeforeEach
    void setup() throws Exception {
        db = new MySqlTestSupport();
        var gateway = new PlaceholderPaymentGateway();
        var inventory = new InventoryService(db.mapper(InventoryMapper.class));
        var lifecycle = new OrderLifecycleService(db.mapper(OrderMapper.class));
        var groups = new GroupLifecycleService(db.mapper(GroupMapper.class));
        delivery = new DeliveryService(db.mapper(DeliveryMapper.class), lifecycle);
        payments = new PaymentService(db.mapper(PaymentMapper.class), gateway, inventory, groups, lifecycle,
                delivery, new SystemRefundService(db.mapper(RefundMapper.class)), db.transactions);
        refunds = new RefundService(db.mapper(RefundMapper.class), new PaymentAccountingService(db.mapper(PaymentMapper.class)),
                gateway, delivery, lifecycle, db.transactions);
        orders = new OrderService(db.mapper(OrderMapper.class), mock(ShopService.class), gateway, payments, inventory, groups, mock(com.dorm.business.cart.service.CartService.class), db.transactions);
        db.jdbc.update("INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800000001','测试客户','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO categories(id,name,created_at,updated_at) VALUES(1,'零食',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'当前商品','https://example.test/current.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO product_variants(id,product_id,name,price_cents,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(1,1,'当前规格',1000,10,2,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,room,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(1,'B2-ORDER-1',1,?,2000,0,2000,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 MINUTE),'成交楼栋','301','测试客户','13800000001',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 30 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))", UUID.randomUUID().toString());
        db.jdbc.update("INSERT INTO order_items(order_id,selected_by_customer_id,selected_by_nickname,variant_id,product_name,variant_name,quantity,unit_price_cents,payable_unit_price_cents,created_at) VALUES(1,1,'成交昵称',1,'成交商品','成交规格',2,1000,1000,UTC_TIMESTAMP(6))");
    }

    @AfterEach
    void close() throws Exception { if (db != null) db.close(); }

    @Test
    void repeatedAdministrativeClosePreservesOriginalFactAndInvokesAuditOnlyOnce() {
        var audit = new AtomicInteger();
        var first = orders.managementClose(1, "人工核对关闭", "admin:1", audit::incrementAndGet);
        var second = orders.managementClose(1, "不得覆盖原原因", "admin:2", audit::incrementAndGet);
        assertThat(second).isEqualTo(first);
        assertThat(audit.get()).isEqualTo(1);
        assertThat(db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class)).isZero();
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE kind='release'", Integer.class)).isEqualTo(1);
        assertThat(db.jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE kind='release'", String.class)).isEqualTo("admin:1");
    }

    @Test
    void failingTransactionParticipantRollsBackOrderInventoryAndReleaseLedger() {
        assertThatThrownBy(() -> orders.managementClose(1, "审计不可用", "admin:1", () -> { throw new IllegalStateException("Audit storage rejected"); }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(db.jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=1", String.class)).isEqualTo("pending_payment");
        assertThat(db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class)).isEqualTo(2);
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
    }

    @Test
    void administrativeCloseAndPaymentRecognitionChooseOneInventoryOutcome() throws Exception {
        long payment = Long.parseLong(payments.create(1, 1, "h5", "wechat_h5").response().paymentId());
        parallel(() -> {
            try { orders.managementClose(1, "并发关单", "admin:1", () -> {}); return "closed"; }
            catch (BusinessException failure) {
                assertThat(failure.reason()).isIn(BusinessFailure.PAYMENT_UNCONFIRMED, BusinessFailure.INVALID_ORDER_STATE);
                return "close_blocked";
            }
        }, () -> {
            try { payments.confirm(1, payment, "123456"); return "paid"; }
            catch (BusinessException failure) {
                assertThat(failure.reason()).isEqualTo(BusinessFailure.INVALID_ORDER_STATE);
                return "payment_blocked";
            }
        });
        String lifecycle = db.jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=1", String.class);
        assertThat(lifecycle).isIn("closed", "processing");
        assertThat(db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class)).isZero();
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE kind IN ('sale','release')", Integer.class)).isEqualTo(1);
        if ("closed".equals(lifecycle)) {
            assertThat(db.jdbc.queryForObject("SELECT inventory_status FROM orders WHERE id=1", String.class)).isEqualTo("released");
            assertThat(db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class)).isEqualTo(10);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM deliveries", Integer.class)).isZero();
        } else {
            assertThat(db.jdbc.queryForObject("SELECT inventory_status FROM orders WHERE id=1", String.class)).isEqualTo("committed");
            assertThat(db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=1", Integer.class)).isEqualTo(8);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM deliveries", Integer.class)).isEqualTo(1);
        }
    }

    @Test
    void refundStopAndDeliveryCompletionPreserveOneLegalFulfilmentHistory() throws Exception {
        long payment = Long.parseLong(payments.create(1, 1, "h5", "wechat_h5").response().paymentId());
        payments.confirm(1, payment, "123456");
        db.tx(() -> delivery.startManaged(1, "配送同学", "13800000002"));
        long request = Long.parseLong(refunds.create(1, 1, "申请售后").refundRequestId());
        parallel(() -> {
            try { db.tx(() -> delivery.deliveredManaged(1)); return "delivered"; }
            catch (BusinessException failure) {
                assertThat(failure.reason()).isEqualTo(BusinessFailure.INVALID_ORDER_STATE);
                return "delivery_blocked";
            }
        }, () -> { refunds.review(request, true, "admin:1", "同意并确认停配", true); return "reviewed"; });
        String status = db.jdbc.queryForObject("SELECT status FROM deliveries WHERE order_id=1", String.class);
        String lifecycle = db.jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=1", String.class);
        if ("delivered".equals(status)) {
            assertThat(lifecycle).isEqualTo("completed");
            assertThat(db.jdbc.queryForObject("SELECT stopped_at FROM deliveries WHERE order_id=1", java.sql.Timestamp.class)).isNull();
        } else {
            assertThat(status).isEqualTo("stopped");
            assertThat(lifecycle).isEqualTo("processing");
            assertThat(db.jdbc.queryForObject("SELECT delivered_at FROM deliveries WHERE order_id=1", java.sql.Timestamp.class)).isNull();
        }
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE kind='sale'", Integer.class)).isEqualTo(1);
    }

    private static <T> List<T> parallel(Callable<T> first, Callable<T> second) throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("No start"); return first.call(); });
            var b = executor.submit(() -> { ready.countDown(); if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("No start"); return second.call(); });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(a.get(25, TimeUnit.SECONDS), b.get(25, TimeUnit.SECONDS));
        }
    }
}
