package com.dorm.business.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.inventory.mapper.InventoryManagementMapper;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.model.InventoryManagementModels.Adjustment;
import com.dorm.business.inventory.model.InventoryManagementModels.Movement;
import com.dorm.business.inventory.model.InventoryManagementModels.MovementFilter;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Uses a disposable localhost MySQL schema; H2 is not evidence for InnoDB locks. */
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class InventoryManagementMySqlTest {
    @Test
    void movementActorNamesAndExactAccountFiltersPreserveStableReferences() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db, 10, 0);
            db.jdbc.update("INSERT INTO users(id,username,status) VALUES(1,'stock-owner',TRUE)");
            order(db, 101);
            var inventory = new InventoryService(db.mapper(InventoryMapper.class));
            db.tx(() -> inventory.reserve(101, "customer:1"));
            db.tx(() -> inventory.commit(101));
            var service = new InventoryManagementService(db.mapper(InventoryManagementMapper.class));
            db.tx(() -> service.adjust(new Adjustment(11, 9, 12, "restock", "补货入库"), "admin:1"));
            var all = new MovementFilter(null, null, null, null, null, null);
            assertThat(service.movements(all, 20, 0)).extracting(Movement::actorRef)
                    .containsExactly("admin:1", "system:order", "customer:1");
            assertThat(service.movements(all, 20, 0)).extracting(Movement::actorName)
                    .containsExactly("stock-owner", "订单自动处理", "测试同学");
            db.jdbc.update("UPDATE customers SET username='student1',password_hash='test-hash' WHERE id=1");
            for (String account : List.of("stock-owner", "student1", "admin:1", "customer:1")) {
                var filter = new MovementFilter(null, null, account, null, null, null);
                assertThat(service.movements(filter, 20, 0)).hasSize(1);
                assertThat(service.countMovements(filter)).isEqualTo(1);
            }
        }
    }

    @Test
    void concurrentAdjustmentsFromTheSameBalanceHaveOneWinnerAndOneLedgerEntry() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db, 10, 4);
            var service = new InventoryManagementService(db.mapper(InventoryManagementMapper.class));
            var results = parallel(() -> adjust(db, service, 12), () -> adjust(db, service, 15));
            assertThat(results).containsExactlyInAnyOrder("applied", "conflict");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isEqualTo(1);
            var balance = db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class);
            assertThat(balance).isIn(12, 15);
            assertThat(db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(4);
            assertThat(db.jdbc.queryForObject("SELECT on_hand_after FROM stock_movements", Integer.class)).isEqualTo(balance);
            assertThat(db.jdbc.queryForObject("SELECT on_hand_delta FROM stock_movements", Integer.class)).isEqualTo(balance - 10);
        }
    }

    @Test
    void adjustmentAndTwoLastItemReservationsNeverCreateNegativeOrOversoldStock() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db, 1, 0);
            order(db, 101);
            order(db, 102);
            var stock = new InventoryManagementService(db.mapper(InventoryManagementMapper.class));
            var orders = new InventoryService(db.mapper(InventoryMapper.class));
            var ready = new CountDownLatch(3);
            var start = new CountDownLatch(1);
            try (var executor = Executors.newFixedThreadPool(3)) {
                var futures = List.of(
                        executor.submit(() -> gated(ready, start, () -> reserve(db, orders, 101))),
                        executor.submit(() -> gated(ready, start, () -> reserve(db, orders, 102))),
                        executor.submit(() -> gated(ready, start, () -> {
                            try {
                                db.tx(() -> stock.adjust(new Adjustment(11, 1, 0, "adjust", "清点减少"), "admin:1"));
                                return "adjusted";
                            } catch (BusinessException failure) {
                                assertThat(failure.reason()).isIn(BusinessFailure.INVALID_INPUT, BusinessFailure.CONFLICT);
                                return "blocked";
                            }
                        })));
                assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
                start.countDown();
                var results = List.of(futures.get(0).get(20, TimeUnit.SECONDS), futures.get(1).get(20, TimeUnit.SECONDS), futures.get(2).get(20, TimeUnit.SECONDS));
                assertThat(results.stream().filter("reserved"::equals).count()).isLessThanOrEqualTo(1);
            }
            int onHand = db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class);
            int reserved = db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=11", Integer.class);
            assertThat(onHand).isBetween(0, 1);
            assertThat(reserved).isBetween(0, onHand);
            assertThat(db.jdbc.queryForObject("SELECT COALESCE(SUM(on_hand_delta),0) FROM stock_movements", Integer.class)).isEqualTo(onHand - 1);
            assertThat(db.jdbc.queryForObject("SELECT COALESCE(SUM(reserved_delta),0) FROM stock_movements", Integer.class)).isEqualTo(reserved);
        }
    }

    @Test
    void transactionFailureRollsBackBothTheBalanceAndLedgerOnMySql() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db, 10, 4);
            var service = new InventoryManagementService(db.mapper(InventoryManagementMapper.class));
            assertThatThrownBy(() -> db.tx(() -> {
                service.adjust(new Adjustment(11, 10, 12, "restock", "验收补货"), "admin:1");
                throw new IllegalStateException("Simulated downstream audit failure");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(db.jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(10);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
        }
    }

    private static String reserve(MySqlTestSupport db, InventoryService service, long order) {
        try {
            db.tx(() -> service.reserve(order, "customer:1"));
            return "reserved";
        } catch (BusinessException failure) {
            assertThat(failure.reason()).isEqualTo(BusinessFailure.OUT_OF_STOCK);
            return "sold_out";
        }
    }

    private static String adjust(MySqlTestSupport db, InventoryManagementService service, int target) {
        try {
            db.tx(() -> service.adjust(new Adjustment(11, 10, target, "restock", "并发补货"), "admin:1"));
            return "applied";
        } catch (BusinessException failure) {
            assertThat(failure.reason()).isEqualTo(BusinessFailure.CONFLICT);
            return "conflict";
        }
    }

    private static <T> T gated(CountDownLatch ready, CountDownLatch start, Callable<T> action) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new AssertionError("No concurrency start signal");
        return action.call();
    }

    private static <T> List<T> parallel(Callable<T> first, Callable<T> second) throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> gated(ready, start, first));
            var b = executor.submit(() -> gated(ready, start, second));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        }
    }

    private static void fixtures(MySqlTestSupport db, int onHand, int reserved) {
        db.jdbc.update("INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800138000','测试同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO categories(id,name,created_at,updated_at) VALUES(1,'零食',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'薯片','https://example.test/chips.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO product_variants(id,product_id,name,price_cents,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(11,1,'海盐味',100,?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))", onHand, reserved);
    }

    private static void order(MySqlTestSupport db, long id) {
        db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(?,?,1,?,100,0,100,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 15 MINUTE),'8栋','测试同学','13800138000',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 20 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))", id, "inventory-test-" + id, java.util.UUID.randomUUID().toString());
        db.jdbc.update("INSERT INTO order_items(order_id,selected_by_customer_id,selected_by_nickname,variant_id,product_name,variant_name,quantity,unit_price_cents,payable_unit_price_cents,created_at) VALUES(?,1,'测试同学',11,'薯片','海盐味',1,100,100,UTC_TIMESTAMP(6))", id);
    }
}
