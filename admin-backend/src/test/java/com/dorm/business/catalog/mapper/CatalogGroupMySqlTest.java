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
