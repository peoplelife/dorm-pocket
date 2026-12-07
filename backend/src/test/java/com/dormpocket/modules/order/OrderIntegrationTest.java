package com.dormpocket.modules.order;

import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = "test")
@EnabledIfEnvironmentVariable(named = "DORM_DB_URL",
        matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/dorm_pocket(?:\\?.*)?")
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@AutoConfigureMockMvc
class OrderIntegrationTest {
    private static final long BUYER = 96001, OTHER = 96002, SKU = 96023;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired OrderService orders;
    private Integer previousOpen;
    private String previousHours;

    @BeforeEach
    void fixture() {
        previousOpen = db.queryForObject("SELECT is_open FROM store_settings WHERE id=1", Integer.class);
        previousHours = db.queryForObject("SELECT business_hours FROM store_settings WHERE id=1", String.class);
        db.update("UPDATE store_settings SET is_open=1,business_hours=? WHERE id=1", IntStream.rangeClosed(1,7)
                .mapToObj(day -> "{\"weekday\":" + day + ",\"start\":\"00:00\",\"end\":\"24:00\"}")
                .collect(Collectors.joining(",", "[", "]")));
        db.update("""
                INSERT INTO users (id,username,password_hash,password_changed_at,nickname,role,status,created_at,updated_at)
                VALUES (96001,'ord_buyer','fixture',UTC_TIMESTAMP(6),'买家','student','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (96002,'ord_other','fixture',UTC_TIMESTAMP(6),'室友','student','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (96003,'ord_operator','fixture',UTC_TIMESTAMP(6),'经营者','operator','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        db.update("INSERT INTO service_locations (id,building_name,delivery_point) VALUES (96011,'订单测试楼','一楼')");
        db.update("""
                INSERT INTO user_addresses (id,user_id,service_location_id,room,contact_name,contact_phone,created_at,updated_at)
                VALUES (96012,96001,96011,'302','买家','13012340000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (96013,96002,96011,'303','室友','13012340001',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        db.update("INSERT INTO categories (id,name) VALUES (96021,'订单测试分类')");
        db.update("""
                INSERT INTO products (id,category_id,name,cover_image_url,status)
                VALUES (96022,96021,'测试零食','https://example.com/food.png','active')
                """);
        db.update("""
                INSERT INTO product_skus (id,product_id,sku_code,spec_name,price_cents,stock_on_hand,status)
                VALUES (96023,96022,'order-stock','原味',600,2,'active')
                """);
    }

    @AfterEach
    void clean() {
        db.update("DELETE FROM inventory_movements WHERE sku_id=96023");
        db.update("DELETE FROM order_items WHERE sku_id=96023");
        db.update("DELETE FROM orders WHERE buyer_user_id IN (96001,96002)");
        db.update("DELETE FROM product_skus WHERE id=96023");
        db.update("DELETE FROM products WHERE id=96022");
        db.update("DELETE FROM categories WHERE id=96021");
        db.update("DELETE FROM user_addresses WHERE id IN (96012,96013)");
        db.update("DELETE FROM service_locations WHERE id=96011");
        db.update("DELETE FROM users WHERE id IN (96001,96002,96003)");
        if (previousOpen != null) {
            db.update("UPDATE store_settings SET is_open=?,business_hours=? WHERE id=1", previousOpen, previousHours);
        }
    }

    @Test
    void quoteSubmitRecoverAndCancel() throws Exception {
        String input = input(96012, 1, 1);
        preview(BUYER,input).andExpect(jsonPath("$.data.items[0].unitPriceCents").value(600));
        assertThat(reserved()).isZero();
        var key = UUID.randomUUID().toString();
        var result = mvc.perform(post("/api/v1/orders").with(as(BUYER)).header("Idempotency-Key",key)
                        .contentType("application/json").content(input))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.money.itemsAmountCents").value(1200)).andReturn();
        var id = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/id").asText();
        assertThat(reserved()).isEqualTo(2);
        assertThat(submit(BUYER,input(96012,2),key)).isEqualTo(200);
        assertThat(submit(BUYER,input(96012,1),key)).isEqualTo(409);
        mvc.perform(get("/api/v1/orders/by-idempotency-key/{key}",key).with(as(BUYER)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(get("/api/v1/orders").with(as(BUYER)).param("tab","pending_payment"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].id").value(id));
        mvc.perform(get("/api/v1/orders/{id}",id).with(as(OTHER))).andExpect(status().isNotFound());
        for (int i=0;i<2;i++) {
            mvc.perform(post("/api/v1/orders/{id}/cancel",id).with(as(BUYER))
                            .contentType("application/json").content("{\"reason\":\"取消测试\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.orderStatus").value("cancelled"));
        }
        assertThat(reserved()).isZero();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM inventory_movements WHERE sku_id=?", Integer.class,SKU)).isEqualTo(2);
    }

    @Test
    void orderUsesCurrentPriceAndOnlyOneBuyerCanTakeLastUnit() throws Exception {
        String a = input(96012,1), b = input(96013,1);
        preview(BUYER,a).andExpect(jsonPath("$.data.items[0].unitPriceCents").value(600));
        db.update("UPDATE product_skus SET price_cents=800,stock_on_hand=1 WHERE id=?",SKU);
        var raisedOrder=mvc.perform(post("/api/v1/orders").with(as(BUYER)).header("Idempotency-Key",UUID.randomUUID().toString())
                        .contentType("application/json").content(a))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.money.itemsAmountCents").value(800)).andReturn();
        var raisedId=json.readTree(raisedOrder.getResponse().getContentAsByteArray()).at("/data/id").asLong();
        orders.cancel(BUYER,raisedId,"测试清理");
        var start=new CountDownLatch(1);
        try (var executor=Executors.newFixedThreadPool(2)) {
            var first=executor.submit(()->{start.await(); return submit(BUYER,a,UUID.randomUUID().toString());});
            var second=executor.submit(()->{start.await(); return submit(OTHER,b,UUID.randomUUID().toString());});
            start.countDown();
            assertThat(List.of(first.get(10,TimeUnit.SECONDS),second.get(10,TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201,409);
        }
        assertThat(reserved()).isEqualTo(1);
        long id=db.queryForObject("SELECT id FROM orders WHERE buyer_user_id IN (96001,96002) AND status='pending_payment'",Long.class);
        assertThat(db.queryForObject("SELECT items_amount_cents FROM orders WHERE id=?",Integer.class,id)).isEqualTo(800);
        db.update("UPDATE orders SET payment_expires_at=UTC_TIMESTAMP(6)-INTERVAL 1 SECOND WHERE id=?",id);
        orders.expire(id);
        orders.expire(id);
        assertThat(reserved()).isZero();
        assertThat(db.queryForObject("SELECT status FROM orders WHERE id=?",String.class,id)).isEqualTo("cancelled");
    }

    @Test
    void swaggerDescribesOrderFieldsWithoutQuoteToken() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.CheckoutInput.properties.customerNote.title").value("订单备注"))
                .andExpect(jsonPath("$.components.schemas.CheckoutRequest").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.Preview.properties.quoteToken").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.Preview.properties.serverTime.title").value("服务器时间"))
                .andExpect(jsonPath("$.components.schemas.Order.properties.paymentExpiresAt.title").value("支付截止时间"))
                .andExpect(jsonPath("$.components.schemas.Money.properties.totalCents.title").value("应付总额（分）"));
    }

    @Test
    void retainedOrderServiceCanReadAndCloseAnUnpaidOrder() throws Exception {
        var result=mvc.perform(post("/api/v1/orders").with(as(BUYER)).header("Idempotency-Key",UUID.randomUUID().toString())
                        .contentType("application/json").content(input(96012,1)))
                .andExpect(status().isCreated()).andReturn();
        var data=json.readTree(result.getResponse().getContentAsByteArray()).path("data");
        long id=data.path("id").asLong();
        assertThat(orders.adminList(data.path("orderNo").asText(),null,null,null,1,20).total()).isEqualTo(1);
        assertThat(orders.adminGet(id).order().deliveryAddress().contactPhone()).isEqualTo("13012340000");
        var cancelled=orders.adminCancel(96003,id,"临时缺货");
        assertThat(cancelled.order().orderStatus()).isEqualTo("cancelled");
        assertThat(cancelled.cancelledByUserId()).isEqualTo("96003");
        assertThat(reserved()).isZero();
    }

    @Test
    void ordersStillRejectClientPricesAndRequireIdempotencyKey() throws Exception {
        mvc.perform(post("/api/v1/orders").with(as(BUYER)).contentType("application/json").content(input(96012,1)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        var forged=json.readValue(input(96012,1),com.fasterxml.jackson.databind.node.ObjectNode.class).put("totalCents",1);
        mvc.perform(post("/api/v1/orders").with(as(BUYER)).header("Idempotency-Key",UUID.randomUUID().toString())
                        .contentType("application/json").content(forged.toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UNKNOWN_FIELD"));
        assertThat(reserved()).isZero();
    }

    private org.springframework.test.web.servlet.ResultActions preview(long user,String input) throws Exception {
        return mvc.perform(post("/api/v1/checkout/previews").with(as(user))
                        .contentType("application/json").content(input))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.paymentScenes").isEmpty());
    }

    private int submit(long user,String input,String key) throws Exception {
        return mvc.perform(post("/api/v1/orders").with(as(user)).header("Idempotency-Key",key)
                        .contentType("application/json").content(input)).andReturn().getResponse().getStatus();
    }

    private String input(int address,int... quantities) {
        return "{\"mode\":\"direct\",\"addressId\":\"" + address + "\",\"items\":" +
                IntStream.of(quantities).mapToObj(q -> "{\"skuId\":\"" + SKU + "\",\"quantity\":" + q + "}")
                        .collect(Collectors.joining(",", "[", "]")) + "}";
    }

    private int reserved() {
        return db.queryForObject("SELECT stock_reserved FROM product_skus WHERE id=?",Integer.class,SKU);
    }

    private static RequestPostProcessor as(long id) {
        return as(id,"student");
    }

    private static RequestPostProcessor as(long id,String role) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(new SessionPrincipal(id,role,1),
                null,List.of(new SimpleGrantedAuthority("ROLE_"+role))));
    }
}
