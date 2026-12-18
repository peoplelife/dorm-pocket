package com.dorm.modules.admin.controller.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dorm.DormApplication;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.modules.admin.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

@SpringBootTest(classes = DormApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-fulfilment;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=",
        "dorm.jobs.enabled=false", "dorm.payment.reconciliation-enabled=false"
})
@AutoConfigureMockMvc
class AdminFulfilmentHttpTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwt;
    @MockitoBean private PaymentGateway gateway;
    private String owner;
    private String clerk;

    @BeforeEach
    void fixture() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS users(id BIGINT PRIMARY KEY,username VARCHAR(50),password VARCHAR(100),nickname VARCHAR(50),email VARCHAR(100),phone VARCHAR(20),avatar VARCHAR(255),status BOOLEAN,last_login TIMESTAMP,last_logout TIMESTAMP,created_at TIMESTAMP,updated_at TIMESTAMP,deleted_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS roles(id BIGINT PRIMARY KEY,name VARCHAR(50),code VARCHAR(50),description VARCHAR(200),status BOOLEAN,sort INT,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS menus(id BIGINT PRIMARY KEY,menu_id VARCHAR(50),parent_id VARCHAR(50),name VARCHAR(50),path VARCHAR(100),component VARCHAR(100),icon VARCHAR(50),sort INT,hidden BOOLEAN,is_full BOOLEAN,type VARCHAR(20),buttonPermission VARCHAR(100),status BOOLEAN,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS user_roles(id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT,role_id BIGINT,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS role_menus(id BIGINT AUTO_INCREMENT PRIMARY KEY,role_id BIGINT,menu_id VARCHAR(50),created_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS orders(id BIGINT PRIMARY KEY,order_no VARCHAR(40),payer_customer_id BIGINT,group_id BIGINT,submission_key VARCHAR(36),lifecycle_status VARCHAR(20),inventory_status VARCHAR(20),accepted_payment_id BIGINT,items_amount_cents INT,discount_cents INT,delivery_fee_cents INT,total_cents INT,payment_expires_at TIMESTAMP,paid_at TIMESTAMP,completed_at TIMESTAMP,closed_at TIMESTAMP,close_reason VARCHAR(240),customer_note VARCHAR(500),building_name VARCHAR(80),room VARCHAR(40),recipient_name VARCHAR(80),recipient_phone VARCHAR(32),eta_start TIMESTAMP,eta_end TIMESTAMP,pricing_rules_snapshot VARCHAR(1000),created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS order_items(id BIGINT PRIMARY KEY,order_id BIGINT,selected_by_customer_id BIGINT,selected_by_nickname VARCHAR(64),variant_id BIGINT,product_name VARCHAR(160),variant_name VARCHAR(120),cover_image_url VARCHAR(2048),quantity INT,unit_price_cents INT,payable_unit_price_cents INT,created_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS deliveries(id BIGINT PRIMARY KEY,order_id BIGINT UNIQUE,status VARCHAR(20),courier_name VARCHAR(80),courier_phone VARCHAR(32),started_at TIMESTAMP,delivered_at TIMESTAMP,stopped_at TIMESTAMP,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS payments(id BIGINT PRIMARY KEY,order_id BIGINT,payer_customer_id BIGINT,merchant_payment_no VARCHAR(64),scene VARCHAR(24),status VARCHAR(20),requested_amount_cents INT,received_amount_cents INT,provider_transaction_no VARCHAR(100),provider VARCHAR(16),expires_at TIMESTAMP,succeeded_at TIMESTAMP,closed_at TIMESTAMP,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS refund_requests(id BIGINT PRIMARY KEY,order_id BIGINT,payment_id BIGINT,source VARCHAR(16),reason VARCHAR(500),amount_cents INT,status VARCHAR(20),created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS refund_transactions(id BIGINT PRIMARY KEY,refund_request_id BIGINT,amount_cents INT,status VARCHAR(20))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS shopping_groups(id BIGINT PRIMARY KEY,status VARCHAR(20),host_customer_id BIGINT,version BIGINT,min_members INT,max_members INT,expires_at TIMESTAMP,building_name VARCHAR(80),room VARCHAR(40),recipient_name VARCHAR(80),recipient_phone VARCHAR(32),updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS product_variants(id BIGINT PRIMARY KEY,on_hand_quantity INT,reserved_quantity INT,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS stock_movements(id BIGINT AUTO_INCREMENT PRIMARY KEY,variant_id BIGINT,order_id BIGINT,kind VARCHAR(30),on_hand_delta INT,reserved_delta INT,on_hand_after INT,reserved_after INT,reason VARCHAR(240),actor_ref VARCHAR(80),created_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS operation_logs(id BIGINT AUTO_INCREMENT PRIMARY KEY,actor_ref VARCHAR(100),actor_name VARCHAR(100),action VARCHAR(100),object_type VARCHAR(50),object_id VARCHAR(64),summary VARCHAR(2000),result VARCHAR(20),failure_category VARCHAR(64),trace_id VARCHAR(128),created_at TIMESTAMP)");
        for (String table : List.of("users", "roles", "menus", "user_roles", "role_menus", "orders", "order_items", "deliveries", "payments", "refund_requests", "refund_transactions", "shopping_groups", "product_variants", "stock_movements", "operation_logs")) jdbc.execute("DELETE FROM " + table);
        jdbc.update("INSERT INTO users(id,username,status) VALUES(1,'owner',TRUE),(2,'clerk',TRUE)");
        jdbc.update("INSERT INTO roles(id,name,code,status) VALUES(1,'经营者','super_admin',TRUE),(2,'店员','clerk',TRUE)");
        jdbc.update("INSERT INTO user_roles(user_id,role_id) VALUES(1,1),(2,2)");
        int index = 1;
        for (String permission : List.of("orders:read", "delivery:read", "delivery:start", "delivery:complete", "dashboard:todos:read")) {
            jdbc.update("INSERT INTO menus(id,menu_id,name,type,buttonPermission,status) VALUES(?,?,?,'B',?,TRUE)", index, "b2-" + index, permission, permission);
            jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(2,?)", "b2-" + index++);
        }
        owner = "Bearer " + jwt.createToken(1, "owner", List.of("super_admin"));
        clerk = "Bearer " + jwt.createToken(2, "clerk", List.of("clerk"));
        order(101, null, "pending_payment", "reserved", null);
        order(102, 501L, "processing", "committed", 202L);
        jdbc.update("INSERT INTO product_variants VALUES(11,10,2,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO deliveries(id,order_id,status,created_at,updated_at) VALUES(301,102,'preparing',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,received_amount_cents,provider_transaction_no,provider,expires_at,succeeded_at,created_at,updated_at) VALUES(202,102,1,'LOCAL_P202','wechat_h5','succeeded',900,900,'LOCAL_202','wechat',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        jdbc.update("INSERT INTO refund_requests(id,order_id,payment_id,source,amount_cents,status,created_at) VALUES(401,102,202,'customer',900,'rejected',CURRENT_TIMESTAMP)");
    }

    @Test
    void orderDetailUsesSoldSnapshotsAndOmitsUnauthorizedFinanceFields() throws Exception {
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", clerk))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.type").value("group"))
                .andExpect(jsonPath("$.data.items[0].productName").value("成交时薯片"))
                .andExpect(jsonPath("$.data.items[0].selectedByCustomerId").value("9"))
                .andExpect(jsonPath("$.data.items[0].discountCents").value(200))
                .andExpect(jsonPath("$.data.contactVisible").value(true))
                .andExpect(jsonPath("$.data.deliveryAddress.recipientPhone").value("13800138000"))
                .andExpect(jsonPath("$.data.payments").doesNotHaveJsonPath()).andExpect(jsonPath("$.data.refunds").doesNotHaveJsonPath());
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", owner))
                .andExpect(jsonPath("$.data.payments[0].id").value("202"))
                .andExpect(jsonPath("$.data.refunds[0].id").value("401"));
    }

    @Test
    void paymentAndRefundPermissionsAreIndependentAndHistoricalPrivacyIsRechecked() throws Exception {
        jdbc.update("INSERT INTO menus(id,menu_id,name,type,buttonPermission,status) VALUES(20,'payment-read','付款只读','B','finance:payment:read',TRUE),(21,'history-privacy','历史隐私','B','orders:privacy:read',TRUE)");
        jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(2,'payment-read'),(2,'history-privacy')");
        jdbc.update("UPDATE orders SET lifecycle_status='completed' WHERE id=102");
        jdbc.update("UPDATE deliveries SET status='delivered' WHERE order_id=102");
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.payments[0].id").value("202"))
                .andExpect(jsonPath("$.data.refunds").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data.contactVisible").value(true));
        jdbc.update("DELETE FROM role_menus WHERE role_id=2 AND menu_id='history-privacy'");
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.contactVisible").value(false))
                .andExpect(jsonPath("$.data.deliveryAddress.recipientPhone").value("138****8000"));
    }

    @Test
    void invalidCourierContactsDoNotChangeTheTask() throws Exception {
        for (String body : List.of("{\"courierName\":\"配送\",\"courierPhone\":\"-------\"}",
                "{\"courierName\":\"配送\",\"courierPhone\":13800138001}")) {
            mvc.perform(post("/v1/admin/orders/102/delivery/start").header("Authorization", owner)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        }
        assertThat(jdbc.queryForObject("SELECT status FROM deliveries WHERE order_id=102", String.class)).isEqualTo("preparing");
    }

    @Test
    void fulfilmentWritesRejectClientStateAndTimeClaimsBeforeChangingFacts() throws Exception {
        mvc.perform(post("/v1/admin/orders/101/close").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"核对关闭\",\"lifecycleStatus\":\"closed\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        mvc.perform(post("/v1/admin/orders/102/delivery/start").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courierName\":\"配送\",\"courierPhone\":\"13800138001\",\"startedAt\":\"2026-12-14T00:00:00Z\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        jdbc.update("UPDATE deliveries SET status='delivering' WHERE order_id=102");
        mvc.perform(post("/v1/admin/orders/102/delivery/complete").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"delivered\",\"deliveredAt\":\"2026-12-14T00:00:00Z\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=101", String.class)).isEqualTo("pending_payment");
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=102", String.class)).isEqualTo("processing");
        assertThat(jdbc.queryForObject("SELECT status FROM deliveries WHERE order_id=102", String.class)).isEqualTo("delivering");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='success'", Integer.class)).isZero();
    }

    @Test
    void deliveryCompleteAcceptsAnAbsentBodyAndAnEmptyObjectOnTheOriginalTask() throws Exception {
        start("配送", "13800138001");
        mvc.perform(post("/v1/admin/orders/102/delivery/complete").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.changed").value(true));
        complete().andExpect(jsonPath("$.data.changed").value(false));
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=102", String.class)).isEqualTo("completed");
    }

    @Test
    void overflowingUnparsedOrderIdDoesNotBecomeAnAuditObjectReference() throws Exception {
        mvc.perform(post("/v1/admin/orders/9999999999999999999/close").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"无效ID\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
        assertThat(jdbc.queryForObject("SELECT object_id FROM operation_logs WHERE result='failed'", String.class)).isNull();
    }

    @Test
    void historicalAndUnpaidClerkViewsMaskContactsAndHidePrivateNotes() throws Exception {
        jdbc.update("UPDATE orders SET lifecycle_status='completed' WHERE id=102");
        jdbc.update("UPDATE deliveries SET status='delivered' WHERE order_id=102");
        for (String id : List.of("101", "102")) {
            mvc.perform(get("/v1/admin/orders/{id}", id).header("Authorization", clerk))
                    .andExpect(jsonPath("$.data.contactVisible").value(false))
                    .andExpect(jsonPath("$.data.deliveryAddress.recipientPhone").value("138****8000"))
                    .andExpect(jsonPath("$.data.deliveryAddress.room").isEmpty())
                    .andExpect(jsonPath("$.data.customerNote").isEmpty());
        }
        mvc.perform(get("/v1/admin/deliveries").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.list[0].contactVisible").value(false))
                .andExpect(jsonPath("$.data.list[0].deliveryAddress.room").isEmpty());
    }

    @Test
    void administrativeCloseReleasesOnceAndRepeatedCloseReturnsOriginalFact() throws Exception {
        close(101, "库存核对关闭").andExpect(jsonPath("$.data.changed").value(true));
        close(101, "第二次原因不覆盖").andExpect(jsonPath("$.data.changed").value(false))
                .andExpect(jsonPath("$.data.closeReason").value("库存核对关闭"));
        assertThat(jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=11", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE order_id=101 AND kind='release'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT actor_ref FROM stock_movements WHERE order_id=101 AND kind='release'", String.class)).isEqualTo("admin:1");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='success'", Integer.class)).isEqualTo(1);
    }

    @Test
    void unresolvedChannelOutcomeNeverClosesOrReleasesInventory() throws Exception {
        jdbc.update("INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,provider,expires_at,created_at,updated_at) VALUES(201,101,1,'unknown','wechat_h5','processing',900,'wechat',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        when(gateway.close(any())).thenThrow(new IllegalStateException("Channel outcome unknown"));
        mvc.perform(post("/v1/admin/orders/101/close").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"人工核对\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(180004));
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=101", String.class)).isEqualTo("pending_payment");
        assertThat(jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
    }

    @Test
    void repeatedDeliveryActionsPreserveContactsAndCompleteTheSameOrder() throws Exception {
        start("张配送", "13800138001").andExpect(jsonPath("$.data.changed").value(true));
        start("不能覆盖", "13800138002").andExpect(jsonPath("$.data.changed").value(false))
                .andExpect(jsonPath("$.data.courierName").value("张配送"));
        complete().andExpect(jsonPath("$.data.changed").value(true));
        complete().andExpect(jsonPath("$.data.changed").value(false));
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=102", String.class)).isEqualTo("completed");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM deliveries WHERE order_id=102", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='success'", Integer.class)).isEqualTo(2);
    }

    @Test
    void stoppedDeliveryCannotBeStartedOrMarkedDelivered() throws Exception {
        jdbc.update("UPDATE deliveries SET status='stopped' WHERE order_id=102");
        mvc.perform(post("/v1/admin/orders/102/delivery/start").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"courierName\":\"配送\",\"courierPhone\":\"13800138001\"}"))
                .andExpect(jsonPath("$.code").value(180002));
        mvc.perform(post("/v1/admin/orders/102/delivery/complete").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value(180002));
        assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=102", String.class)).isEqualTo("processing");
    }

    @Test
    void successAuditFailureRollsBackCloseAndDeliveryTogetherWithTheirBusinessFacts() throws Exception {
        jdbc.execute("ALTER TABLE operation_logs ADD CONSTRAINT b2_reject_success CHECK(result <> 'success')");
        try {
            mvc.perform(post("/v1/admin/orders/101/close").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"审计回滚\"}"))
                    .andExpect(status().is5xxServerError());
            mvc.perform(post("/v1/admin/orders/102/delivery/start").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"courierName\":\"配送\",\"courierPhone\":\"13800138001\"}"))
                    .andExpect(status().is5xxServerError());
            assertThat(jdbc.queryForObject("SELECT lifecycle_status FROM orders WHERE id=101", String.class)).isEqualTo("pending_payment");
            assertThat(jdbc.queryForObject("SELECT reserved_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT status FROM deliveries WHERE order_id=102", String.class)).isEqualTo("preparing");
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
        } finally {
            jdbc.execute("ALTER TABLE operation_logs DROP CONSTRAINT b2_reject_success");
        }
    }

    @Test
    void clerkCannotCloseAndCurrentPermissionRevocationChangesAllowedActions() throws Exception {
        mvc.perform(post("/v1/admin/orders/101/close").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"越权请求\"}"))
                .andExpect(jsonPath("$.code").value(110004));
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.allowedActions[0]").value("start_delivery"));
        jdbc.update("DELETE FROM role_menus WHERE role_id=2 AND menu_id='b2-3'");
        mvc.perform(get("/v1/admin/orders/102").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.allowedActions").isEmpty());
    }

    @Test
    void dashboardOmitsUnauthorizedMetricsAndDeliveryRowsContainSoldItems() throws Exception {
        mvc.perform(get("/v1/admin/dashboard/todos").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].key").value("preparing"))
                .andExpect(jsonPath("$.data.items[0].count").value(1));
        mvc.perform(get("/v1/admin/deliveries").header("Authorization", clerk).param("status", "preparing"))
                .andExpect(jsonPath("$.data.list[0].orderId").value("102"))
                .andExpect(jsonPath("$.data.list[0].items[0].productName").value("成交时薯片"))
                .andExpect(jsonPath("$.data.list[0].quantity").value(2));
        mvc.perform(get("/v1/admin/orders").header("Authorization", owner).param("type", "group").param("paymentStatus", "succeeded").param("refundStatus", "rejected"))
                .andExpect(jsonPath("$.data.pagination.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value("102"));
    }

    @Test
    void financeDashboardCountsSeparateExactStatusesAndCarryMatchingListFilters() throws Exception {
        jdbc.update("INSERT INTO menus(id,menu_id,name,type,buttonPermission,status) VALUES(20,'payment-read','付款只读','B','finance:payment:read',TRUE),(21,'refund-read','退款只读','B','finance:refund:read',TRUE)");
        jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(2,'payment-read'),(2,'refund-read')");
        jdbc.update("INSERT INTO payments(id,order_id,status) VALUES(203,102,'processing'),(204,102,'processing'),(205,102,'created'),(206,102,'closed')");
        jdbc.update("INSERT INTO refund_requests(id,order_id,payment_id,status) VALUES(410,102,202,'pending_review'),(411,102,202,'approved'),(412,102,202,'approved'),(413,102,202,'processing'),(414,102,202,'processing'),(415,102,202,'processing'),(416,102,202,'failed'),(417,102,202,'failed'),(418,102,202,'failed'),(419,102,202,'failed'),(420,102,202,'succeeded')");

        mvc.perform(get("/v1/admin/dashboard/todos").header("Authorization", clerk))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(7))
                .andExpect(jsonPath("$.data.items[?(@.key == 'paymentProcessing')].count").value(org.hamcrest.Matchers.contains(2)))
                .andExpect(jsonPath("$.data.items[?(@.key == 'paymentProcessing')].path").value(org.hamcrest.Matchers.contains("/payments")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'paymentProcessing')].query.status").value(org.hamcrest.Matchers.contains("processing")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundPendingReview')].count").value(org.hamcrest.Matchers.contains(1)))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundPendingReview')].query.status").value(org.hamcrest.Matchers.contains("pending_review")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundApproved')].count").value(org.hamcrest.Matchers.contains(2)))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundApproved')].query.status").value(org.hamcrest.Matchers.contains("approved")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundProcessing')].count").value(org.hamcrest.Matchers.contains(3)))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundProcessing')].query.status").value(org.hamcrest.Matchers.contains("processing")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundFailed')].count").value(org.hamcrest.Matchers.contains(4)))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundFailed')].query.status").value(org.hamcrest.Matchers.contains("failed")))
                .andExpect(jsonPath("$.data.items[?(@.key == 'refundPendingReview' || @.key == 'refundApproved' || @.key == 'refundProcessing' || @.key == 'refundFailed')].path")
                        .value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("/refunds"))));
    }

    @Test
    void financeDashboardUsesIndependentCurrentPaymentAndRefundPermissions() throws Exception {
        jdbc.update("INSERT INTO menus(id,menu_id,name,type,buttonPermission,status) VALUES(20,'payment-read','付款只读','B','finance:payment:read',TRUE),(21,'refund-read','退款只读','B','finance:refund:read',TRUE)");
        jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(2,'payment-read')");
        mvc.perform(get("/v1/admin/dashboard/todos").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.items[?(@.key == 'paymentProcessing')].count").value(org.hamcrest.Matchers.contains(0)))
                .andExpect(jsonPath("$.data.items[?(@.path == '/refunds')]").isEmpty());

        jdbc.update("DELETE FROM role_menus WHERE role_id=2 AND menu_id='payment-read'");
        jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(2,'refund-read')");
        mvc.perform(get("/v1/admin/dashboard/todos").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.items.length()").value(6))
                .andExpect(jsonPath("$.data.items[?(@.path == '/payments')]").isEmpty())
                .andExpect(jsonPath("$.data.items[?(@.path == '/refunds')].count")
                        .value(org.hamcrest.Matchers.contains(0, 0, 0, 0)));

        jdbc.update("DELETE FROM role_menus WHERE role_id=2 AND menu_id='refund-read'");
        mvc.perform(get("/v1/admin/dashboard/todos").header("Authorization", clerk))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[?(@.path == '/payments' || @.path == '/refunds')]").isEmpty());
    }

    private org.springframework.test.web.servlet.ResultActions close(long id, String reason) throws Exception {
        return mvc.perform(post("/v1/admin/orders/{id}/close", id).header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
    }

    private org.springframework.test.web.servlet.ResultActions start(String name, String phone) throws Exception {
        return mvc.perform(post("/v1/admin/orders/102/delivery/start").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{\"courierName\":\"" + name + "\",\"courierPhone\":\"" + phone + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
    }

    private org.springframework.test.web.servlet.ResultActions complete() throws Exception {
        return mvc.perform(post("/v1/admin/orders/102/delivery/complete").header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
    }

    private void order(long id, Long group, String lifecycle, String inventory, Long payment) {
        jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,group_id,submission_key,lifecycle_status,inventory_status,accepted_payment_id,items_amount_cents,discount_cents,delivery_fee_cents,total_cents,payment_expires_at,customer_note,building_name,room,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(?,?,1,?,'test-key',?,?,?,1000,200,100,900,DATEADD('MINUTE',15,CURRENT_TIMESTAMP),'请联系后放门口','8栋','301','张同学','13800138000',CURRENT_TIMESTAMP,DATEADD('MINUTE',20,CURRENT_TIMESTAMP),'{}',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", id, "ORDER-" + id, group, lifecycle, inventory, payment);
        jdbc.update("INSERT INTO order_items VALUES(?,?,9,'室友旧昵称',11,'成交时薯片','成交时原味','https://example.test/old.png',2,500,400,CURRENT_TIMESTAMP)", id + 1000, id);
    }
}
