package com.dorm.modules.admin.controller.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dorm.DormApplication;
import com.dorm.modules.admin.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

@SpringBootTest(classes = DormApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-foundation;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "dorm.jobs.enabled=false",
        "dorm.payment.reconciliation-enabled=false"
})
@AutoConfigureMockMvc
class AdminFoundationHttpTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwt;
    private String authorization;

    @BeforeEach
    void prepareDatabase() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS users(id BIGINT PRIMARY KEY,username VARCHAR(50),password VARCHAR(100),nickname VARCHAR(50),email VARCHAR(100),phone VARCHAR(20),avatar VARCHAR(255),status BOOLEAN,last_login TIMESTAMP,last_logout TIMESTAMP,created_at TIMESTAMP,updated_at TIMESTAMP,deleted_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS roles(id BIGINT PRIMARY KEY,name VARCHAR(50),code VARCHAR(50),description VARCHAR(200),status BOOLEAN,sort INT,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS menus(id BIGINT PRIMARY KEY,menu_id VARCHAR(50),parent_id VARCHAR(50),name VARCHAR(50),path VARCHAR(100),component VARCHAR(100),icon VARCHAR(50),sort INT,hidden BOOLEAN,is_full BOOLEAN,type VARCHAR(20),buttonPermission VARCHAR(100),status BOOLEAN,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS user_roles(id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT,role_id BIGINT,created_at TIMESTAMP,updated_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS role_menus(id BIGINT AUTO_INCREMENT PRIMARY KEY,role_id BIGINT,menu_id VARCHAR(50),created_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS products(id BIGINT PRIMARY KEY,name VARCHAR(100),status VARCHAR(20))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS customers(id BIGINT PRIMARY KEY,username VARCHAR(32),nickname VARCHAR(64))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS product_variants(id BIGINT PRIMARY KEY,product_id BIGINT,name VARCHAR(100),enabled INT,on_hand_quantity INT,reserved_quantity INT,updated_at TIMESTAMP(6))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS stock_movements(id BIGINT AUTO_INCREMENT PRIMARY KEY,variant_id BIGINT,order_id BIGINT,kind VARCHAR(30),on_hand_delta INT,reserved_delta INT,on_hand_after INT,reserved_after INT,reason VARCHAR(500),actor_ref VARCHAR(100),created_at TIMESTAMP(6))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS shop_settings(id BIGINT PRIMARY KEY,name VARCHAR(100),delivery_fee_cents INT,free_delivery_threshold_cents INT,eta_min_minutes INT,eta_max_minutes INT,payment_timeout_minutes INT,group_min_members INT,group_max_members INT,group_duration_minutes INT,support_contact VARCHAR(500),user_agreement_url VARCHAR(500),privacy_policy_url VARCHAR(500),account_closure_url VARCHAR(500),updated_at TIMESTAMP(6))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS operation_logs(id BIGINT AUTO_INCREMENT PRIMARY KEY,actor_ref VARCHAR(100) NOT NULL,actor_name VARCHAR(100) NOT NULL,action VARCHAR(100) NOT NULL,object_type VARCHAR(50) NOT NULL,object_id VARCHAR(64),summary VARCHAR(2000) NOT NULL,result VARCHAR(20) NOT NULL,failure_category VARCHAR(64),trace_id VARCHAR(128),created_at TIMESTAMP(6) NOT NULL)");
        for (String table : List.of("users", "roles", "menus", "user_roles", "role_menus", "products", "customers", "product_variants", "stock_movements", "shop_settings", "operation_logs")) {
            jdbc.execute("DELETE FROM " + table);
        }
        jdbc.update("INSERT INTO users(id,username,status) VALUES(1,'owner',TRUE),(2,'clerk',TRUE)");
        jdbc.update("INSERT INTO roles(id,name,code,status) VALUES(1,'经营者','super_admin',TRUE),(2,'店员','clerk',TRUE)");
        jdbc.update("INSERT INTO menus(id,menu_id,name,type,buttonPermission,status) VALUES(1,'inventory-read','库存查询','B','inventory:stock:read',TRUE)");
        jdbc.update("INSERT INTO user_roles(user_id,role_id) VALUES(1,1),(2,2)");
        jdbc.update("INSERT INTO role_menus(role_id,menu_id) VALUES(1,'inventory-read'),(2,'inventory-read')");
        jdbc.update("INSERT INTO products VALUES(1,'原味薯片','active'),(2,'缺货坚果','inactive')");
        jdbc.update("INSERT INTO product_variants VALUES(11,1,'海盐味',1,10,4,'2026-12-14 00:00:00'),(12,2,'大袋',0,0,0,'2026-12-14 00:00:00')");
        jdbc.update("INSERT INTO shop_settings VALUES(1,'寝口袋',100,2000,10,30,15,2,6,30,'客服说明',NULL,NULL,NULL,'2026-12-14 00:00:00')");
        authorization = "Bearer " + jwt.createToken(1, "owner", List.of("super_admin"));
    }

    @Test
    void inventoryAdjustmentsPreserveReservationsAndWriteLedgerWithAudit() throws Exception {
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .header("X-Trace-Id", "inventory-adjustment-test").contentType(MediaType.APPLICATION_JSON)
                        .content(adjustment(10, 6, "adjust")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("applied"))
                .andExpect(jsonPath("$.data.balance.variantId").value("11"))
                .andExpect(jsonPath("$.data.balance.onHandQuantity").value(6))
                .andExpect(jsonPath("$.data.balance.reservedQuantity").value(4))
                .andExpect(jsonPath("$.data.balance.availableQuantity").value(2));
        assertThat(jdbc.queryForMap("SELECT on_hand_delta,reserved_delta,on_hand_after,reserved_after,actor_ref FROM stock_movements"))
                .containsEntry("ON_HAND_DELTA", -4).containsEntry("RESERVED_DELTA", 0)
                .containsEntry("ON_HAND_AFTER", 6).containsEntry("RESERVED_AFTER", 4).containsEntry("ACTOR_REF", "admin:1");
        assertThat(jdbc.queryForMap("SELECT actor_ref,trace_id,result FROM operation_logs"))
                .containsEntry("ACTOR_REF", "admin:1").containsEntry("TRACE_ID", "inventory-adjustment-test")
                .containsEntry("RESULT", "success");
    }

    @Test
    void belowReservationAndStaleExpectedBalancesDoNotChangeTheLedger() throws Exception {
        for (String body : List.of(adjustment(10, 3, "adjust"), adjustment(9, 15, "restock"))) {
            mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        }
        assertThat(jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(10);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='failed'", Integer.class)).isEqualTo(2);
    }

    @Test
    void failedAuditPersistsControlledCategoryWithoutCopyingSensitiveRequestFields() throws Exception {
        String body = adjustment(10, 3, "adjust").replace("盘点核对", "request-only-sensitive-marker");
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .header("X-Trace-Id", "failed-adjustment-test").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        assertThat(jdbc.queryForMap("SELECT result,actor_ref,trace_id FROM operation_logs"))
                .containsEntry("RESULT", "failed").containsEntry("ACTOR_REF", "admin:1").containsEntry("TRACE_ID", "failed-adjustment-test");
        assertThat(jdbc.queryForObject("SELECT failure_category FROM operation_logs", String.class)).startsWith("result.");
        assertThat(jdbc.queryForObject("SELECT summary FROM operation_logs", String.class)).doesNotContain("request-only-sensitive-marker", "expectedOnHandQuantity", "targetOnHandQuantity");
    }

    @Test
    void failedAndSuccessfulWritesShareTheSameActionAndSafeObjectReference() throws Exception {
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(adjustment(9, 15, "restock")))
                .andExpect(jsonPath("$.code").value(180003));
        mvc.perform(get("/v1/admin/operation-logs").header("Authorization", authorization)
                        .param("action", "inventory.adjust").param("objectType", "variant").param("objectId", "11"))
                .andExpect(jsonPath("$.data.pagination.total").value(1))
                .andExpect(jsonPath("$.data.list[0].result").value("failed"));
        mvc.perform(patch("/v1/admin/shop").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(shopUpdate().replace("2026-12-14T00:00:00Z", "2026-12-13T00:00:00Z")))
                .andExpect(jsonPath("$.code").value(180003));
        mvc.perform(get("/v1/admin/operation-logs").header("Authorization", authorization)
                        .param("action", "shop.update").param("objectType", "shop").param("objectId", "1"))
                .andExpect(jsonPath("$.data.pagination.total").value(1));
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(adjustment(10, 15, "restock").replace("\"variantId\":\"11\"", "\"variantId\":\"bad-id\"")))
                .andExpect(jsonPath("$.success").value(false));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE object_id IS NULL AND action='inventory.adjust'", Integer.class)).isEqualTo(1);
    }

    @Test
    void deniedFinanceWritesRemainQueryableByTheirOriginalPaymentOrRefundObject() throws Exception {
        String clerk = "Bearer " + jwt.createToken(2, "clerk", List.of("clerk"));
        for (String[] sample : List.of(
                new String[] {"/payments/201/reconcile", "finance.payment.reconcile", "payment", "201"},
                new String[] {"/refund-requests/401/review", "finance.refund.review", "refund_request", "401"},
                new String[] {"/refund-requests/402/execute", "finance.refund.execute", "refund_request", "402"})) {
            mvc.perform(post("/v1/admin" + sample[0]).header("Authorization", clerk)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(110004));
            mvc.perform(get("/v1/admin/operation-logs").header("Authorization", authorization)
                            .param("action", sample[1]).param("objectType", sample[2]).param("objectId", sample[3]))
                    .andExpect(jsonPath("$.data.pagination.total").value(1))
                    .andExpect(jsonPath("$.data.list[0].result").value("failed"))
                    .andExpect(jsonPath("$.data.list[0].failureCategory").value("result.110004"));
        }
    }

    @Test
    void financeValidationFailuresKeepTheSameResourceReferenceWithoutReadingTheBody() throws Exception {
        for (String[] sample : List.of(
                new String[] {"/payments/201/reconcile", "{\"status\":\"succeeded\"}", "finance.payment.reconcile", "payment", "201"},
                new String[] {"/refund-requests/401/review", "{}", "finance.refund.review", "refund_request", "401"})) {
            mvc.perform(post("/v1/admin" + sample[0]).header("Authorization", authorization)
                            .contentType(MediaType.APPLICATION_JSON).content(sample[1]))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
            mvc.perform(get("/v1/admin/operation-logs").header("Authorization", authorization)
                            .param("action", sample[2]).param("objectType", sample[3]).param("objectId", sample[4]))
                    .andExpect(jsonPath("$.data.pagination.total").value(1))
                    .andExpect(jsonPath("$.data.list[0].failureCategory").value("result.100001"));
        }
    }

    @Test
    void fractionalAndStringStockNumbersAreRejectedInsteadOfCoerced() throws Exception {
        for (String body : List.of(adjustment(10, 15, "restock").replace("\"targetOnHandQuantity\":15", "\"targetOnHandQuantity\":15.9"),
                adjustment(10, 15, "restock").replace("\"expectedOnHandQuantity\":10", "\"expectedOnHandQuantity\":\"10\""))) {
            mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        }
        assertThat(jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(10);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
    }

    @Test
    void targetAlreadyReachedReportsUnchangedWithoutInventingAMovement() throws Exception {
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(adjustment(8, 10, "restock")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("unchanged"))
                .andExpect(jsonPath("$.data.movementId").isEmpty());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
    }

    @Test
    void restockCannotReduceStockAndReasonIsRequired() throws Exception {
        for (String body : List.of(adjustment(10, 6, "restock"), adjustment(10, 15, "adjust").replace("盘点核对", " "))) {
            mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        }
        assertThat(jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(10);
    }

    @Test
    void inventoryQueryFiltersSoldOutAndUsesBoundedPagination() throws Exception {
        mvc.perform(get("/v1/admin/inventory/variants").header("Authorization", authorization)
                        .param("soldOut", "true").param("page", "1").param("pageSize", "1"))
                .andExpect(jsonPath("$.data.list[0].variantId").value("12"))
                .andExpect(jsonPath("$.data.pagination.total").value(1))
                .andExpect(jsonPath("$.data.pagination.pageSize").value(1));
        mvc.perform(get("/v1/admin/inventory/variants").header("Authorization", authorization).param("pageSize", "51"))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void clerkCannotAdjustStockEvenWhenCallingTheApiDirectly() throws Exception {
        String clerk = "Bearer " + jwt.createToken(2, "clerk", List.of("clerk"));
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", clerk)
                        .contentType(MediaType.APPLICATION_JSON).content(adjustment(10, 15, "restock")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value(110004));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
    }

    @Test
    void shopSaveDetectsConcurrentChangesAndPreservesHistoricalRules() throws Exception {
        mvc.perform(patch("/v1/admin/shop").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(shopUpdate()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("新店名"))
                .andExpect(jsonPath("$.data.freeDeliveryThresholdCents").isEmpty());
        mvc.perform(patch("/v1/admin/shop").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(shopUpdate().replace("新店名", "旧页面覆盖")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(false));
        assertThat(jdbc.queryForObject("SELECT name FROM shop_settings", String.class)).isEqualTo("新店名");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM operation_logs WHERE result='success'", Integer.class)).isEqualTo(1);
    }

    @Test
    void auditFailureRollsBackBalanceAndLedgerTogether() throws Exception {
        jdbc.execute("ALTER TABLE operation_logs ADD CONSTRAINT reject_success CHECK(result <> 'success')");
        try {
            mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                            .contentType(MediaType.APPLICATION_JSON).content(adjustment(10, 15, "restock")))
                    .andExpect(status().is5xxServerError()).andExpect(jsonPath("$.success").value(false));
            assertThat(jdbc.queryForObject("SELECT on_hand_quantity FROM product_variants WHERE id=11", Integer.class)).isEqualTo(10);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class)).isZero();
        } finally {
            jdbc.execute("ALTER TABLE operation_logs DROP CONSTRAINT reject_success");
        }
    }

    @Test
    void movementsAndAuditReadsExposeControlledFactsAndFilters() throws Exception {
        mvc.perform(post("/v1/admin/inventory/adjustments").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(adjustment(10, 15, "restock")))
                .andExpect(jsonPath("$.success").value(true));
        mvc.perform(get("/v1/admin/stock-movements").header("Authorization", authorization)
                        .param("variantId", "11").param("actorRef", "admin:1").param("kind", "restock"))
                .andExpect(jsonPath("$.data.list[0].onHandDelta").value(5))
                .andExpect(jsonPath("$.data.list[0].actorRef").value("admin:1"))
                .andExpect(jsonPath("$.data.list[0].actorName").value("owner"));
        mvc.perform(get("/v1/admin/stock-movements").header("Authorization", authorization).param("actorRef", "owner"))
                .andExpect(jsonPath("$.data.list[0].actorName").value("owner"))
                .andExpect(jsonPath("$.data.pagination.total").value(1));
        String logId = jdbc.queryForObject("SELECT CAST(id AS VARCHAR) FROM operation_logs WHERE result='success'", String.class);
        mvc.perform(get("/v1/admin/operation-logs/{id}", logId).header("Authorization", authorization))
                .andExpect(jsonPath("$.data.actorRef").value("admin:1"))
                .andExpect(jsonPath("$.data.result").value("success"));
        mvc.perform(get("/v1/admin/operation-logs").header("Authorization", authorization).param("result", "success"))
                .andExpect(jsonPath("$.data.pagination.total").value(1));
    }

    private String adjustment(int expected, int target, String kind) {
        return "{\"variantId\":\"11\",\"expectedOnHandQuantity\":" + expected + ",\"targetOnHandQuantity\":" + target
                + ",\"kind\":\"" + kind + "\",\"reason\":\"盘点核对\"}";
    }

    private String shopUpdate() {
        return """
                {"expectedUpdatedAt":"2026-12-14T00:00:00Z","name":"新店名","deliveryFeeCents":0,
                 "freeDeliveryThresholdCents":null,"etaMinMinutes":10,"etaMaxMinutes":30,
                 "paymentTimeoutMinutes":15,"groupMinMembers":2,"groupMaxMembers":6,"groupDurationMinutes":30,
                 "supportContact":"客服说明","userAgreementUrl":null,"privacyPolicyUrl":null,"accountClosureUrl":null}
                """;
    }
}
