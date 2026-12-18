package com.dorm.business.catalog.mapper;

import com.dorm.business.catalog.model.CatalogManagementModels.*;
import org.apache.ibatis.annotations.*;

import java.time.Instant;
import java.util.List;

@Mapper
public interface CatalogManagementMapper {
    String CATEGORY_COLUMNS = "id,name,icon_url,sort_order,enabled,created_at,updated_at";
    String PRODUCT_COLUMNS = "p.id,p.category_id,c.name category_name,p.name,p.description,p.cover_image_url,p.status,p.sort_order,p.created_at,p.updated_at";
    String PRODUCT_FROM = " FROM products p JOIN categories c ON c.id=p.category_id ";
    String VARIANT_COLUMNS = "id,product_id,name,price_cents,group_price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at";
    String CATEGORY_FILTER = "<where><if test='name!=null'>LOCATE(#{name},name)>0</if><if test='enabled!=null'> AND enabled=#{enabled}</if></where>";
    String PRODUCT_FILTER = "<where><if test='name!=null'>LOCATE(#{name},p.name)>0</if><if test='categoryId!=null'> AND p.category_id=#{categoryId}</if><if test='status!=null'> AND p.status=#{status}</if></where>";

    @Select("<script>SELECT " + CATEGORY_COLUMNS + " FROM categories " + CATEGORY_FILTER + " ORDER BY sort_order,id LIMIT #{limit} OFFSET #{offset}</script>")
    List<CategoryRow> categories(@Param("name") String name, @Param("enabled") Boolean enabled,
                                 @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM categories " + CATEGORY_FILTER + "</script>")
    long countCategories(@Param("name") String name, @Param("enabled") Boolean enabled);

    @Select("SELECT " + CATEGORY_COLUMNS + " FROM categories WHERE id=#{id}")
    CategoryRow category(@Param("id") long id);

    @Select("SELECT " + CATEGORY_COLUMNS + " FROM categories WHERE id=#{id} FOR UPDATE")
    CategoryRow lockCategory(@Param("id") long id);

    @Select("SELECT v.id FROM product_variants v JOIN products p ON p.id=v.product_id WHERE p.category_id=#{categoryId} ORDER BY v.id FOR UPDATE OF v")
    List<Long> lockCategoryVariants(@Param("categoryId") long categoryId);

    @Insert("INSERT INTO categories(name,icon_url,sort_order,enabled,created_at,updated_at) VALUES(#{input.name},#{input.iconUrl},#{input.sortOrder},#{input.enabled},#{now},#{now})")
    int insertCategory(@Param("input") CategoryCreate input, @Param("now") Instant now);

    @Update("UPDATE categories SET name=#{input.name},icon_url=#{input.iconUrl},sort_order=#{input.sortOrder},enabled=#{input.enabled},updated_at=#{now} WHERE id=#{id}")
    int updateCategory(@Param("id") long id, @Param("input") CategoryUpdate input, @Param("now") Instant now);

    @Select("<script>SELECT " + PRODUCT_COLUMNS + PRODUCT_FROM + PRODUCT_FILTER + " ORDER BY p.sort_order,p.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<ProductRow> products(@Param("name") String name, @Param("categoryId") Long categoryId,
                              @Param("status") String status, @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) " + PRODUCT_FROM + PRODUCT_FILTER + "</script>")
    long countProducts(@Param("name") String name, @Param("categoryId") Long categoryId, @Param("status") String status);

    @Select("SELECT " + PRODUCT_COLUMNS + PRODUCT_FROM + " WHERE p.id=#{id}")
    ProductRow product(@Param("id") long id);

    @Select("SELECT " + PRODUCT_COLUMNS + PRODUCT_FROM + " WHERE p.id=#{id} FOR UPDATE OF p")
    ProductRow lockProduct(@Param("id") long id);

    @Insert("INSERT INTO products(category_id,name,cover_image_url,description,sort_order,status,created_at,updated_at) VALUES(#{input.categoryId},#{input.name},#{input.coverImageUrl},#{input.description},#{input.sortOrder},'draft',#{now},#{now})")
    int insertProduct(@Param("input") ProductCreate input, @Param("now") Instant now);

    @Update("UPDATE products SET category_id=#{input.categoryId},name=#{input.name},cover_image_url=#{input.coverImageUrl},description=#{input.description},sort_order=#{input.sortOrder},updated_at=#{now} WHERE id=#{id}")
    int updateProduct(@Param("id") long id, @Param("input") ProductUpdate input, @Param("now") Instant now);

    @Update("UPDATE products SET status=#{status},updated_at=#{now} WHERE id=#{id}")
    int setProductStatus(@Param("id") long id, @Param("status") String status, @Param("now") Instant now);

    @Select("SELECT " + VARIANT_COLUMNS + " FROM product_variants WHERE product_id=#{productId} ORDER BY id")
    List<VariantRow> variants(@Param("productId") long productId);

    @Select("SELECT " + VARIANT_COLUMNS + " FROM product_variants WHERE product_id=#{productId} ORDER BY id FOR UPDATE")
    List<VariantRow> lockVariants(@Param("productId") long productId);

    @Select("SELECT " + VARIANT_COLUMNS + " FROM product_variants WHERE id=#{id}")
    VariantRow variant(@Param("id") long id);

    @Insert("INSERT INTO product_variants(product_id,name,price_cents,group_price_cents,enabled,on_hand_quantity,reserved_quantity,created_at,updated_at) VALUES(#{productId},#{input.name},#{input.priceCents},#{input.groupPriceCents},#{input.enabled},0,0,#{now},#{now})")
    int insertVariant(@Param("productId") long productId, @Param("input") VariantCreate input, @Param("now") Instant now);

    @Update("UPDATE product_variants SET name=#{input.name},price_cents=#{input.priceCents},group_price_cents=#{input.groupPriceCents},updated_at=#{now} WHERE id=#{id}")
    int updateVariant(@Param("id") long id, @Param("input") VariantUpdate input, @Param("now") Instant now);

    @Update("UPDATE product_variants SET enabled=#{enabled},updated_at=#{now} WHERE id=#{id}")
    int setVariantEnabled(@Param("id") long id, @Param("enabled") boolean enabled, @Param("now") Instant now);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();
}
