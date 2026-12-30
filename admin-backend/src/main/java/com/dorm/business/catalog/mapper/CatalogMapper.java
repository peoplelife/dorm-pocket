package com.dorm.business.catalog.mapper;

import com.dorm.business.catalog.model.CatalogModels.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CatalogMapper {
    String VISIBLE =
            " FROM products p JOIN categories c ON c.id=p.category_id ";
    String FILTER =
            " WHERE p.status='active' AND c.enabled=1 AND EXISTS(SELECT 1 FROM product_variants v WHERE v.product_id=p.id AND v.enabled=1) "
                    + "<if test='categoryId!=null'> AND p.category_id=#{categoryId}</if>"
                    + "<if test='keyword!=null'> AND (LOCATE(#{keyword},p.name)>0 OR EXISTS(SELECT 1 FROM product_variants search_variant WHERE search_variant.product_id=p.id AND search_variant.enabled=1 AND LOCATE(#{keyword},search_variant.name)>0))</if>";
    String SALES_JOIN =
            "LEFT JOIN (SELECT sold_variant.product_id,SUM(oi.quantity) total_quantity "
                    + "FROM orders o "
                    + "JOIN payments payment ON payment.id=o.accepted_payment_id AND payment.order_id=o.id AND payment.status='succeeded' "
                    + "JOIN order_items oi ON oi.order_id=o.id "
                    + "JOIN product_variants sold_variant ON sold_variant.id=oi.variant_id "
                    + "LEFT JOIN (SELECT rr.payment_id,SUM(rt.amount_cents) refunded_amount_cents "
                    + "FROM refund_requests rr JOIN refund_transactions rt ON rt.refund_request_id=rr.id AND rt.status='succeeded' "
                    + "GROUP BY rr.payment_id) refunded ON refunded.payment_id=payment.id "
                    + "WHERE o.lifecycle_status!='closed' "
                    + "AND COALESCE(refunded.refunded_amount_cents,0)!=payment.received_amount_cents "
                    + "GROUP BY sold_variant.product_id) sales ON sales.product_id=p.id ";

    @Select("SELECT id,name,icon_url FROM categories WHERE enabled=1 ORDER BY sort_order,id")
    List<CategoryRow> categories();

    @Select(
            "<script>SELECT p.id,p.category_id,p.name,p.description,p.cover_image_url"
                    + VISIBLE
                    + "<if test='sortBy == \"sales\"'> "
                    + SALES_JOIN
                    + "</if>"
                    + FILTER
                    + " <choose>"
                    + "<when test='sortBy == \"sales\"'>ORDER BY COALESCE(sales.total_quantity,0) DESC,p.sort_order,p.id</when>"
                    + "<when test='sortBy == \"group_price\"'>ORDER BY (SELECT COALESCE(v.group_price_cents,v.price_cents) FROM product_variants v WHERE v.product_id=p.id AND v.enabled=1 ORDER BY v.id LIMIT 1),p.sort_order,p.id</when>"
                    + "<otherwise>ORDER BY p.sort_order,p.id</otherwise>"
                    + "</choose> LIMIT #{limit} OFFSET #{offset}</script>")
    List<ProductRow> products(
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            @Param("sortBy") String sortBy,
            @Param("limit") int limit,
            @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*)" + VISIBLE + FILTER + "</script>")
    long count(@Param("categoryId") Long categoryId, @Param("keyword") String keyword);

    @Select(
            "SELECT p.id,p.category_id,p.name,p.description,p.cover_image_url"
                    + VISIBLE
                    + " WHERE p.status='active' AND c.enabled=1 AND EXISTS(SELECT 1 FROM product_variants v WHERE v.product_id=p.id AND v.enabled=1) AND p.id=#{id}")
    ProductRow product(long id);

    @Select(
            "<script>SELECT v.id,v.product_id,v.name,v.price_cents,v.group_price_cents,v.enabled,v.on_hand_quantity-v.reserved_quantity available_quantity,p.status product_status,c.enabled category_enabled,p.name product_name,p.cover_image_url FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id WHERE v.product_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> AND v.enabled=1 ORDER BY v.id</script>")
    List<VariantRow> variantsForProducts(@Param("ids") List<Long> ids);

    @Select(
            "<script>SELECT v.id,v.product_id,v.name,v.price_cents,v.group_price_cents,v.enabled,v.on_hand_quantity-v.reserved_quantity available_quantity,p.status product_status,c.enabled category_enabled,p.name product_name,p.cover_image_url FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id WHERE v.id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY v.id</script>")
    List<VariantRow> variants(@Param("ids") List<Long> ids);

    String ASSISTANT_COLUMNS = "SELECT v.id,v.product_id,p.name product_name,v.name variant_name,p.description,p.cover_image_url,v.price_cents,v.on_hand_quantity-v.reserved_quantity available_quantity,v.enabled,p.status product_status,c.enabled category_enabled FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id ";

    @Select("<script>" + ASSISTANT_COLUMNS
            + " WHERE v.enabled=1 AND p.status='active' AND c.enabled=1 AND v.on_hand_quantity>v.reserved_quantity"
            + "<if test='categoryId!=null'> AND p.category_id=#{categoryId}</if>"
            + "<if test='keyword!=null'> AND (LOCATE(#{keyword},p.name)>0 OR LOCATE(#{keyword},v.name)>0 OR LOCATE(#{keyword},COALESCE(p.description,''))>0)</if>"
            + "<if test='maxPrice!=null'> AND v.price_cents &lt;= #{maxPrice}</if>"
            + "<foreach collection='excludedKeywords' item='word'> AND LOCATE(#{word},p.name)=0 AND LOCATE(#{word},v.name)=0 AND LOCATE(#{word},COALESCE(p.description,''))=0</foreach>"
            + "<if test='excludedIds.size()>0'> AND v.id NOT IN <foreach collection='excludedIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></if>"
            + " ORDER BY p.sort_order,p.id,v.id LIMIT 25</script>")
    @Options(timeout = 2)
    List<com.dorm.business.catalog.model.AssistantCatalogModels.VariantRow> assistantSearch(
            @Param("categoryId") Long categoryId, @Param("keyword") String keyword,
            @Param("maxPrice") Integer maxPrice, @Param("excludedKeywords") List<String> excludedKeywords,
            @Param("excludedIds") List<Long> excludedIds);

    @Select("<script>" + ASSISTANT_COLUMNS + " WHERE v.id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    @Options(timeout = 2)
    List<com.dorm.business.catalog.model.AssistantCatalogModels.VariantRow> assistantVariants(@Param("ids") List<Long> ids);
}
