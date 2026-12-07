package com.dormpocket.modules.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.inventory.dto.InventoryDtos.AdjustmentInput;
import com.dormpocket.modules.inventory.service.InventoryService;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = "test")
@EnabledIfEnvironmentVariable(named = "DORM_DB_URL",
        matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/dorm_pocket(?:\\?.*)?")
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
class InventoryIntegrationTest {
    private static final String KEY = "3B1337AF-EBBE-412E-B05C-771253154A01";
    private static final String SECOND_KEY = "3b1337af-ebbe-412e-b05c-771253154a02";

    @Autowired InventoryService inventory;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        jdbc.update("""
                INSERT INTO users (id, username, nickname, password_hash, password_changed_at, role, status, created_at, updated_at)
                VALUES (93100, 'inventory_operator', '经营者', 'fixture', UTC_TIMESTAMP(6), 'operator', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
                       (93101, 'inventory_student', '学生', 'fixture', UTC_TIMESTAMP(6), 'student', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """);
        jdbc.update("INSERT INTO categories (id, name, sort_order, is_active) VALUES (93102, '库存测试分类', 0, 1)");
        jdbc.update("""
                INSERT INTO products (id, category_id, name, status, sort_order)
                VALUES (93103, 93102, '库存测试商品', 'draft', 0)
                """);
        jdbc.update("""
                INSERT INTO product_skus (id, product_id, sku_code, spec_name, price_cents, stock_on_hand, stock_reserved, status)
                VALUES (93103, 93103, 'inventory-test-sku', '测试规格', 600, 10, 4, 'inactive')
                """);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM inventory_movements WHERE sku_id = 93103");
        jdbc.update("DELETE FROM product_skus WHERE id = 93103");
        jdbc.update("DELETE FROM products WHERE id = 93103");
        jdbc.update("DELETE FROM categories WHERE id = 93102");
        jdbc.update("DELETE FROM user_sessions WHERE user_id IN (93100, 93101)");
        jdbc.update("DELETE FROM users WHERE id IN (93100, 93101)");
    }

    @Test
    void adjustedInventoryReplaysOriginalMovementAndReportsCurrentStock() {
        var first = adjust(KEY, 3, "补货");
        assertEquals(true, first.created());
        assertEquals(13, first.data().stockOnHand());
        assertEquals(4, first.data().stockReserved());
        assertEquals(true, adjust(SECOND_KEY, -2, "盘点").created());
        var replay = adjust(KEY.toLowerCase(java.util.Locale.ROOT), 3, " 补货 ");
        assertEquals(false, replay.created());
        assertEquals(first.data().movementId(), replay.data().movementId());
        assertEquals(11, replay.data().stockOnHand());
        assertEquals(7, inventory.inventory(93103L, 1, 20).items().getFirst().availableStock());
        var movements = inventory.movements(93103L, 2, 1);
        assertEquals(2, movements.total());
        assertEquals(first.data().movementId(), movements.items().getFirst().id());
        assertEquals("93100", movements.items().getFirst().actorUserId());
        assertEquals(0, movements.items().getFirst().reservedDelta());
        assertEquals(2L, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE sku_id = 93103", Long.class));
    }

    @Test
    void retainedServiceProtectsReservedStockAndIdempotency() {
        assertEquals("IDEMPOTENCY_KEY_REQUIRED", assertThrows(ApiException.class,
                () -> adjust(null, 1, "测试")).code());
        assertEquals("VALIDATION_ERROR", assertThrows(ApiException.class,
                () -> adjust(KEY, 0, "测试")).code());
        assertEquals(true, adjust(KEY, 1, "补货").created());
        assertEquals("IDEMPOTENCY_CONFLICT", assertThrows(ApiException.class,
                () -> adjust(KEY, 1, "不同原因")).code());
        assertEquals("INVENTORY_CONFLICT", assertThrows(ApiException.class,
                () -> adjust(SECOND_KEY, -8, "盘亏")).code());
        assertEquals(11, jdbc.queryForObject("SELECT stock_on_hand FROM product_skus WHERE id = 93103", Integer.class));
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE sku_id = 93103", Long.class));
    }

    @Test
    void simultaneousRetriesAdjustStockOnlyOnce() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            java.util.concurrent.Callable<Boolean> submit = () -> {
                start.await();
                return adjust(KEY, 3, "补货").created();
            };
            var first = executor.submit(submit);
            var second = executor.submit(submit);
            start.countDown();
            assertEquals(List.of(false, true), List.of(first.get(10, TimeUnit.SECONDS),
                    second.get(10, TimeUnit.SECONDS)).stream().sorted().toList());
        }
        assertEquals(13, jdbc.queryForObject("SELECT stock_on_hand FROM product_skus WHERE id = 93103", Integer.class));
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE sku_id = 93103", Long.class));
    }

    private InventoryService.AdjustmentResult adjust(String key, int delta, String reason) {
        return inventory.adjust(93103L, 93100L, key, new AdjustmentInput(delta, reason));
    }
}
