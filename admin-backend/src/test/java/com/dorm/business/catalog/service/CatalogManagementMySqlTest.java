package com.dorm.business.catalog.service;

import static org.assertj.core.api.Assertions.*;

import com.dorm.business.catalog.mapper.CatalogManagementMapper;
import com.dorm.business.catalog.model.CatalogManagementModels.CategoryUpdate;
import com.dorm.business.catalog.model.CatalogManagementModels.ProductUpdate;
import com.dorm.business.catalog.model.CatalogManagementModels.VariantUpdate;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.testsupport.MySqlTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Real InnoDB locking tests against a disposable local MySQL 8.4 server. */
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class CatalogManagementMySqlTest {
    @Test
    void disablingCategoryWaitsForTheSameVariantRowLockedByOrderCreation() throws Exception {
        try (var db = new MySqlTestSupport(); var pool = Executors.newFixedThreadPool(2)) {
            fixtures(db);
            var mapper = db.mapper(CatalogManagementMapper.class);
            var catalog = new CatalogManagementService(mapper);
            var category = mapper.category(1);
            var orderLocked = new CountDownLatch(1);
            var finishOrder = new CountDownLatch(1);
            var changeStarted = new CountDownLatch(1);
            var order = pool.submit(() -> db.tx(() -> {
                assertThat(db.mapper(OrderMapper.class).lockVariant(10)).isNotNull();
                orderLocked.countDown();
                await(finishOrder);
            }));
            assertThat(orderLocked.await(10, TimeUnit.SECONDS)).isTrue();
            var disable = pool.submit(() -> {
                changeStarted.countDown();
                db.tx(() -> catalog.updateCategory(1, new CategoryUpdate("零食", null, 0, false, category.updatedAt())));
            });
            try {
                assertThat(changeStarted.await(10, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> disable.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally {
                finishOrder.countDown();
            }
            order.get(10, TimeUnit.SECONDS);
            disable.get(10, TimeUnit.SECONDS);
            assertThat(mapper.category(1).enabled()).isFalse();
            db.tx(() -> assertThat(db.mapper(OrderMapper.class).lockVariant(10).categoryEnabled()).isFalse());
        }
    }

    @Test
    void concurrentProductMetadataWritersCannotSilentlyOverwriteTheSameVersion() throws Exception {
        try (var db = new MySqlTestSupport(); var pool = Executors.newFixedThreadPool(2)) {
            fixtures(db);
            var mapper = db.mapper(CatalogManagementMapper.class);
            var catalog = new CatalogManagementService(mapper);
            var version = mapper.product(1).updatedAt();
            var start = new CountDownLatch(1);
            Callable<Boolean> first = () -> update(db, catalog, start,
                    new ProductUpdate(1, "名称甲", "https://cdn.example.test/chips.png", null, 0, version));
            Callable<Boolean> second = () -> update(db, catalog, start,
                    new ProductUpdate(1, "名称乙", "https://cdn.example.test/chips.png", null, 0, version));
            var a = pool.submit(first);
            var b = pool.submit(second);
            start.countDown();
            assertThat(List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
            assertThat(mapper.product(1).name()).isIn("名称甲", "名称乙");
            assertThat(mapper.variant(10).onHandQuantity()).isEqualTo(10);
        }
    }

    @Test
    void stockWriterWinsBeforeMetadataAndMetadataCannotRestoreTheOldStock() throws Exception {
        try (var db = new MySqlTestSupport(); var pool = Executors.newFixedThreadPool(2)) {
            fixtures(db);
            var mapper = db.mapper(CatalogManagementMapper.class);
            var catalog = new CatalogManagementService(mapper);
            var before = mapper.variant(10);
            var inventoryLocked = new CountDownLatch(1);
            var finishInventory = new CountDownLatch(1);
            var metadataStarted = new CountDownLatch(1);
            var inventory = pool.submit(() -> db.tx(() -> {
                assertThat(db.mapper(InventoryMapper.class).lock(10)).isNotNull();
                db.jdbc.update("UPDATE product_variants SET on_hand_quantity=12,updated_at=DATE_ADD(updated_at,INTERVAL 1 SECOND) WHERE id=10");
                inventoryLocked.countDown();
                await(finishInventory);
            }));
            assertThat(inventoryLocked.await(10, TimeUnit.SECONDS)).isTrue();
            var metadata = pool.submit(() -> {
                metadataStarted.countDown();
                try {
                    db.tx(() -> catalog.updateVariant(10, new VariantUpdate("新口味", 700, 650, before.updatedAt())));
                    return true;
                } catch (BusinessException error) {
                    assertThat(error.reason()).isEqualTo(BusinessFailure.CONFLICT);
                    return false;
                }
            });
            try {
                assertThat(metadataStarted.await(10, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> metadata.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally {
                finishInventory.countDown();
            }
            inventory.get(10, TimeUnit.SECONDS);
            assertThat(metadata.get(10, TimeUnit.SECONDS)).isFalse();
            var latest = mapper.variant(10);
            db.tx(() -> catalog.updateVariant(10, new VariantUpdate("新口味", 700, 650, latest.updatedAt())));
            assertThat(mapper.variant(10).onHandQuantity()).isEqualTo(12);
            assertThat(mapper.variant(10).reservedQuantity()).isEqualTo(4);
            assertThat(mapper.variant(10).priceCents()).isEqualTo(700);
        }
    }

    private static boolean update(MySqlTestSupport db, CatalogManagementService service,
                                  CountDownLatch start, ProductUpdate command) {
        await(start);
        try {
            db.tx(() -> service.updateProduct(1, command));
            return true;
        } catch (BusinessException error) {
            assertThat(error.reason()).isEqualTo(BusinessFailure.CONFLICT);
            return false;
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) throw new AssertionError("Concurrent test did not reach its checkpoint");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        }
    }

    private static void fixtures(MySqlTestSupport db) {
        db.jdbc.update("INSERT INTO categories(id,name,enabled,sort_order,created_at,updated_at) VALUES(1,'零食',1,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO products(id,category_id,name,cover_image_url,status,sort_order,created_at,updated_at) VALUES(1,1,'薯片','https://cdn.example.test/chips.png','active',0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO product_variants(id,product_id,name,price_cents,group_price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(10,1,'原味',500,400,1,10,4,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
    }
}
