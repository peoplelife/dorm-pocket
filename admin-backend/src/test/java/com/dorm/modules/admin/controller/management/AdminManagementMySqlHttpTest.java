package com.dorm.modules.admin.controller.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.DormApplication;
import com.dorm.modules.admin.security.JwtService;
import com.dorm.testsupport.MySqlTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.util.List;

/** Full management entry stack against the production MySQL schema and seed grants. */
@SpringBootTest(classes = DormApplication.class, properties = {
        "dorm.jobs.enabled=false", "dorm.payment.reconciliation-enabled=false" })
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class AdminManagementMySqlHttpTest {
    private static MySqlTestSupport db;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) throws Exception {
        db = new MySqlTestSupport();
        db.executeSqlScript("seed.sql");
        properties.add("spring.datasource.url", () -> ((com.mysql.cj.jdbc.MysqlDataSource) db.dataSource).getUrl());
        properties.add("spring.datasource.username", () -> System.getenv().getOrDefault("DORM_TEST_DB_USER", "root"));
        properties.add("spring.datasource.password", () -> System.getenv().getOrDefault("DORM_TEST_DB_PASSWORD", ""));
        properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    }

    @AfterAll static void close() throws Exception { if (db != null) db.close(); }

    private JsonNode call(String token, MockHttpServletRequestBuilder request) throws Exception {
        return json.readTree(mvc.perform(request.header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString()).path("data");
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType("application/json").content(json.writeValueAsString(body));
    }

    @Test
    void realRoutesReadProjectionsMutateWithAuditAndRespectLiveClerkPermissions() throws Exception {
        db.jdbc.update("INSERT INTO users(id,username,status) VALUES(9101,'test-clerk',1)");
        db.jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT 9101,id FROM roles WHERE code='clerk'");
        db.jdbc.update("INSERT INTO customers(id,nickname,phone,status,created_at,updated_at) VALUES(1,'同学','13800138000','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO orders(id,order_no,payer_customer_id,submission_key,lifecycle_status,inventory_status,items_amount_cents,delivery_fee_cents,total_cents,payment_expires_at,building_name,room,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(1,'HTTP_TEST_ORDER',1,'00000000-0000-0000-0000-000000000001','processing','committed',500,0,500,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 10 MINUTE),'8栋','301','收货同学','13800138000',UTC_TIMESTAMP(6),DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 20 MINUTE),JSON_OBJECT(),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO payments(id,order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,received_amount_cents,provider_transaction_no,provider,expires_at,succeeded_at,created_at,updated_at) VALUES(1,1,1,'HTTP_TEST_PAYMENT','wechat_h5','succeeded',500,500,'HTTP_TEST_PROVIDER','wechat',DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 10 MINUTE),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("UPDATE orders SET accepted_payment_id=1 WHERE id=1");
        db.jdbc.update("INSERT INTO deliveries(order_id,status,created_at,updated_at) VALUES(1,'preparing',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO refund_requests(id,order_id,payment_id,requested_by_customer_id,source,reason,amount_cents,status,created_at,updated_at) VALUES(1,1,1,1,'customer','商品异常',500,'pending_review',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO shopping_groups(id,host_customer_id,invitation_code,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(1,1,'0123456789abcdef0123456789abcdef','open',1,2,5,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 1 HOUR),'8栋','301','收货同学','13800138000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        db.jdbc.update("INSERT INTO shopping_group_members(id,group_id,customer_id,joined_at,created_at,updated_at) VALUES(1,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        String admin = jwt.createToken(1, "admin", List.of("super_admin"));
        String clerk = jwt.createToken(9101, "test-clerk", List.of("super_admin")); // Stale claim cannot elevate DB clerk.
        for (String route : List.of("categories", "products", "inventory/variants", "stock-movements", "orders",
                "deliveries", "refund-requests", "payments", "customers", "groups", "operation-logs")) {
            JsonNode result = call(admin, get("/v1/admin/" + route).param("page", "1").param("pageSize", "6"));
            assertThat(result.path("list").isArray()).as(route).isTrue();
        }
        for (String route : List.of("products/20001", "shop", "dashboard/todos", "orders/1", "refund-requests/1", "payments/1", "customers/1", "groups/1"))
            assertThat(call(admin, get("/v1/admin/" + route)).isObject()).as(route).isTrue();
        assertThat(call(admin, get("/v1/admin/payments/1")).path("payment").path("fundingSource").asText()).isEqualTo("unverified");
        JsonNode current = call(clerk, get("/v1/admin/orders/1"));
        assertThat(current.toString()).contains("13800138000").doesNotContain("HTTP_TEST_PAYMENT", "HTTP_TEST_PROVIDER");
        mvc.perform(get("/v1/admin/payments").header("Authorization", "Bearer " + clerk))
                .andExpect(jsonPath("$.code").value(110004));
        assertThat(call(clerk, get("/v1/admin/dashboard/todos")).toString()).doesNotContain("退款", "支付");
        call(clerk, body(post("/v1/admin/orders/1/delivery/start"), java.util.Map.of("courierName", "配送员", "courierPhone", "13900139000")));
        call(clerk, body(post("/v1/admin/orders/1/delivery/complete"), java.util.Map.of()));
        assertThat(call(clerk, get("/v1/admin/orders/1")).toString()).doesNotContain("13800138000", "HTTP_TEST_PROVIDER");
        call(admin, body(post("/v1/admin/refund-requests/1/review"), java.util.Map.of("decision", "reject", "note", "核实无需退款", "stopFulfilment", false)));
        JsonNode customer = call(admin, get("/v1/admin/customers/1")).path("customer");
        call(admin, body(put("/v1/admin/customers/1/status"), java.util.Map.of("status", "disabled", "reason", "测试状态管控", "expectedUpdatedAt", customer.path("updatedAt").asText())));
        assertThat(db.jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='success'", Integer.class)).isGreaterThanOrEqualTo(4);
        db.jdbc.update("DELETE rm FROM role_menus rm JOIN roles r ON r.id=rm.role_id JOIN menus m ON m.menu_id=rm.menu_id WHERE r.code='clerk' AND m.buttonPermission='orders:read'");
        mvc.perform(get("/v1/admin/orders/1").header("Authorization", "Bearer " + clerk))
                .andExpect(jsonPath("$.code").value(110004));
    }
}
