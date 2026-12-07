package com.dormpocket.modules.groupbuy;

import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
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
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = "test")
@EnabledIfEnvironmentVariable(named = "DORM_DB_URL",
        matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/dorm_pocket(?:\\?.*)?")
@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@AutoConfigureMockMvc
@Transactional
class GroupIntegrationTest {
    private static final long HOST = 92001;
    private static final long MEMBER = 92002;
    private static final long OTHER = 92003;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;

    @Test
    void groupMembershipStockAndCheckoutFollowServerRules() throws Exception {
        db.update("""
                INSERT INTO users (id, username, password_hash, password_changed_at, nickname, role, status, created_at, updated_at)
                VALUES (92001, 'grp_host', 'fixture', UTC_TIMESTAMP(6), '拼单发起人', 'student', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
                       (92002, 'grp_member', 'fixture', UTC_TIMESTAMP(6), '拼单室友', 'student', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
                       (92003, 'grp_other', 'fixture', UTC_TIMESTAMP(6), '另一位室友', 'student', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """);
        db.update("""
                INSERT INTO service_locations (id, building_name, delivery_point) VALUES (92011, '宿舍测试楼', '一楼')
                """);
        db.update("""
                INSERT INTO user_addresses (id, user_id, service_location_id, room, contact_name, contact_phone,
                                            created_at, updated_at)
                VALUES (92012, 92001, 92011, '302', '测试联系人', '13012340000', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """);
        db.update("INSERT INTO categories (id, name) VALUES (92021, '测试零食分类')");
        db.update("""
                INSERT INTO products (id, category_id, name, cover_image_url, status)
                VALUES (92022, 92021, '测试零食', 'https://example.com/food.png', 'active')
                """);
        db.update("""
                INSERT INTO product_skus (id, product_id, sku_code, spec_name, price_cents, group_price_cents, stock_on_hand, status)
                VALUES (92023, 92022, 'group-stock', '原味', 600, 500, 3, 'active')
                """);
        db.update("""
                UPDATE store_settings SET group_min_members = 2, group_max_members = 2, delivery_fee_cents = 200,
                    free_delivery_threshold_cents = 2000, is_open = 1, business_hours = ? WHERE id = 1
                """, java.util.stream.IntStream.rangeClosed(1, 7)
                .mapToObj(day -> "{\"weekday\":" + day + ",\"start\":\"00:00\",\"end\":\"24:00\"}")
                .collect(java.util.stream.Collectors.joining(",", "[", "]")));

        var created = mvc.perform(post("/api/v1/group-buys").with(as(HOST))
                        .contentType("application/json").content("{\"addressId\":\"92012\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andExpect(jsonPath("$.data.deliveryAddress.contactPhone").value("13012340000"))
                .andReturn();
        var group = json.readTree(created.getResponse().getContentAsByteArray()).path("data");
        String groupUrl = "/api/v1/group-buys/" + group.path("id").asText();
        String inviteUrl = "/api/v1/group-invites/" + group.path("invite").path("inviteCode").asText();
        String itemUrl = groupUrl + "/items/92023";
        mvc.perform(get(groupUrl).with(as(MEMBER))).andExpect(status().isNotFound());
        mvc.perform(get(inviteUrl).with(as(MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buildingName").value("宿舍测试楼"))
                .andExpect(jsonPath("$.data.contactPhone").doesNotHaveJsonPath());
        for (int retry = 0; retry < 2; retry++) {
            mvc.perform(put(inviteUrl + "/membership").with(as(MEMBER)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.memberCount").value(2))
                    .andExpect(jsonPath("$.data.deliveryAddress.contactPhone").value(nullValue()));
        }
        mvc.perform(put(inviteUrl + "/membership").with(as(OTHER)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("GROUP_FULL"));
        mvc.perform(put(itemUrl).with(as(HOST)).contentType("application/json").content("{\"quantity\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.canCheckout").value(false));
        mvc.perform(put(itemUrl).with(as(MEMBER)).contentType("application/json").content("{\"quantity\":2}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));
        mvc.perform(put(itemUrl).with(as(MEMBER)).contentType("application/json").content("{\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.canCheckout").value(false));
        mvc.perform(get(groupUrl).with(as(HOST)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.canCheckout").value(true))
                .andExpect(jsonPath("$.data.money.itemsAmountCents").value(1800))
                .andExpect(jsonPath("$.data.money.discountCents").value(300))
                .andExpect(jsonPath("$.data.money.totalCents").value(1700));
        mvc.perform(delete(groupUrl + "/members/me").with(as(MEMBER))).andExpect(status().isOk());
        mvc.perform(delete(groupUrl + "/members/me").with(as(MEMBER))).andExpect(status().isOk());
        mvc.perform(get(groupUrl).with(as(MEMBER))).andExpect(status().isNotFound());
        mvc.perform(get(groupUrl).with(as(HOST)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items.length()").value(1));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.GroupItem.properties.selectedByUserId.title").value("选购成员用户 ID"));
    }

    private static RequestPostProcessor as(long userId) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(new SessionPrincipal(userId, "student", 1),
                null, List.of(new SimpleGrantedAuthority("ROLE_student"))));
    }
}
