package com.dormpocket.modules.catalog.mapper;

import com.dormpocket.modules.catalog.dto.AdminCatalogDtos.AdminCategory;
import com.dormpocket.modules.catalog.dto.AdminCatalogDtos.AdminProduct;
import com.dormpocket.modules.catalog.dto.AdminCatalogDtos.AdminSku;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

@Mapper
public interface AdminCatalogMapper {
    String PRODUCT = """
            SELECT CAST(id AS CHAR) AS id, CAST(category_id AS CHAR) AS categoryId,
                   name, description, cover_image_url, status, sort_order, created_at, updated_at
            FROM products
            """;
    String FILTER = """
            <where>
              <if test="categoryId != null"> category_id = #{categoryId} </if>
              <if test="status != null"> AND status = #{status} </if>
              <if test="keyword != null"> AND LOCATE(#{keyword}, name) > 0 </if>
            </where>
            """;
    String SKU = """
            SELECT CAST(id AS CHAR) AS id, CAST(product_id AS CHAR) AS productId, sku_code, spec_name,
                   price_cents, group_price_cents, status, stock_on_hand, stock_reserved,
                   CASE WHEN status <> 'active' THEN 'unavailable'
                        WHEN stock_on_hand > stock_reserved THEN 'available' ELSE 'sold_out' END AS availability
            FROM product_skus
            """;
    String CATEGORY = "SELECT CAST(id AS CHAR) AS id, name, icon_url, sort_order, is_active FROM categories";

    @Select("<script>SELECT COUNT(*) FROM products " + FILTER + "</script>")
    long count(@Param("categoryId") Long categoryId, @Param("status") String status, @Param("keyword") String keyword);

    @Select("<script>" + PRODUCT + FILTER + " ORDER BY sort_order, products.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<AdminProduct> products(@Param("categoryId") Long categoryId, @Param("status") String status,
                               @Param("keyword") String keyword, @Param("limit") int limit, @Param("offset") long offset);

    @Select(PRODUCT + " WHERE id = #{id}")
    AdminProduct product(@Param("id") long id);
    @Select(PRODUCT + " WHERE id = #{id} FOR UPDATE")
    AdminProduct lockProduct(@Param("id") long id);
    @Select("""
            SELECT CAST(p.id AS CHAR) AS id, CAST(p.category_id AS CHAR) AS categoryId,
                   p.name, p.description, p.cover_image_url, p.status, p.sort_order, p.created_at, p.updated_at
            FROM product_skus s JOIN products p ON p.id = s.product_id
            WHERE s.id = #{skuId} FOR UPDATE OF p
            """)
    AdminProduct lockProductBySku(@Param("skuId") long skuId);
    @Select(SKU + " WHERE product_id = #{productId} ORDER BY product_skus.id")
    List<AdminSku> skus(@Param("productId") long productId);
    @Select(SKU + " WHERE id = #{id}")
    AdminSku sku(@Param("id") long id);
    @Select(SKU + " WHERE id = #{id} FOR UPDATE")
    AdminSku lockSku(@Param("id") long id);
    @Select("SELECT COUNT(*) FROM product_skus WHERE product_id = #{productId} AND status = 'active'")
    long activeSkuCount(@Param("productId") long productId);
    @Select(CATEGORY + " ORDER BY sort_order, categories.id")
    List<AdminCategory> categories();
    @Select(CATEGORY + " WHERE id = #{id} FOR SHARE")
    AdminCategory category(@Param("id") long id);
    @Select(CATEGORY + " WHERE id = #{id} FOR UPDATE")
    AdminCategory lockCategory(@Param("id") long id);

    @Insert("""
            INSERT INTO products (category_id, name, description, cover_image_url, status, sort_order)
            VALUES (#{categoryId}, #{name}, #{description}, #{coverImageUrl}, 'draft', #{sortOrder})
            """)
    void insertProduct(ProductWrite write);

    @Update("""
            UPDATE products SET category_id = #{categoryId}, name = #{name}, description = #{description},
                cover_image_url = #{coverImageUrl}, status = #{status}, sort_order = #{sortOrder}, updated_at = UTC_TIMESTAMP(6)
            WHERE id = #{id}
            """)
    void updateProduct(ProductWrite write);

    @Insert("""
            INSERT INTO product_skus (product_id, sku_code, spec_name, price_cents, group_price_cents, status)
            VALUES (#{productId}, #{skuCode}, #{specName}, #{priceCents}, #{groupPriceCents}, #{status})
            """)
    void insertSku(SkuWrite write);

    @Update("""
            UPDATE product_skus SET spec_name = #{specName}, price_cents = #{priceCents},
                group_price_cents = #{groupPriceCents}, status = #{status}, updated_at = UTC_TIMESTAMP(6)
            WHERE id = #{id}
            """)
    void updateSku(SkuWrite write);

    @Insert("INSERT INTO categories (name, icon_url, sort_order, is_active) VALUES (#{name}, #{iconUrl}, #{sortOrder}, #{isActive})")
    void insertCategory(CategoryWrite write);

    @Update("UPDATE categories SET name = #{name}, icon_url = #{iconUrl}, sort_order = #{sortOrder}, is_active = #{isActive} WHERE id = #{id}")
    void updateCategory(CategoryWrite write);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();

    record ProductWrite(long id, long categoryId, String name, String description, String coverImageUrl, String status, int sortOrder) {}
    record SkuWrite(long id, long productId, String skuCode, String specName, int priceCents, Integer groupPriceCents, String status) {}
    record CategoryWrite(long id, String name, String iconUrl, int sortOrder, boolean isActive) {}
}
