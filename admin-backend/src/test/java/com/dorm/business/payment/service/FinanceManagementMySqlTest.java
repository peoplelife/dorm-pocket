package com.dorm.business.payment.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.delivery.mapper.DeliveryMapper;
import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.service.OrderLifecycleService;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.payment.mapper.PaymentManagementMapper;
import com.dorm.business.refund.mapper.RefundManagementMapper;
import com.dorm.business.refund.service.RefundManagementService;
import com.dorm.business.refund.service.SystemRefundService;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.gateway.PlaceholderPaymentGateway;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.refund.mapper.RefundMapper;
import com.dorm.business.refund.service.RefundService;
import com.dorm.testsupport.MySqlTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class FinanceManagementMySqlTest {
    @Test
    void duplicateReviewPreservesOriginalReviewerAndNoteButOppositeReviewIsRejected() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var service = refunds(db, new PlaceholderPaymentGateway());
            service.review(1, true, "admin:7", "首次同意", true);
            assertThatCode(() -> service.review(1, true, "admin:8", "重复点击的新备注", true))
                    .doesNotThrowAnyException();
            assertThat(db.jdbc.queryForObject("SELECT handled_by FROM refund_requests WHERE id=1", String.class)).isEqualTo("admin:7");
            assertThat(db.jdbc.queryForObject("SELECT review_note FROM refund_requests WHERE id=1", String.class)).isEqualTo("首次同意");
            assertThatThrownBy(() -> service.review(1, false, "admin:8", "相反决定", false)).isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void refundPreparationAndUnknownOutcomeEachRollbackWhenTheirAuditFails() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var service = refunds(db, new PlaceholderPaymentGateway());
            service.review(1, true, "admin:7", null, true);
            assertThatThrownBy(() -> service.executeApproved(1, stage -> { throw new IllegalStateException("test audit failed"); }))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM refund_transactions", Integer.class)).isZero();
            assertThat(db.jdbc.queryForObject("SELECT status FROM refund_requests WHERE id=1", String.class)).isEqualTo("approved");
        }
    }

    @Test
    void placeholderDeclaresSimulatedAndOldRowsStayUnverifiedRegardlessOfMerchantPrefix() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            assertThat(new PlaceholderPaymentGateway().fundingSource()).isEqualTo("simulated");
            assertThat(db.jdbc.queryForObject("SELECT funding_source FROM payments WHERE id=1", String.class)).isEqualTo("unverified");
            pendingOrder(db);
            var created = paymentService(db, new PlaceholderPaymentGateway()).create(1, 2, "h5", "wechat_h5");
            assertThat(db.jdbc.queryForObject("SELECT funding_source FROM payments WHERE id=?", String.class, Long.parseLong(created.response().paymentId()))).isEqualTo("simulated");
            var read = new PaymentManagementService(db.mapper(PaymentManagementMapper.class));
            assertThat(read.payment(1).fundingSource()).isEqualTo("unverified");
            assertThat(read.payment(Long.parseLong(created.response().paymentId())).fundingSource()).isEqualTo("simulated");
            var request = new RefundManagementService(db.mapper(RefundManagementMapper.class)).detail(1);
            assertThat(request.request().customerId()).isEqualTo(1);
            assertThat(request.request().amountCents()).isEqualTo(500);
            assertThat(request.order().deliveryStatus()).isEqualTo("preparing");
        }
    }

    @Test
    void unknownAndVerifiedRefundStagesRollbackOnAuditFailureAndReplayTheOriginalNumber() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var gateway = mock(PaymentGateway.class);
            when(gateway.refund(any())).thenAnswer(call -> {
                assertThat(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                throw new IllegalStateException("test channel timeout");
            });
            when(gateway.queryRefund(any())).thenAnswer(call -> {
                assertThat(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                PaymentGateway.RefundCommand command = call.getArgument(0);
                return new PaymentGateway.RefundResult(command.merchantRefundNo(), command.provider(), "succeeded", command.amountCents(), "PROVIDER_REFUND_1", Instant.now(), null);
            });
            var service = refunds(db, gateway);
            service.review(1, true, "admin:7", null, true);
            AtomicInteger calls = new AtomicInteger();
            assertThatThrownBy(() -> service.executeApproved(1, "admin:7", stage -> {
                if (calls.incrementAndGet() == 2) throw new IllegalStateException("test unknown audit failed");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(db.jdbc.queryForObject("SELECT status FROM refund_transactions", String.class)).isEqualTo("created");
            String merchant = db.jdbc.queryForObject("SELECT merchant_refund_no FROM refund_transactions", String.class);
            assertThat(db.jdbc.queryForObject("SELECT initiated_by FROM refund_transactions", String.class)).isEqualTo("admin:7");
            assertThatThrownBy(() -> service.executeApproved(1, "admin:8", stage -> {
                if (stage.startsWith("stage=verified;")) throw new IllegalStateException("test result audit failed");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(db.jdbc.queryForObject("SELECT status FROM refund_transactions", String.class)).isEqualTo("created");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM refund_transactions WHERE status='succeeded'", Integer.class)).isZero();
            service.executeApproved(1, "admin:8", stage -> {});
            service.executeApproved(1, "admin:8", stage -> {});
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM refund_transactions", Integer.class)).isEqualTo(1);
            assertThat(db.jdbc.queryForObject("SELECT merchant_refund_no FROM refund_transactions", String.class)).isEqualTo(merchant);
            assertThat(db.jdbc.queryForObject("SELECT initiated_by FROM refund_transactions", String.class)).isEqualTo("admin:7");
            assertThat(db.jdbc.queryForObject("SELECT SUM(amount_cents) FROM refund_transactions WHERE status='succeeded'", Integer.class)).isEqualTo(500);
            assertThat(db.jdbc.queryForObject("SELECT status FROM refund_requests WHERE id=1", String.class)).isEqualTo("succeeded");
        }
    }

    @Test
    void paymentReconcileAuditFailureRollsBackReceiptClaimAndDeliveryWhileQueryRunsOutsideTransaction() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db); pendingOrder(db);
            var created = paymentService(db, new PlaceholderPaymentGateway()).create(1, 2, "h5", "wechat_h5");
            long id = Long.parseLong(created.response().paymentId());
            var gateway = mock(PaymentGateway.class);
            when(gateway.query(any())).thenAnswer(call -> {
                assertThat(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                PaymentGateway.PaymentCommand command = call.getArgument(0);
                return new PaymentGateway.PaymentResult(command.merchantPaymentNo(), command.provider(), "succeeded", command.amountCents(), "PROVIDER_PAY_2", Instant.now(), null);
            });
            var service = paymentService(db, gateway);
            assertThatThrownBy(() -> service.reconcile(id, stage -> { throw new IllegalStateException("test payment audit failed"); }))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(db.jdbc.queryForObject("SELECT status FROM payments WHERE id=?", String.class, id)).isEqualTo("created");
            assertThat(db.jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=2", String.class)).isEqualTo("pending_payment");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM deliveries WHERE order_id=2", Integer.class)).isZero();
            service.reconcile(id, stage -> {});
            service.reconcile(id, stage -> {});
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM deliveries WHERE order_id=2", Integer.class)).isEqualTo(1);
        }
    }

    private static PaymentService paymentService(MySqlTestSupport db, PaymentGateway gateway) {
        var lifecycle = new OrderLifecycleService(db.mapper(OrderMapper.class));
        return new PaymentService(db.mapper(PaymentMapper.class), gateway, new InventoryService(db.mapper(InventoryMapper.class)),
                new GroupLifecycleService(db.mapper(GroupMapper.class)), lifecycle, new DeliveryService(db.mapper(DeliveryMapper.class), lifecycle),
                new SystemRefundService(db.mapper(RefundMapper.class)), db.transactions);
    }

    private static void pendingOrder(MySqlTestSupport db) {
        db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,lifecycle_status,inventory_status,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(2,'B3_PENDING_ORDER',1,'00000000-0000-0000-0000-000000000002','pending_payment','reserved',500,0,500,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 10 MINUTE),'8栋','同学','13800138000',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 20 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
    }

    private static RefundService refunds(MySqlTestSupport db, PaymentGateway gateway) {
        var lifecycle = new OrderLifecycleService(db.mapper(OrderMapper.class));
        return new RefundService(db.mapper(RefundMapper.class), new PaymentAccountingService(db.mapper(PaymentMapper.class)), gateway,
                new DeliveryService(db.mapper(DeliveryMapper.class), lifecycle), lifecycle, db.transactions);
    }

    static void fixtures(MySqlTestSupport db) {
        db.jdbc.update("INSERT INTO customers(id,username,password_hash,nickname,status,created_at,updated_at) VALUES(1,'test_user','test_hash','同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,lifecycle_status,inventory_status,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(1,'B3_TEST_ORDER',1,'00000000-0000-0000-0000-000000000001','processing','committed',500,0,500,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 10 MINUTE),'8栋','同学','13800138000',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 20 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,received_amount_cents,provider_transaction_no,provider,expires_at,succeeded_at,created_at,updated_at) VALUES(1,1,1,'LOCAL_P_OLD_RECORD','wechat_h5','succeeded',500,500,'LOCAL_OLD_PROVIDER','wechat',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 10 MINUTE),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("UPDATE orders SET accepted_payment_id=1 WHERE id=1");
        db.jdbc.update("INSERT INTO deliveries(order_id,status,created_at,updated_at) VALUES(1,'preparing',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO refund_requests(id,order_id,payment_id,requested_by_customer_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(1,1,1,1,'customer','商品异常',500,'pending_review',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
    }
}
