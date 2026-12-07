package com.dorm.modules.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dorm.DormApplication;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.refund.service.RefundService;
import com.dorm.testsupport.MySqlTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.*;

/** Exercises actual Spring transactions, MyBatis mapping and Bearer authentication end to end. */
@SpringBootTest(
        classes = DormApplication.class,
        properties = {
            "app.ai-rag.service-token=test-only-unused-token",
            "spring.flyway.enabled=false",
            "dorm.jobs.enabled=false",
            "dorm.payment.reconciliation-enabled=false"
        })
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext
@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DORM_TEST_REDIS_PORT", matches = "[0-9]+")
class AppMySqlHttpTest {
    private static MySqlTestSupport database;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockBean PaymentGateway gateway;
    @Autowired RefundService refunds;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) throws Exception {
        database = new MySqlTestSupport();
        properties.add(
                "spring.datasource.url",
                () -> ((com.mysql.cj.jdbc.MysqlDataSource) database.dataSource).getUrl());
        properties.add(
                "spring.datasource.username",
                () -> System.getenv().getOrDefault("DORM_TEST_DB_USER", "root"));
        properties.add(
                "spring.datasource.password",
                () -> System.getenv().getOrDefault("DORM_TEST_DB_PASSWORD", ""));
        properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        properties.add("spring.data.redis.host", () -> "127.0.0.1");
        properties.add("spring.data.redis.port", () -> System.getenv("DORM_TEST_REDIS_PORT"));
    }

    @AfterAll
    static void close() throws Exception {
        if (database != null) database.close();
    }

    private JsonNode call(MockHttpServletRequestBuilder request, int status) throws Exception {
        return json.readTree(
                        mvc.perform(request)
                                .andExpect(status().is(status))
                                .andExpect(jsonPath("$.code").value(0))
                                .andExpect(header().doesNotExist("Set-Cookie"))
                                .andReturn()
                                .getResponse()
                                .getContentAsString())
                .path("data");
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object body)
            throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body));
    }

    @Test
    void realAccountAddressCheckoutCancelPaymentRefundAndLogoutFlow() throws Exception {
        when(gateway.scenes("h5")).thenReturn(List.of("alipay_wap"));
        database.jdbc.update(
                "INSERT INTO shop_settings(id,name,delivery_fee_cents,eta_min_minutes,eta_max_minutes,payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,created_at,updated_at) VALUES(1,'测试店铺',100,10,20,15,2,6,30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        database.jdbc.update(
                "INSERT INTO categories(id,name,created_at,updated_at) VALUES(1,'零食',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        database.jdbc.update(
                "INSERT INTO products(id,category_id,name,cover_image_url,status,created_at,updated_at) VALUES(1,1,'薯片','https://example.test/chips.png','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        database.jdbc.update(
                "INSERT INTO product_variants(id,product_id,name,price_cents,on_hand_quantity,created_at,updated_at) VALUES(1,1,'原味',500,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        String username = "s" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String password = "correct dorm secret " + UUID.randomUUID();
        call(
                body(
                        post("/v1/app/auth/register"),
                        Map.of(
                                "username",
                                username,
                                "password",
                                password,
                                "nickname",
                                "同学",
                                "acceptedTerms",
                                true)),
                201);
        var login =
                call(
                        body(
                                post("/v1/app/auth/login").header("X-Client-Type", "h5"),
                                Map.of("username", username, "password", password)),
                        200);
        String bearer = "Bearer " + login.path("sessionToken").asText();
        assertThat(bearer.length()).isEqualTo(50);
        var address =
                call(
                        body(
                                post("/v1/app/account/addresses").header("Authorization", bearer),
                                Map.of(
                                        "buildingName",
                                        "1号楼",
                                        "room",
                                        "101",
                                        "recipientName",
                                        "同学",
                                        "recipientPhone",
                                        "13800138000",
                                        "isDefault",
                                        true)),
                        201);
        var selection = List.of(Map.of("variantId", "1", "quantity", 1));
        var quote =
                call(
                        body(
                                post("/v1/app/checkout/quote").header("Authorization", bearer),
                                Map.of(
                                        "mode",
                                        "individual",
                                        "addressId",
                                        address.path("id").asText(),
                                        "items",
                                        selection)),
                        200);
        Map<String, Object> confirmation = new HashMap<>();
        confirmation.put("groupVersion", null);
        confirmation.put("money", quote.path("money"));
        var line = quote.path("items").get(0);
        confirmation.put(
                "items",
                List.of(
                        Map.of(
                                "selectedByCustomerId",
                                line.path("selectedByCustomerId").asText(),
                                "variantId",
                                "1",
                                "quantity",
                                1,
                                "unitPriceCents",
                                500,
                                "payableUnitPriceCents",
                                500)));
        Map<String, Object> orderBody =
                Map.of(
                        "mode",
                        "individual",
                        "addressId",
                        address.path("id").asText(),
                        "items",
                        selection,
                        "confirmation",
                        confirmation);
        String submission = UUID.randomUUID().toString();
        var order =
                call(
                        body(
                                post("/v1/app/orders")
                                        .header("Authorization", bearer)
                                        .header("Idempotency-Key", submission),
                                orderBody),
                        201);
        String orderId = order.path("orderId").asText();
        assertThat(order.path("totalCents").asInt()).isEqualTo(600);
        var detail = call(get("/v1/app/orders/" + orderId).header("Authorization", bearer), 200);
        assertThat(detail.path("deliveryAddress").path("room").asText()).isEqualTo("101");
        assertThat(detail.path("items").get(0).path("variantId").isTextual()).isTrue();
        call(post("/v1/app/orders/" + orderId + "/cancel").header("Authorization", bearer), 200);
        var replay =
                call(
                        body(
                                post("/v1/app/orders")
                                        .header("Authorization", bearer)
                                        .header("Idempotency-Key", submission),
                                orderBody),
                        200);
        assertThat(replay.path("lifecycleStatus").asText()).isEqualTo("closed");
        assertThat(
                        database.jdbc.queryForObject(
                                "SELECT reserved_quantity FROM product_variants WHERE id=1",
                                Integer.class))
                .isZero();
        // Exercise real Spring proxies across payment/order/delivery/refund boundaries.
        var payableOrder =
                call(
                        body(
                                post("/v1/app/orders")
                                        .header("Authorization", bearer)
                                        .header("Idempotency-Key", UUID.randomUUID().toString()),
                                orderBody),
                        201);
        String payableOrderId = payableOrder.path("orderId").asText();
        when(gateway.start(any()))
                .thenAnswer(
                        invocation -> {
                            PaymentGateway.PaymentCommand command = invocation.getArgument(0);
                            return new PaymentGateway.PaymentResult(
                                    command.merchantPaymentNo(),
                                    command.provider(),
                                    "succeeded",
                                    command.amountCents(),
                                    "receipt-" + UUID.randomUUID(),
                                    Instant.now(),
                                    null);
                        });
        var payment =
                call(
                        body(
                                post("/v1/app/orders/" + payableOrderId + "/payments")
                                        .header("Authorization", bearer)
                                        .header("X-Client-Type", "h5"),
                                Map.of("scene", "alipay_wap")),
                        201);
        assertThat(payment.path("paymentId").isTextual()).isTrue();
        assertThat(payment.path("status").asText()).isEqualTo("succeeded");
        assertThat(payment.path("amountCents").asInt()).isEqualTo(600);
        assertThat(payment.has("launch")).isTrue();
        assertThat(payment.path("launch").isNull()).isTrue();
        var paid =
                call(
                        get("/v1/app/payments/" + payment.path("paymentId").asText())
                                .header("Authorization", bearer),
                        200);
        assertThat(paid.path("receivedAmountCents").asInt()).isEqualTo(600);
        assertThat(paid.path("isAcceptedForOrder").asBoolean()).isTrue();
        var refund =
                call(
                        body(
                                post("/v1/app/orders/" + payableOrderId + "/refund-requests")
                                        .header("Authorization", bearer),
                                Map.of("reason", "测试退款")),
                        201);
        String refundId = refund.path("refundRequestId").asText();
        var pendingRefund =
                call(
                        get("/v1/app/refund-requests/" + refundId).header("Authorization", bearer),
                        200);
        assertThat(pendingRefund.path("status").asText()).isEqualTo("pending_review");
        assertThat(pendingRefund.path("reviewedAt").isNull()).isTrue();
        assertThat(pendingRefund.path("transactions")).isEmpty();
        refunds.review(Long.parseLong(refundId), true, "test:operator", "同意", true);
        when(gateway.refund(any()))
                .thenAnswer(
                        invocation -> {
                            PaymentGateway.RefundCommand command = invocation.getArgument(0);
                            return new PaymentGateway.RefundResult(
                                    command.merchantRefundNo(),
                                    command.provider(),
                                    "succeeded",
                                    command.amountCents(),
                                    "refund-" + UUID.randomUUID(),
                                    Instant.now(),
                                    null);
                        });
        refunds.executeApproved(Long.parseLong(refundId));
        refunds.executeApproved(Long.parseLong(refundId));
        var refunded =
                call(
                        get("/v1/app/refund-requests/" + refundId).header("Authorization", bearer),
                        200);
        assertThat(refunded.path("refundedAmountCents").asInt()).isEqualTo(600);
        assertThat(refunded.path("status").asText()).isEqualTo("succeeded");
        assertThat(refunded.path("reviewedAt").asText()).endsWith("Z");
        assertThat(refunded.path("transactions")).hasSize(1);
        assertThat(refunded.path("transactions").get(0).path("id").isTextual()).isTrue();
        assertThat(refunded.path("transactions").get(0).path("succeededAt").asText()).endsWith("Z");
        var closed =
                call(get("/v1/app/orders/" + payableOrderId).header("Authorization", bearer), 200);
        assertThat(closed.path("lifecycleStatus").asText()).isEqualTo("closed");
        assertThat(closed.path("delivery").path("stoppedAt").asText()).endsWith("Z");
        assertThat(
                        database.jdbc.queryForObject(
                                "SELECT on_hand_quantity FROM product_variants WHERE id=1",
                                Integer.class))
                .isZero();
        mvc.perform(
                        body(
                                post("/v1/app/auth/sms-codes"),
                                Map.of("phone", "13800138000", "purpose", "login")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(50302));
        call(post("/v1/app/auth/logout").header("Authorization", bearer), 200);
        mvc.perform(get("/v1/app/account/addresses").header("Authorization", bearer))
                .andExpect(status().isUnauthorized());
    }
}
