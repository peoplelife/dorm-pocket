package com.dorm.business.catalog.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface CatalogAssetReferenceMapper {
    @Select("SELECT CASE WHEN EXISTS(SELECT 1 FROM categories WHERE icon_url=#{url}) "
            + "OR EXISTS(SELECT 1 FROM products WHERE cover_image_url=#{url}) "
            + "OR EXISTS(SELECT 1 FROM order_items WHERE cover_image_url=#{url}) THEN 1 ELSE 0 END")
    boolean referenced(@Param("url") String url);

    @Select("SELECT icon_url FROM categories WHERE icon_url IS NOT NULL "
            + "UNION SELECT cover_image_url FROM products WHERE cover_image_url IS NOT NULL "
            + "UNION SELECT cover_image_url FROM order_items WHERE cover_image_url IS NOT NULL")
    List<String> referencedUrls();
}
