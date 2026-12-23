package com.dorm.business.cart.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import com.dorm.business.cart.mapper.CartMapper;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.catalog.mapper.CatalogMapper;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.mapper.InventoryMapper;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.model.OrderModels;
import com.dorm.business.order.service.OrderService;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.shop.mapper.ShopMapper;
import com.dorm.business.shop.service.ShopService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.AdditionalAnswers;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class CartMySqlTest {
    MySqlTestSupport db;
    CartService carts;

    @BeforeEach
    void start() throws Exception {
        db = new MySqlTestSupport();
        db.jdbc.update("INSERT INTO customers(id,username,password_hash,nickname,status,created_at,updated_at) VALUES(1,'one','test-hash','一号','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,'two','test-hash','二号','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO categories(id,name,created_at,updated_at) VALUES(1,'零食',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'薯片','/chips.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO product_variants(id,product_id,name,price_cents,group_price_cents,on_hand_quantity,created_at,updated_at) VALUES(1,1,'原味',500,400,200,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,1,'辣味',600,500,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        carts = new CartService(db.mapper(CartMapper.class), new CatalogService(db.mapper(CatalogMapper.class)));
    }

    @AfterEach
    void stop() throws Exception {
        if (db != null) db.close();
    }

    CartModels.Snapshot add(long customer, CartModels.ItemInput... items) {
        return new TransactionTemplate(db.transactions).execute(s -> carts.add(customer, List.of(items)));
    }

    @Test
    void cartIsOwnedPersistsSelectionAndReadsCurrentPublicPrices() {
        add(1, new CartModels.ItemInput("1", 2));
        db.tx(() -> carts.selection(1, List.of("1"), false));
        assertFalse(add(1, new CartModels.ItemInput("1", 1)).items().getFirst().selected());
        assertTrue(carts.list(2).items().isEmpty());
        db.jdbc.update("UPDATE product_variants SET price_cents=700 WHERE id=1");
        var item = carts.list(1).items().getFirst();
        assertEquals(3, item.quantity());
        assertEquals(700, item.priceCents());
        assertEquals(0, db.jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=1", Integer.class));
        assertEquals(BusinessFailure.NOT_FOUND, assertThrows(BusinessException.class,
                () -> db.tx(() -> carts.quantity(2, 1, 4))).reason());
        db.tx(() -> carts.delete(2, List.of("1")));
        assertEquals(3, carts.list(1).items().getFirst().quantity());
        db.jdbc.update("UPDATE products SET status='inactive' WHERE id=1");
        var unavailable = carts.list(1).items().getFirst();
        assertEquals("unavailable", unavailable.availability());
        assertNull(unavailable.productName());
        assertNull(unavailable.priceCents());
        assertEquals(3, unavailable.quantity());
        db.tx(() -> carts.delete(1, List.of("1")));
        assertTrue(carts.list(1).items().isEmpty());
    }

    @Test
    void wholeGroupAddRejectsStockOrLimitsWithoutPartialWrites() {
        assertEquals(BusinessFailure.OUT_OF_STOCK, assertThrows(BusinessException.class,
                () -> add(1, new CartModels.ItemInput("1", 1), new CartModels.ItemInput("2", 2))).reason());
        assertTrue(carts.list(1).items().isEmpty());
        add(1, new CartModels.ItemInput("1", 99));
        assertEquals(BusinessFailure.INVALID_INPUT, assertThrows(BusinessException.class,
                () -> add(1, new CartModels.ItemInput("1", 1), new CartModels.ItemInput("2", 1))).reason());
        assertEquals(1, carts.list(1).items().size());
        assertEquals(99, carts.list(1).items().getFirst().quantity());
        assertEquals(BusinessFailure.INVALID_INPUT, assertThrows(BusinessException.class,
                () -> add(1, new CartModels.ItemInput("1", 1), new CartModels.ItemInput("1", 1))).reason());
    }

    @Test
    void hundredVariantLimitAndSelectedQuantitiesAreEnforced() {
        for (int variant = 3; variant <= 102; variant++)
            db.jdbc.update("INSERT INTO product_variants(id,product_id,name,price_cents,on_hand_quantity,created_at,updated_at) VALUES(?,1,?,100,10,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))", variant, "规格" + variant);
        var input = java.util.stream.IntStream.rangeClosed(1, 100)
                .mapToObj(id -> new CartModels.ItemInput(Integer.toString(id), 1)).toList();
        new TransactionTemplate(db.transactions).executeWithoutResult(s -> carts.add(1, input));
        assertEquals(BusinessFailure.INVALID_INPUT, assertThrows(BusinessException.class,
                () -> add(1, new CartModels.ItemInput("101", 1))).reason());
        db.tx(() -> carts.selection(1, List.of("1", "2"), false));
        db.jdbc.update("UPDATE product_variants SET on_hand_quantity=0 WHERE id=2");
        assertEquals(BusinessFailure.OUT_OF_STOCK, assertThrows(BusinessException.class,
                () -> db.tx(() -> carts.selection(1, List.of("1", "2"), true))).reason());
        assertTrue(carts.list(1).items().stream().filter(i -> List.of("1", "2").contains(i.variantId())).noneMatch(CartModels.Item::selected));
    }

    @Test
    void simultaneousFirstAddsAndQuantityLimitDoNotLoseUpdates() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        try {
            var gate = new CountDownLatch(1);
            Callable<Void> task = () -> { gate.await(); add(1, new CartModels.ItemInput("1", 1)); return null; };
            var one = pool.submit(task);
            var two = pool.submit(task);
            gate.countDown();
            one.get(10, TimeUnit.SECONDS);
            two.get(10, TimeUnit.SECONDS);
            assertEquals(2, carts.list(1).items().getFirst().quantity());
            db.tx(() -> carts.quantity(1, 1, 98));
            var limitGate = new CountDownLatch(1);
            Callable<Boolean> limited = () -> {
                limitGate.await();
                try { add(1, new CartModels.ItemInput("1", 1)); return true; }
                catch (BusinessException e) { assertEquals(BusinessFailure.INVALID_INPUT, e.reason()); return false; }
            };
            var three = pool.submit(limited);
            var four = pool.submit(limited);
            limitGate.countDown();
            assertNotEquals(three.get(10, TimeUnit.SECONDS), four.get(10, TimeUnit.SECONDS));
            assertEquals(99, carts.list(1).items().getFirst().quantity());
        } finally { pool.shutdownNow(); }
    }

    @Test
    void shoppingBagOrderConsumesOnlyPurchasedQuantityOnceAndDirectOrderLeavesCart() {
        var orders = orders(db.mapper(OrderMapper.class));
        add(1, new CartModels.ItemInput("1", 5), new CartModels.ItemInput("2", 1));
        var quoteInput = new OrderModels.QuoteRequest("individual", "1", List.of(new OrderModels.ItemInput("1", 2)), null);
        var quote = orders.quote(1, quoteInput, "h5");
        var confirmation = new OrderModels.Confirmation(null, quote.items().stream().map(i -> new OrderModels.ConfirmationItem(
                i.selectedByCustomerId(), i.variantId(), i.quantity(), i.unitPriceCents(), i.payableUnitPriceCents())).toList(), quote.money());
        String key = UUID.randomUUID().toString();
        var body = new OrderModels.CreateRequest("individual", "1", quoteInput.items(), null, null, confirmation, true);
        assertTrue(orders.create(1, key, body, "h5").created());
        assertEquals(3, carts.list(1).items().getFirst().quantity());
        assertEquals(2, carts.list(1).items().size());
        add(1, new CartModels.ItemInput("1", 1));
        assertFalse(orders.create(1, key, body, "h5").created());
        assertEquals(4, carts.list(1).items().getFirst().quantity());
        orders.create(1, UUID.randomUUID().toString(), new OrderModels.CreateRequest(
                "individual", "1", quoteInput.items(), null, null, confirmation, false), "h5");
        assertEquals(4, carts.list(1).items().getFirst().quantity());
        db.jdbc.update("UPDATE product_variants SET price_cents=800 WHERE id=1");
        assertEquals(BusinessFailure.PRICE_CHANGED, assertThrows(BusinessException.class,
                () -> orders.create(1, UUID.randomUUID().toString(), body, "h5")).reason());
        assertEquals(4, carts.list(1).items().getFirst().quantity());
    }

    @Test
    void cartWritesAndDirectOrdersDoNotInvertCustomerAndVariantLocks() throws Exception {
        var cartLocked = new CountDownLatch(1);
        var variantLocked = new CountDownLatch(1);
        var actualMapper = db.mapper(OrderMapper.class);
        var orderMapper = mock(OrderMapper.class, AdditionalAnswers.delegatesTo(actualMapper));
        doAnswer(call -> {
            var variant = actualMapper.lockVariant(call.getArgument(0));
            variantLocked.countDown();
            return variant;
        }).when(orderMapper).lockVariant(anyLong());
        var orders = orders(orderMapper);
        var items = List.of(new OrderModels.ItemInput("1", 1));
        var quote = orders.quote(1, new OrderModels.QuoteRequest("individual", "1", items, null), "h5");
        var confirmation = new OrderModels.Confirmation(null, quote.items().stream().map(i ->
                new OrderModels.ConfirmationItem(i.selectedByCustomerId(), i.variantId(),
                        i.quantity(), i.unitPriceCents(), i.payableUnitPriceCents())).toList(), quote.money());
        var body = new OrderModels.CreateRequest("individual", "1", items, null, null, confirmation, false);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var cartWrite = pool.submit(() -> db.tx(() -> {
                carts.lock(1);
                cartLocked.countDown();
                try {
                    assertTrue(variantLocked.await(10, TimeUnit.SECONDS));
                } catch (InterruptedException failure) {
                    throw new RuntimeException(failure);
                }
                carts.add(1, List.of(new CartModels.ItemInput("1", 1)));
            }));
            var directOrder = pool.submit(() -> {
                assertTrue(cartLocked.await(10, TimeUnit.SECONDS));
                return orders.create(1, UUID.randomUUID().toString(), body, "h5");
            });
            assertTrue(directOrder.get(10, TimeUnit.SECONDS).created());
            cartWrite.get(10, TimeUnit.SECONDS);
            assertEquals(1, carts.list(1).items().getFirst().quantity());
        } finally {
            pool.shutdownNow();
        }
    }

    private OrderService orders(OrderMapper mapper) {
        db.jdbc.update("INSERT INTO customer_addresses(id,customer_id,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(1,1,'一号楼','101','同学','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO shop_settings(id,name,delivery_fee_cents,eta_min_minutes,eta_max_minutes,payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,created_at,updated_at) VALUES(1,'测试店铺',100,10,20,15,2,6,30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        var gateway = new DisabledPaymentGateway();
        return new OrderService(mapper, new ShopService(db.mapper(ShopMapper.class), gateway),
                gateway, mock(PaymentService.class), new InventoryService(db.mapper(InventoryMapper.class)),
                new GroupLifecycleService(db.mapper(GroupMapper.class)), carts, db.transactions);
    }
}
