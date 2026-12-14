package com.dorm.business.catalog.mapper;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.address.mapper.AddressMapper;
import com.dorm.business.address.model.AddressModels;
import com.dorm.business.address.service.AddressService;
import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.model.CatalogModels.*;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.service.GroupInvitationRateLimiter;
import com.dorm.business.group.service.GroupService;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.shop.mapper.ShopMapper;
import com.dorm.business.shop.service.ShopService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Executes actual MyBatis SQL, migrations and InnoDB row locking on an isolated schema. */
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class CatalogGroupMySqlTest {

    @Test
    void catalogQueriesMapRecordsAndKeepSoldOutFirstEnabledVariant() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var service = new CatalogService(db.mapper(CatalogMapper.class));
            db.tx(
                    () -> {
                        assertThat(service.categories())
                                .extracting(CatalogModels.Category::id)
                                .containsExactly("1");
                        var page = service.products(null, "饼", 1, 20);
                        assertThat(page.total()).isEqualTo(1);
                        assertThat(page.items()).hasSize(1);
                        assertThat(page.items().getFirst().defaultVariant().id()).isEqualTo("10");
                        assertThat(page.items().getFirst().defaultVariant().availability())
                                .isEqualTo("sold_out");
                        assertThat(service.detail(1).variants())
                                .extracting(CatalogModels.Variant::id)
                                .containsExactly("10", "11");
                        var batch =
                                service.batch(
                                        new CatalogModels.BatchRequest(
                                                List.of("11", "999", "12", "13")));
                        assertThat(batch)
                                .extracting(CatalogModels.VariantStatus::variantId)
                                .containsExactly("11", "999", "12", "13");
                        assertThat(batch.getFirst().availableQuantity()).isEqualTo(8);
                        assertThat(batch.get(1).availability()).isEqualTo("not_found");
                        assertThat(batch.get(2).availability()).isEqualTo("unavailable");
                        assertThat(batch.get(2).productName()).isNull();
                        assertThat(batch.get(3).availability()).isEqualTo("unavailable");
                        assertThat(service.products("2", null, 1, 20).items()).isEmpty();
                        assertThat(service.products(null, "%' OR 1=1 --", 1, 20).items()).isEmpty();
                    });
        }
    }

    @Test
    void catalogSortingCountsOnlyEligiblePaidQuantitiesAndUsesDefaultVariantGroupPrice()
            throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            db.jdbc.update(
                    "INSERT INTO products(id,category_id,name,cover_image_url,status,sort_order,created_at,updated_at) VALUES(3,1,'无销量','https://example.invalid/3.png','active',10,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(4,1,'未付款','https://example.invalid/4.png','active',20,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(5,1,'已关闭','https://example.invalid/5.png','active',30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(6,1,'全额退款','https://example.invalid/6.png','active',40,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(7,1,'部分退款','https://example.invalid/7.png','active',50,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(8,1,'已付款','https://example.invalid/8.png','active',60,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update(
                    "INSERT INTO product_variants(id,product_id,name,price_cents,group_price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(30,3,'默认',200,NULL,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(40,4,'默认',600,500,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(50,5,'默认',200,150,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(60,6,'默认',100,NULL,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(70,7,'默认',400,250,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(71,7,'非默认低价',100,50,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(80,8,'默认',700,500,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            paidOrder(db, 101, 80, 3, "processing", 1000, 0);
            paidOrder(db, 102, 70, 2, "completed", 1000, 200);
            paidOrder(db, 103, 40, 99, "processing", 1000, 0, false);
            paidOrder(db, 104, 50, 99, "closed", 1000, 0);
            paidOrder(db, 105, 60, 99, "completed", 1000, 1000);
            paidOrder(db, 106, 70, 2, "processing", 1000, 0);

            var service = new CatalogService(db.mapper(CatalogMapper.class));
            db.tx(
                    () -> {
                        assertThat(service.products(null, null, ProductSort.SALES, 1, 20).items())
                                .extracting(CatalogModels.ProductSummary::id)
                                .containsExactly("7", "8", "1", "3", "4", "5", "6");
                        assertThat(
                                        service.products(
                                                        null,
                                                        null,
                                                        ProductSort.GROUP_PRICE,
                                                        1,
                                                        20)
                                                .items())
                                .extracting(CatalogModels.ProductSummary::id)
                                .containsSubsequence("6", "5", "3", "7", "1", "4", "8");
                        assertThat(service.products(null, null, 1, 20).items())
                                .extracting(CatalogModels.ProductSummary::id)
                                .containsExactly("1", "3", "4", "5", "6", "7", "8");
                        var filtered =
                                service.products("1", "已付款", ProductSort.SALES, 1, 20);
                        assertThat(filtered.total()).isEqualTo(1);
                        assertThat(filtered.items())
                                .extracting(CatalogModels.ProductSummary::id)
                                .containsExactly("8");
                    });
        }
    }

    private static void paidOrder(
            MySqlTestSupport db,
            long orderId,
            long variantId,
            int quantity,
            String lifecycleStatus,
            int paymentAmount,
            int refundAmount) {
        paidOrder(db, orderId, variantId, quantity, lifecycleStatus, paymentAmount, refundAmount, true);
    }

    private static void paidOrder(
            MySqlTestSupport db,
            long orderId,
            long variantId,
            int quantity,
            String lifecycleStatus,
            int paymentAmount,
            int refundAmount,
            boolean succeeded) {
        db.jdbc.update(
                "INSERT INTO orders(id,order_no,payer_customer_id,submission_key,lifecycle_status,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(?,?,1,?, ?,1000,0,1000,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 15 MINUTE),'8栋','测试同学','13800138000',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 20 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                orderId,
                "order" + orderId,
                java.util.UUID.randomUUID().toString(),
                lifecycleStatus);
        db.jdbc.update(
                "INSERT INTO order_items(order_id,selected_by_customer_id,selected_by_nickname,variant_id,product_name,variant_name,quantity,unit_price_cents,payable_unit_price_cents,created_at) VALUES(?,1,'测试同学',?,'测试商品','默认',?,100,100,UTC_TIMESTAMP(6))",
                orderId,
                variantId,
                quantity);
        db.jdbc.update(
                "INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,received_amount_cents,provider_transaction_no,provider,expires_at,succeeded_at,created_at,updated_at) VALUES(?,?,1,?,'alipay_wap',?,1000,?,?, 'alipay',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 15 MINUTE),IF(?='succeeded',UTC_TIMESTAMP(6),NULL),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                orderId,
                orderId,
                "merchant" + orderId,
                succeeded ? "succeeded" : "created",
                succeeded ? paymentAmount : null,
                succeeded ? "channel" + orderId : null,
                succeeded ? "succeeded" : "created");
        db.jdbc.update(
                "UPDATE orders SET accepted_payment_id=? WHERE id=?",
                orderId,
                orderId);
        if (refundAmount > 0) {
            db.jdbc.update(
                    "INSERT INTO refund_requests(id,order_id,payment_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(?,?,?,'system','测试退款',?,'succeeded',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                    orderId,
                    orderId,
                    orderId,
                    refundAmount);
            db.jdbc.update(
                    "INSERT INTO refund_transactions(refund_request_id,merchant_refund_no,provider_refund_no,provider,amount_cents,status,succeeded_at,created_at,updated_at) VALUES(?,?,?,'alipay',?,'succeeded',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                    orderId,
                    "refund" + orderId,
                    "providerRefund" + orderId,
                    refundAmount);
        }
    }

    @Test
    void concurrentDefaultAddressCreationLeavesOneDefaultAndPatchPreservesOmittedRoom()
            throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var service = new AddressService(db.mapper(AddressMapper.class));
            var input = new AddressModels.CreateRequest("8栋", "301", "小王", "13800138000", true);
            parallel(
                    () -> {
                        db.tx(() -> service.create(1, input));
                        return true;
                    },
                    () -> {
                        db.tx(() -> service.create(1, input));
                        return true;
                    });
            assertThat(
                            db.jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM customer_addresses WHERE customer_id=1",
                                    Integer.class))
                    .isEqualTo(2);
            assertThat(
                            db.jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM customer_addresses WHERE customer_id=1 AND is_default=1",
                                    Integer.class))
                    .isEqualTo(1);
            var address = service.list(1).getFirst();
            long id = Long.parseLong(address.id());
            var nameOnly =
                    new AddressModels.PatchRequest(
                            null, null, "小李", null, null, java.util.Set.of("recipientName"));
            db.tx(() -> service.patch(1, id, nameOnly));
            assertThat(service.owned(1, id).room()).isEqualTo("301");
            var clearRoom =
                    new AddressModels.PatchRequest(
                            null, null, null, null, null, java.util.Set.of("room"));
            db.tx(() -> service.patch(1, id, clearRoom));
            assertThat(service.owned(1, id).room()).isNull();
            assertThatThrownBy(() -> db.tx(() -> service.delete(2, id)))
                    .isInstanceOf(BusinessException.class);
            assertThat(service.owned(1, id).recipientName()).isEqualTo("小李");
        }
    }

    @Test
    void concurrentJoinsRespectCapacityAndRejoinCannotRestoreRemovedSelections() throws Exception {
        try (var db = new MySqlTestSupport()) {
            fixtures(db);
            var addresses = new AddressService(db.mapper(AddressMapper.class));
            var gateway = mock(PaymentGateway.class);
            when(gateway.scenes("h5")).thenReturn(List.of("wechat_h5"));
            var shop = new ShopService(db.mapper(ShopMapper.class), gateway);
            var mapper = db.mapper(GroupMapper.class);
            var groups =
                    new GroupService(
                            mapper,
                            addresses,
                            shop,
                            new CatalogService(db.mapper(CatalogMapper.class)),
                            new GroupInvitationRateLimiter(),
                            "");
            var address = new AtomicReference<AddressModels.AddressResponse>();
            db.tx(
                    () ->
                            address.set(
                                    addresses.create(
                                            1,
                                            new AddressModels.CreateRequest(
                                                    "8栋", "301", "小王", "13800138000", true))));
            var groupId = new AtomicReference<Long>();
            db.tx(
                    () ->
                            groupId.set(
                                    Long.parseLong(
                                            groups.create(1, Long.parseLong(address.get().id()))
                                                    .groupId())));
            long id = groupId.get();
            String code = mapper.get(id).invitationCode();
            var result = parallel(() -> join(db, groups, 2, code), () -> join(db, groups, 3, code));
            assertThat(result).containsExactlyInAnyOrder(true, false);
            assertThat(mapper.memberCount(id)).isEqualTo(2);
            assertThat(mapper.get(id).version()).isEqualTo(2);
            long member = Boolean.TRUE.equals(result.getFirst()) ? 2 : 3;
            db.tx(() -> groups.join(member, code));
            assertThat(mapper.get(id).version()).isEqualTo(2);
            db.tx(() -> groups.quantity(member, id, 11, 2));
            long changed = mapper.get(id).version();
            db.tx(() -> groups.quantity(member, id, 11, 2));
            assertThat(mapper.get(id).version()).isEqualTo(changed);
            db.tx(
                    () -> {
                        var detail = groups.detail(member, id, "h5");
                        assertThat(detail.deliveryAddress().buildingName()).isEqualTo("8栋");
                        assertThat(detail.deliveryAddress().room()).isNull();
                        assertThat(detail.deliveryAddress().recipientPhone()).isNull();
                        assertThat(detail.money().itemsAmountCents()).isEqualTo(1000);
                        assertThat(detail.money().discountCents()).isEqualTo(200);
                        assertThat(detail.money().totalCents()).isEqualTo(900);
                    });
            db.tx(() -> groups.leave(member, id));
            assertThatThrownBy(() -> db.tx(() -> groups.detail(member, id, "h5")))
                    .isInstanceOf(BusinessException.class);
            db.tx(() -> groups.join(member, code));
            db.tx(() -> assertThat(groups.detail(member, id, "h5").items()).isEmpty());
            assertThat(mapper.memberCount(id)).isEqualTo(2);
            assertThat(
                            db.jdbc.queryForObject(
                                    "SELECT COUNT(*) FROM shopping_group_members WHERE group_id=?",
                                    Integer.class,
                                    id))
                    .isEqualTo(2);
        }
    }

    private static boolean join(
            MySqlTestSupport db, GroupService groups, long customer, String code) {
        try {
            db.tx(() -> groups.join(customer, code));
            return true;
        } catch (BusinessException e) {
            if (e.reason() != BusinessFailure.GROUP_CHANGED) throw e;
            return false;
        }
    }

    private static <T> List<T> parallel(Callable<T> first, Callable<T> second) throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a =
                    executor.submit(
                            () -> {
                                ready.countDown();
                                if (!start.await(10, TimeUnit.SECONDS))
                                    throw new AssertionError("No start signal");
                                return first.call();
                            });
            var b =
                    executor.submit(
                            () -> {
                                ready.countDown();
                                if (!start.await(10, TimeUnit.SECONDS))
                                    throw new AssertionError("No start signal");
                                return second.call();
                            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        }
    }

    private static void fixtures(MySqlTestSupport db) {
        for (long id = 1; id <= 3; id++)
            db.jdbc.update(
                    "INSERT INTO customers(id,username,password_hash,nickname,status,created_at,updated_at) VALUES(?,?,? ,?,'active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))",
                    id,
                    "test" + id,
                    "test-only-unused",
                    "同学" + id);
        db.jdbc.update(
                "INSERT INTO shop_settings(id,name,delivery_fee_cents,free_delivery_threshold_cents,eta_min_minutes,eta_max_minutes,payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,created_at,updated_at) VALUES(1,'测试店铺',100,1000,10,20,15,2,2,30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO categories(id,name,enabled,sort_order,created_at,updated_at) VALUES(1,'零食',1,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,'隐藏',0,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'苏打饼干','https://example.invalid/biscuit.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(2,2,'隐藏商品','https://example.invalid/hidden.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update(
                "INSERT INTO product_variants(id,product_id,name,price_cents,group_price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(10,1,'小包',300,NULL,1,0,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(11,1,'大包',500,400,1,10,2,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(12,1,'停用',600,NULL,0,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),(13,2,'隐藏',100,NULL,1,10,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
    }
}
