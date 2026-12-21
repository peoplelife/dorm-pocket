package com.dorm.modules.admin.service.auth;

import static org.assertj.core.api.Assertions.*;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.business.catalog.mapper.CatalogMapper;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.payment.gateway.DisabledPaymentGateway;
import com.dorm.business.shop.mapper.ShopMapper;
import com.dorm.business.shop.service.ShopService;
import com.dorm.modules.admin.dto.user.UserCreateRequest;
import com.dorm.modules.admin.dto.auth.LoginRequest;
import com.dorm.modules.admin.mapper.*;
import com.dorm.modules.admin.security.AdminPermissionService;
import com.dorm.modules.admin.security.JwtService;
import com.dorm.modules.admin.service.menu.AdminMenuService;
import com.dorm.modules.admin.service.user.AdminUserService;
import com.dorm.testsupport.MySqlTestSupport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class DatabaseInitializationMySqlTest {
    private final Argon2PasswordEncoder encoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private static final List<String> TABLES = List.of(
            "users", "user_oauth_accounts", "roles", "menus", "user_roles", "role_menus",
            "customers", "customer_sessions", "customer_addresses", "shop_settings", "categories",
            "products", "product_variants", "stock_movements", "shopping_groups", "shopping_group_members",
            "shopping_group_items", "orders", "order_items", "payments", "refund_requests",
            "refund_transactions", "deliveries", "operation_logs");

    @Test
    void schemaOnlyCreatesAll24TablesWithoutInsertingAnyData() throws Exception {
        try (var db = new MySqlTestSupport(false)) {
            db.executeSqlScript("schema.sql");
            assertThat(db.jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE()", String.class))
                    .containsExactlyInAnyOrderElementsOf(TABLES);
            assertTablesEmpty(db);
        }
    }

    @Test
    void schemaIncludesTrustedPaymentSourceAndOriginalRefundInitiatorConstraints() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.jdbc.update("INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800138000','来源测试','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(1,'SOURCE-TEST',1,'00000000-0000-4000-8000-000000000001',500,0,500,UTC_TIMESTAMP(6)+INTERVAL 15 MINUTE,'自由楼栋','测试','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)+INTERVAL 30 MINUTE,JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,requested_amount_cents,provider,expires_at,created_at,updated_at) VALUES(1,1,1,'SOURCE-PAYMENT','wechat_h5',500,'wechat',UTC_TIMESTAMP(6)+INTERVAL 15 MINUTE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            assertThat(db.jdbc.queryForObject("SELECT funding_source FROM payments WHERE id=1", String.class)).isEqualTo("unverified");
            for (String source : List.of("simulated", "real", "unverified")) {
                assertThat(db.jdbc.update("UPDATE payments SET funding_source=? WHERE id=1", source)).isEqualTo(1);
                assertThat(db.jdbc.queryForObject("SELECT funding_source FROM payments WHERE id=1", String.class)).isEqualTo(source);
            }
            assertThatThrownBy(() -> db.jdbc.update("UPDATE payments SET funding_source='unknown' WHERE id=1"))
                    .hasRootCauseInstanceOf(java.sql.SQLException.class)
                    .rootCause().extracting("errorCode").isEqualTo(3819);
            assertThatThrownBy(() -> db.jdbc.update("UPDATE payments SET funding_source=NULL WHERE id=1"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            db.jdbc.update("INSERT INTO refund_requests(id,order_id,payment_id,requested_by_customer_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(1,1,1,1,'customer','测试',500,'pending_review',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO refund_transactions(id,refund_request_id,merchant_refund_no,provider,amount_cents,created_at,updated_at) VALUES(1,1,'SOURCE-REFUND','wechat',500,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            assertThat(db.jdbc.queryForObject("SELECT initiated_by FROM refund_transactions WHERE id=1", String.class)).isEqualTo("system:legacy");
            db.jdbc.update("UPDATE refund_transactions SET initiated_by='admin:7' WHERE id=1");
            assertThat(db.jdbc.queryForObject("SELECT initiated_by FROM refund_transactions WHERE id=1", String.class)).isEqualTo("admin:7");
            assertThatThrownBy(() -> db.jdbc.update("UPDATE refund_transactions SET initiated_by=NULL WHERE id=1"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void fullImportSupportsAdminLoginPermissionsMenusAndNewHashedUsers() throws Exception {
        try (var db = new MySqlTestSupport(false)) {
            db.executeSqlScript("schema.sql");
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()", Integer.class)).isEqualTo(24);
            assertThat(db.jdbc.queryForList("SELECT code FROM roles ORDER BY sort", String.class))
                    .containsExactly("super_admin", "admin", "user", "operations_manager", "clerk");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isEqualTo(1);
            var auth = auth(db);
            var login = new LoginRequest(" admin ", " Dorm@123456 ");
            assertThat(auth.login(login.username(), login.password()).token()).isNotBlank();
            assertThat(db.jdbc.queryForObject("SELECT password FROM users WHERE username='admin'", String.class))
                    .startsWith("$argon2id$").isNotEqualTo("Dorm@123456");

            var users = new AdminUserService(db.mapper(UserMapper.class), db.mapper(RoleMapper.class), db.mapper(UserRoleMapper.class));
            var admin = users.createUser(new UserCreateRequest("operator", "operator-password", null, null, null, null, 1, List.of("admin")));
            var ordinary = users.createUser(new UserCreateRequest("ordinary", "ordinary-password", null, null, null, null, 1, List.of("user")));
            assertThat(encoder.matches("operator-password", db.jdbc.queryForObject("SELECT password FROM users WHERE username='operator'", String.class))).isTrue();
            assertThat(auth.login("operator", "operator-password").token()).isNotBlank();
            assertThat(auth.login("ordinary", "ordinary-password").token()).isNotBlank();
            var permissions = new AdminPermissionService(db.mapper(UserRoleMapper.class), db.mapper(MenuMapper.class));
            permissions.requirePermissions(new AuthenticatedUser(admin.id(), "operator", List.of("admin")),
                    "system:user:list", "system:user:create", "system:user:update", "system:user:delete", "system:user:export",
                    "system:role:list", "system:role:create", "system:role:update", "system:role:delete",
                    "system:menu:list", "system:menu:create", "system:menu:update", "system:menu:delete", "system:file:manage");
            for (String denied : List.of("system:user:list", "system:role:update", "system:menu:create", "system:file:manage")) {
                assertThatThrownBy(() -> permissions.requirePermissions(new AuthenticatedUser(ordinary.id(), "ordinary", List.of("user")), denied))
                        .isInstanceOf(BizException.class).hasFieldOrPropertyWithValue("error", BusinessError.PERMISSION_DENIED);
            }
            var menus = new AdminMenuService(db.mapper(MenuMapper.class), db.mapper(UserRoleMapper.class), db.mapper(RoleMapper.class), db.mapper(RoleMenuMapper.class));
            assertThat(menus.userMenus(ordinary.id())).extracting(m -> m.path())
                    .containsExactlyInAnyOrder("/home", "/ai", "/ai/intelligentConversation", "/ai/page-agent");
            for (String component : db.jdbc.queryForList("SELECT component FROM menus WHERE component IS NOT NULL AND component <> ''", String.class)) {
                var base = Path.of("../admin/src/views" + component);
                assertThat(Files.exists(Path.of(base + ".vue")) || Files.exists(Path.of(base + ".tsx")))
                        .as("Existing frontend component %s", component).isTrue();
            }
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM customers", Integer.class)).isZero();
            assertSeedCatalog(db);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_oauth_accounts", Integer.class)).isZero();
        }
    }

    @Test
    void repeatingSeedPreservesExistingGrantsAndDoesNotResurrectRevokedPermissions() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Integer.class)).isEqualTo(1);
            db.jdbc.update("INSERT INTO users(id,username,status) VALUES(100,'manager-test',1),(101,'clerk-test',1)");
            db.jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT 100,id FROM roles WHERE code='operations_manager'");
            db.jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT 101,id FROM roles WHERE code='clerk'");
            var permissions = new AdminPermissionService(db.mapper(UserRoleMapper.class), db.mapper(MenuMapper.class));
            var manager = new AuthenticatedUser(100, "manager-test", List.of("operations_manager"));
            var clerk = new AuthenticatedUser(101, "clerk-test", List.of("clerk"));
            permissions.requirePermissions(manager, "catalog:product:create", "inventory:stock:adjust", "shop:settings:update", "system:file:manage");
            permissions.requirePermissions(clerk, "catalog:product:read", "inventory:stock:read");
            for (String denied : List.of("inventory:stock:adjust", "shop:settings:update", "system:file:manage", "catalog:product:update")) {
                assertThatThrownBy(() -> permissions.requirePermissions(clerk, denied)).isInstanceOf(BizException.class);
            }
            assertThatThrownBy(() -> permissions.requirePermissions(manager, "system:user:create")).isInstanceOf(BizException.class);
            db.jdbc.update("DELETE rm FROM role_menus rm JOIN roles r ON r.id=rm.role_id WHERE r.code='operations_manager' AND rm.menu_id='ops_stock_adjust'");
            db.jdbc.update("UPDATE menus SET name='经营自定义商品菜单' WHERE menu_id='ops_products'");
            db.jdbc.update("UPDATE roles SET name='经营自定义角色',status=0 WHERE code='user'");
            var assignments = db.jdbc.queryForList("SELECT * FROM role_menus ORDER BY id");
            var roles = db.jdbc.queryForList("SELECT * FROM roles ORDER BY id");
            db.executeSqlScript("seed.sql");
            assertThatThrownBy(() -> permissions.requirePermissions(manager, "inventory:stock:adjust")).isInstanceOf(BizException.class);
            assertThat(db.jdbc.queryForObject("SELECT name FROM menus WHERE menu_id='ops_products'", String.class)).isEqualTo("经营自定义商品菜单");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Integer.class)).isEqualTo(3);
            assertThat(db.jdbc.queryForList("SELECT * FROM role_menus ORDER BY id")).isEqualTo(assignments);
            assertThat(db.jdbc.queryForList("SELECT * FROM roles ORDER BY id")).isEqualTo(roles);
        }
    }

    @Test
    void firstSeedPreservesAPreexistingDisabledOrdinaryRoleAndPasswordlessAccount() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.jdbc.update("INSERT INTO roles(name,code,description,status,sort) VALUES('自定义普通角色','user','保留说明',0,9)");
            db.jdbc.update("INSERT INTO users(username,password,nickname,status) VALUES('github_account',NULL,'GitHub账号',1)");
            var role = db.jdbc.queryForMap("SELECT * FROM roles WHERE code='user'");
            var account = db.jdbc.queryForMap("SELECT * FROM users WHERE username='github_account'");
            db.executeSqlScript("seed.sql");
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForMap("SELECT * FROM roles WHERE code='user'")).isEqualTo(role);
            assertThat(db.jdbc.queryForMap("SELECT * FROM users WHERE username='github_account'")).isEqualTo(account);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM role_menus rm JOIN roles r ON r.id=rm.role_id WHERE r.code='user'", Integer.class)).isZero();
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_roles ur JOIN users u ON u.id=ur.user_id WHERE u.username='github_account'", Integer.class)).isZero();
            assertThat(db.jdbc.queryForObject("SELECT password FROM users WHERE username='github_account'", String.class)).isNull();
            assertThatThrownBy(() -> auth(db).login("github_account", "null"))
                    .isInstanceOf(BizException.class).hasFieldOrPropertyWithValue("error", BusinessError.INVALID_CREDENTIALS);
        }
    }

    @Test
    void repeatingSeedRestoresMissingCatalogAndMenuRowsWithoutTouchingOtherStock() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.executeSqlScript("seed.sql");
            var otherStock = db.jdbc.queryForList("SELECT * FROM product_variants WHERE id<>30004 ORDER BY id");
            var otherMovements = db.jdbc.queryForList("SELECT * FROM stock_movements WHERE variant_id<>30004 ORDER BY id");
            db.jdbc.update("DELETE FROM stock_movements WHERE variant_id=30004");
            db.jdbc.update("DELETE FROM product_variants WHERE id=30004");
            db.jdbc.update("DELETE FROM categories WHERE id=10005");
            db.jdbc.update("DELETE FROM menus WHERE menu_id='ops_log_read'");
            db.executeSqlScript("seed.sql");
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM menus WHERE menu_id='ops_log_read'", Integer.class)).isEqualTo(1);
            assertThat(db.jdbc.queryForList("SELECT * FROM product_variants WHERE id<>30004 ORDER BY id")).isEqualTo(otherStock);
            assertThat(db.jdbc.queryForList("SELECT * FROM stock_movements WHERE variant_id<>30004 ORDER BY id")).isEqualTo(otherMovements);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE variant_id=30004", Integer.class)).isEqualTo(1);
            assertSeedCatalog(db);
        }
    }

    @Test
    void repeatedSeedPreservesOperatingEditsAndReservedInventory() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.executeSqlScript("seed.sql");
            long variantId = db.jdbc.queryForObject("SELECT MIN(id) FROM product_variants", Long.class);
            db.jdbc.update("UPDATE shop_settings SET name='经营修改',delivery_fee_cents=321,group_max_members=8,updated_at='2026-11-01 00:00:00' WHERE id=1");
            db.jdbc.update("UPDATE categories SET name='经营分类',enabled=0,sort_order=99 WHERE id=(SELECT category_id FROM products WHERE id=(SELECT product_id FROM product_variants WHERE id=?))", variantId);
            db.jdbc.update("UPDATE products SET name='经营商品',status='inactive',description='已调整',sort_order=88 WHERE id=(SELECT product_id FROM product_variants WHERE id=?)", variantId);
            db.jdbc.update("UPDATE product_variants SET name='经营规格',price_cents=1234,group_price_cents=NULL,enabled=0 WHERE id=?", variantId);
            db.jdbc.update("INSERT INTO customers(id,username,password_hash,nickname,created_at,updated_at) VALUES(1,'test-user','test-only-hash','测试',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(1,'SEED-TEST',1,'00000000-0000-4000-8000-000000000001',1234,0,1234,UTC_TIMESTAMP(6)+INTERVAL 15 MINUTE,'自由楼栋','测试','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)+INTERVAL 30 MINUTE,JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.tx(() -> {
                db.jdbc.queryForObject("SELECT id FROM product_variants WHERE id=? FOR UPDATE", Long.class, variantId);
                db.jdbc.update("UPDATE product_variants SET on_hand_quantity=on_hand_quantity-2 WHERE id=?", variantId);
                db.jdbc.update("INSERT INTO stock_movements(variant_id,kind,on_hand_delta,reserved_delta,on_hand_after,reserved_after,reason,actor_ref,created_at) SELECT id,'adjust',-2,0,on_hand_quantity,reserved_quantity,'测试盘点','test:operator',UTC_TIMESTAMP(6) FROM product_variants WHERE id=?", variantId);
                db.jdbc.update("UPDATE product_variants SET reserved_quantity=1 WHERE id=?", variantId);
                db.jdbc.update("INSERT INTO stock_movements(variant_id,order_id,kind,on_hand_delta,reserved_delta,on_hand_after,reserved_after,reason,actor_ref,created_at) SELECT id,1,'reserve',0,1,on_hand_quantity,reserved_quantity,'测试订单占用','test:operator',UTC_TIMESTAMP(6) FROM product_variants WHERE id=?", variantId);
            });
            var tables = List.of("shop_settings", "categories", "products", "product_variants", "stock_movements");
            var before = tables.stream().map(table -> db.jdbc.queryForList("SELECT * FROM " + table + " ORDER BY id")).toList();
            db.executeSqlScript("seed.sql");
            db.executeSqlScript("seed.sql");
            for (int i = 0; i < tables.size(); i++) {
                assertThat(db.jdbc.queryForList("SELECT * FROM " + tables.get(i) + " ORDER BY id")).isEqualTo(before.get(i));
            }
            assertInventoryMatchesLedger(db);
        }
    }

    @Test
    void concurrentSeedImportsDoNotDuplicateAccountsPermissionsOrInitialStock() throws Exception {
        try (var db = new MySqlTestSupport(); var pool = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var futures = List.of(1, 2).stream().map(i -> pool.submit(() -> {
                start.await();
                db.executeSqlScript("seed.sql");
                return true;
            })).toList();
            start.countDown();
            for (var future : futures) assertThat(future.get(20, TimeUnit.SECONDS)).isTrue();
            assertSeedCatalog(db);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isEqualTo(1);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM roles", Integer.class)).isEqualTo(5);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Integer.class)).isEqualTo(1);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM role_menus rm JOIN roles r ON r.id=rm.role_id JOIN menus m ON m.menu_id=rm.menu_id WHERE r.code='clerk' AND m.buttonPermission IN ('orders:read','delivery:start','delivery:complete')", Integer.class)).isEqualTo(3);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM role_menus rm JOIN roles r ON r.id=rm.role_id JOIN menus m ON m.menu_id=rm.menu_id WHERE r.code='operations_manager' AND m.buttonPermission IN ('inventory:stock:adjust','finance:payment:read')", Integer.class)).isEqualTo(2);
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class))
                    .isEqualTo(db.jdbc.queryForObject("SELECT COUNT(*) FROM product_variants", Integer.class));
        }
    }

    @Test
    void failedInitialLedgerWriteRollsBackAccountsPermissionsAndTheWholeCatalog() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.jdbc.execute("CREATE TRIGGER reject_seed_ledger BEFORE INSERT ON stock_movements FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='test ledger failure'");
            assertThatThrownBy(() -> db.executeSqlScript("seed.sql"))
                    .isInstanceOf(Exception.class).hasStackTraceContaining("test ledger failure");
            assertTablesEmpty(db);
        }
    }

    @Test
    void repeatingSeedDoesNotResetAnExistingAdministratorsPassword() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.executeSqlScript("seed.sql");
            String changedHash = encoder.encode("changed-admin-password");
            db.jdbc.update("UPDATE users SET password=? WHERE username='admin'", changedHash);
            var grants = db.jdbc.queryForList("SELECT * FROM role_menus ORDER BY id");
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForObject("SELECT password FROM users WHERE username='admin'", String.class)).isEqualTo(changedHash);
            assertThat(auth(db).login("admin", "changed-admin-password").token()).isNotBlank();
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isEqualTo(1);
            assertThat(db.jdbc.queryForList("SELECT * FROM role_menus ORDER BY id")).isEqualTo(grants);
            db.jdbc.update("DELETE FROM user_roles WHERE user_id=(SELECT id FROM users WHERE username='admin')");
            db.executeSqlScript("seed.sql");
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Integer.class)).isZero();
            assertThat(db.jdbc.queryForObject("SELECT password FROM users WHERE username='admin'", String.class)).isEqualTo(changedHash);
        }
    }

    @Test
    void adminRelationshipsAndOAuthIdentitiesEnforceUniqueness() throws Exception {
        try (var db = new MySqlTestSupport()) {
            db.executeSqlScript("seed.sql");
            assertThatThrownBy(() -> db.jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT user_id,role_id FROM user_roles LIMIT 1"))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            assertThatThrownBy(() -> db.jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(999999,'2')"))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
            db.jdbc.update("INSERT INTO user_oauth_accounts(user_id,provider,provider_user_id,provider_username) SELECT id,'github','42','test' FROM users WHERE username='admin'");
            assertThatThrownBy(() -> db.jdbc.update("INSERT INTO user_oauth_accounts(user_id,provider,provider_user_id,provider_username) SELECT id,'github','43','other' FROM users WHERE username='admin'"))
                    .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        }
    }

    private AdminAuthService auth(MySqlTestSupport db) {
        return new AdminAuthService(db.mapper(UserMapper.class), db.mapper(UserRoleMapper.class), db.mapper(MenuMapper.class),
                new JwtService("01234567890123456789012345678901", false));
    }

    private void assertSeedCatalog(MySqlTestSupport db) {
        var catalog = new CatalogService(db.mapper(CatalogMapper.class));
        assertThat(catalog.categories()).hasSize(5);
        var page = catalog.products(null, null, 1, 50);
        assertThat(page.items()).hasSize(2);
        for (var product : page.items()) {
            assertThat(product.coverImageUrl()).startsWith("/static/home/");
            assertThat(Files.exists(Path.of("../app/src" + product.coverImageUrl()))).isTrue();
            var detail = catalog.detail(Long.parseLong(product.id()));
            assertThat(detail.variants()).hasSize(2).allSatisfy(variant -> {
                assertThat(variant.priceCents()).isPositive();
                assertThat(variant.availableQuantity()).isPositive();
                assertThat(variant.availability()).isEqualTo("available");
            });
        }
        var shop = new ShopService(db.mapper(ShopMapper.class), new DisabledPaymentGateway()).shop("h5");
        assertThat(shop.name()).isNotBlank();
        assertThat(shop.canOrder()).isTrue();
        assertThat(shop.paymentScenes()).containsExactly("wechat_h5", "alipay_wap");
        for (String table : List.of("customers", "customer_sessions", "customer_addresses", "shopping_groups", "shopping_group_members", "shopping_group_items", "orders", "order_items", "payments", "refund_requests", "refund_transactions", "deliveries")) {
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class)).as(table).isZero();
        }
        assertInventoryMatchesLedger(db);
    }

    private void assertInventoryMatchesLedger(MySqlTestSupport db) {
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM product_variants v LEFT JOIN (SELECT variant_id,SUM(on_hand_delta) on_hand,SUM(reserved_delta) reserved FROM stock_movements GROUP BY variant_id) s ON s.variant_id=v.id WHERE s.variant_id IS NULL OR v.on_hand_quantity<>s.on_hand OR v.reserved_quantity<>s.reserved", Integer.class)).isZero();
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM product_variants v JOIN stock_movements s ON s.id=(SELECT MAX(last.id) FROM stock_movements last WHERE last.variant_id=v.id) WHERE v.on_hand_quantity<>s.on_hand_after OR v.reserved_quantity<>s.reserved_after", Integer.class)).isZero();
    }

    private void assertTablesEmpty(MySqlTestSupport db) {
        for (String table : TABLES) {
            assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class)).as(table).isZero();
        }
    }

}
