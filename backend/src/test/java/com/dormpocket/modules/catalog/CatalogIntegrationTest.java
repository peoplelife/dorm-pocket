package com.dormpocket.modules.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIfEnvironmentVariable(named = "SPRING_PROFILES_ACTIVE", matches = "test")
@EnabledIfEnvironmentVariable(named = "DORM_DB_URL",
        matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/dorm_pocket(?:\\?.*)?")
@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "dormpocket.catalog.image-hosts=example.com"})
@AutoConfigureMockMvc
@Transactional
class CatalogIntegrationTest {
    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void publicCategoriesReadCurrentOptionalIconAndDocumentItsFieldName() throws Exception {
        jdbc.update("INSERT INTO categories (id, name, icon_url, sort_order, is_active) VALUES (91003, '图标测试分类', ?, 2, 1)",
                "https://example.com/category.png");
        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '91003')].iconUrl")
                        .value(org.hamcrest.Matchers.hasItem("https://example.com/category.png")));
        jdbc.update("UPDATE categories SET icon_url = NULL WHERE id = 91003");
        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '91003')].iconUrl")
                        .value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.nullValue())));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.Category.properties.iconUrl.title").value("分类图标"))
                .andExpect(jsonPath("$.components.schemas.AdminCategory").doesNotExist());
    }

    @Test
    void PublicCatalogHidesUnlistedInventoryAndPaginatesByStableOrder() throws Exception {
        jdbc.update("""
                INSERT INTO categories (id, name, sort_order, is_active)
                VALUES (91001, '集成测试可见分类', 0, 1), (91002, '集成测试隐藏分类', 0, 0)
                """);
        jdbc.update("""
                INSERT INTO products (id, category_id, name, cover_image_url, status, sort_order)
                VALUES (91010, 91001, '集成测试薯片', 'https://example.com/chips.png', 'active', 10),
                       (91011, 91001, '集成测试曲奇', 'https://example.com/cookie.png', 'active', 10),
                       (91012, 91002, '集成测试隐形饼干', 'https://example.com/hidden.png', 'active', 5),
                       (91013, 91001, '集成测试草稿', NULL, 'draft', 1)
                """);
        jdbc.update("""
                INSERT INTO product_skus
                    (id, product_id, sku_code, spec_name, price_cents, group_price_cents, stock_on_hand, stock_reserved, status)
                VALUES (91100, 91010, 'it-chips-salt', '测试海盐味', 690, 590, 3, 1, 'active'),
                       (91101, 91010, 'it-chips-spicy', '测试香辣味', 490, 390, 1, 1, 'active'),
                       (91102, 91010, 'it-chips-hidden', '测试隐藏味', 9, NULL, 9, 0, 'inactive'),
                       (91103, 91011, 'it-cookie', '测试可可味', 890, NULL, 0, 0, 'active'),
                       (91104, 91012, 'it-hidden', '测试隐藏味', 190, NULL, 1, 0, 'active')
                """);

        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '91001')].name").value(org.hamcrest.Matchers.hasItem("集成测试可见分类")))
                .andExpect(jsonPath("$.data[?(@.id == '91002')]").isEmpty());
        mvc.perform(get("/api/v1/products").param("keyword", "集成测试").param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value("91010"))
                .andExpect(jsonPath("$.data.items[0].fromPriceCents").value(690))
                .andExpect(jsonPath("$.data.items[0].fromGroupPriceCents").value(590))
                .andExpect(jsonPath("$.data.items[0].defaultSku.id").value("91100"))
                .andExpect(jsonPath("$.data.items[0].defaultSku.specName").value("测试海盐味"))
                .andExpect(jsonPath("$.data.items[0].defaultSku.priceCents").value(690))
                .andExpect(jsonPath("$.data.items[0].availability").value("available"));
        mvc.perform(get("/api/v1/products").param("categoryId", "91001").param("keyword", "集成测试")
                        .param("page", "2").param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value("91011"))
                .andExpect(jsonPath("$.data.items[0].defaultSku.specName").value("测试可可味"))
                .andExpect(jsonPath("$.data.items[0].availability").value("sold_out"));
        jdbc.update("UPDATE product_skus SET stock_on_hand = 1 WHERE id = 91100");
        jdbc.update("UPDATE product_skus SET stock_on_hand = 4 WHERE id = 91101");
        mvc.perform(get("/api/v1/products").param("categoryId", "91001").param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].availability").value("available"))
                .andExpect(jsonPath("$.data.items[0].fromPriceCents").value(490))
                .andExpect(jsonPath("$.data.items[0].defaultSku.id").value("91100"))
                .andExpect(jsonPath("$.data.items[0].defaultSku.priceCents").value(690))
                .andExpect(jsonPath("$.data.items[0].defaultSku.availability").value("sold_out"));
        jdbc.update("UPDATE product_skus SET stock_on_hand = 3 WHERE id = 91100");
        jdbc.update("UPDATE product_skus SET stock_on_hand = 1 WHERE id = 91101");
        mvc.perform(get("/api/v1/products").param("keyword", "测试海盐味"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id").value("91010"));
        mvc.perform(get("/api/v1/products/91010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skus.length()").value(2))
                .andExpect(jsonPath("$.data.skus[1].availability").value("sold_out"))
                .andExpect(jsonPath("$.data.skus[0].stockOnHand").doesNotHaveJsonPath());
        mvc.perform(get("/api/v1/products/91012"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        mvc.perform(get("/api/v1/products").param("pageSize", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void StoreReportsClosedWithoutInventingEtaAndDocumentsChineseFieldNames() throws Exception {
        jdbc.update("UPDATE store_settings SET is_open = 0, business_hours = JSON_ARRAY() WHERE id = 1");
        jdbc.update("""
                INSERT INTO service_locations (id, building_name, delivery_point, is_active)
                VALUES (91011, '集成测试可配送宿舍', '一楼大厅', 1), (91012, '集成测试停用宿舍', '一楼大厅', 0)
                """);
        mvc.perform(get("/api/v1/store").param("serviceLocationId", "91011"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isOpen").value(false))
                .andExpect(jsonPath("$.data.businessHours").isEmpty())
                .andExpect(jsonPath("$.data.timeZone").value("Asia/Shanghai"))
                .andExpect(jsonPath("$.data.etaStart").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get("/api/v1/service-locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == '91011')].deliveryPoint").value(org.hamcrest.Matchers.hasItem("一楼大厅")))
                .andExpect(jsonPath("$.data[?(@.id == '91012')]").isEmpty());
        mvc.perform(get("/api/v1/store").param("serviceLocationId", "91012"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.Sku.properties.priceCents.title").value("单买价"))
                .andExpect(jsonPath("$.components.schemas.ProductSummary.properties.defaultSku.title").value("默认规格"))
                .andExpect(jsonPath("$.components.schemas.StoreInfo.properties.deliveryFeeCents.description").isNotEmpty())
                .andExpect(jsonPath("$.components.schemas.SkuPatch").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.LocationInput").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name == 'categoryId')].description").isNotEmpty());
    }
}
