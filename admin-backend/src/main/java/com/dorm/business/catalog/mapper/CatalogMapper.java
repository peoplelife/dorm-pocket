package com.dorm.business.catalog.mapper;

import com.dorm.business.catalog.model.CatalogModels.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CatalogMapper {
    String VISIBLE =
            " FROM products p JOIN categories c ON c.id=p.category_id WHERE p.status='active' AND c.enabled=1 AND EXISTS(SELECT 1 FROM product_variants v WHERE v.product_id=p.id AND v.enabled=1) ";
    String FILTER =
            "<if test='categoryId!=null'> AND p.category_id=#{categoryId}</if><if test='keyword!=null'> AND LOCATE(#{keyword},p.name)>0</if>";

    @Select("SELECT id,name,icon_url FROM categories WHERE enabled=1 ORDER BY sort_order,id")
    List<CategoryRow> categories();

    @Select(
            "<script>SELECT p.id,p.category_id,p.name,p.description,p.cover_image_url"
                    + VISIBLE
                    + FILTER
                    + " ORDER BY p.sort_order,p.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<ProductRow> products(
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("limit") int limit,
            @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*)" + VISIBLE + FILTER + "</script>")
    long count(@Param("categoryId") Long categoryId, @Param("keyword") String keyword);

    @Select(
            "SELECT p.id,p.category_id,p.name,p.description,p.cover_image_url"
                    + VISIBLE
                    + " AND p.id=#{id}")
    ProductRow product(long id);

    @Select(
            "<script>SELECT v.id,v.product_id,v.name,v.price_cents,v.group_price_cents,v.enabled,v.on_hand_quantity-v.reserved_quantity available_quantity,p.status product_status,c.enabled category_enabled,p.name product_name,p.cover_image_url FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id WHERE v.product_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> AND v.enabled=1 ORDER BY v.id</script>")
    List<VariantRow> variantsForProducts(@Param("ids") List<Long> ids);

    @Select(
            "<script>SELECT v.id,v.product_id,v.name,v.price_cents,v.group_price_cents,v.enabled,v.on_hand_quantity-v.reserved_quantity available_quantity,p.status product_status,c.enabled category_enabled,p.name product_name,p.cover_image_url FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id WHERE v.id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY v.id</script>")
    List<VariantRow> variants(@Param("ids") List<Long> ids);
}
