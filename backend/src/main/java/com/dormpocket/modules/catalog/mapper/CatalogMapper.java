package com.dormpocket.modules.catalog.mapper;

import com.dormpocket.modules.catalog.dto.CatalogDtos.Category;
import com.dormpocket.modules.catalog.dto.CatalogDtos.Sku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CatalogMapper {
    String VISIBLE_PRODUCTS = """
            FROM products p
            JOIN categories c ON c.id = p.category_id
            JOIN product_skus first_sku ON first_sku.id = (
                SELECT MIN(s.id) FROM product_skus s WHERE s.product_id = p.id AND s.status = 'active'
            )
            WHERE p.status = 'active' AND c.is_active = 1
            """;
    String FILTERS = """
            <if test="categoryId != null"> AND p.category_id = #{categoryId} </if>
            <if test="keyword != null">
                AND (LOCATE(#{keyword}, p.name) > 0 OR EXISTS (
                    SELECT 1 FROM product_skus s WHERE s.product_id = p.id AND s.status = 'active'
                    AND LOCATE(#{keyword}, s.spec_name) > 0
                ))
            </if>
            """;

    @Select("""
            SELECT CAST(id AS CHAR) AS id, name, icon_url AS iconUrl, sort_order AS sortOrder
            FROM categories WHERE is_active = 1 ORDER BY sort_order, categories.id
            """)
    List<Category> categories();

    @Select("<script>SELECT COUNT(*) " + VISIBLE_PRODUCTS + FILTERS + "</script>")
    long count(@Param("categoryId") Long categoryId, @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT CAST(p.id AS CHAR) AS id, CAST(p.category_id AS CHAR) AS categoryId,
                   p.name, p.cover_image_url AS coverImageUrl,
                   CAST(first_sku.id AS CHAR) AS defaultSkuId, first_sku.spec_name AS defaultSpecName,
                   first_sku.price_cents AS defaultPriceCents, first_sku.group_price_cents AS defaultGroupPriceCents,
                   CASE WHEN first_sku.stock_on_hand > first_sku.stock_reserved
                        THEN 'available' ELSE 'sold_out' END AS defaultAvailability,
                   COALESCE(
                     (SELECT MIN(price_cents) FROM product_skus WHERE product_id = p.id AND status = 'active'
                        AND stock_on_hand > stock_reserved),
                     (SELECT MIN(price_cents) FROM product_skus WHERE product_id = p.id AND status = 'active')
                   ) AS fromPriceCents,
                   CASE WHEN EXISTS (
                       SELECT 1 FROM product_skus WHERE product_id = p.id AND status = 'active'
                        AND stock_on_hand > stock_reserved
                   ) THEN (
                       SELECT MIN(group_price_cents) FROM product_skus WHERE product_id = p.id AND status = 'active'
                        AND stock_on_hand > stock_reserved
                   ) ELSE (
                       SELECT MIN(group_price_cents) FROM product_skus WHERE product_id = p.id AND status = 'active'
                   ) END AS fromGroupPriceCents,
                   CASE WHEN EXISTS (
                       SELECT 1 FROM product_skus WHERE product_id = p.id AND status = 'active'
                        AND stock_on_hand > stock_reserved
                   ) THEN 'available' ELSE 'sold_out' END AS availability
            """ + VISIBLE_PRODUCTS + FILTERS + " ORDER BY p.sort_order, p.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<ProductSummaryRow> products(@Param("categoryId") Long categoryId, @Param("keyword") String keyword,
                                  @Param("limit") int limit, @Param("offset") long offset);

    @Select("""
            SELECT CAST(p.id AS CHAR) AS id, CAST(p.category_id AS CHAR) AS categoryId,
                   p.name, p.description, p.cover_image_url AS coverImageUrl
            """ + VISIBLE_PRODUCTS + " AND p.id = #{id}")
    ProductRow product(@Param("id") long id);

    @Select("""
            SELECT CAST(id AS CHAR) AS id, spec_name AS specName, price_cents AS priceCents,
                   group_price_cents AS groupPriceCents,
                   CASE WHEN stock_on_hand > stock_reserved THEN 'available' ELSE 'sold_out' END AS availability
            FROM product_skus WHERE product_id = #{id} AND status = 'active' ORDER BY product_skus.id
            """)
    List<Sku> skus(@Param("id") long id);

    record ProductRow(String id, String categoryId, String name, String description, String coverImageUrl) {}

    record ProductSummaryRow(String id, String categoryId, String name, String coverImageUrl,
                             int fromPriceCents, Integer fromGroupPriceCents, String availability,
                             String defaultSkuId, String defaultSpecName, int defaultPriceCents,
                             Integer defaultGroupPriceCents, String defaultAvailability) {}
}
