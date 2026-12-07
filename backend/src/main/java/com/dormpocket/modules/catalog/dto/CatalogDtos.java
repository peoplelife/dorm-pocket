package com.dormpocket.modules.catalog.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {}

    @Schema(title = "商品分类")
    public record Category(
            @Schema(title = "分类 ID", description = "十进制字符串", example = "10") String id,
            @Schema(title = "分类名称", description = "对用户展示的分类名称", example = "膨化零食") String name,
            @Schema(title = "分类图标", description = "HTTPS 图片地址；未配置时为 null", nullable = true) String iconUrl,
            @Schema(title = "展示排序", description = "数值越小越靠前", example = "10") int sortOrder
    ) {}

    @Schema(title = "商品摘要")
    public record ProductSummary(
            @Schema(title = "商品 ID", description = "十进制字符串", example = "101") String id,
            @Schema(title = "分类 ID", description = "所属分类的十进制字符串 ID", example = "10") String categoryId,
            @Schema(title = "商品名称", description = "对用户展示的商品名称", example = "咔滋原切薯片") String name,
            @Schema(title = "商品主图", description = "HTTPS 主图 URL", example = "https://example.com/snack.png") String coverImageUrl,
            @Schema(title = "单买起价", description = "可购买规格中的最低单买价；售罄时展示已上架规格起价，单位为分", example = "690") int fromPriceCents,
            @Schema(title = "拼单起价", description = "同单买价的规格范围，未配置拼单价时为 null，单位为分", example = "590", nullable = true) Integer fromGroupPriceCents,
            @Schema(title = "商品可售状态", description = "商品整体状态；available 可售；sold_out 售罄；unavailable 不可售", allowableValues = {"available", "sold_out", "unavailable"}) String availability,
            @Schema(title = "默认规格", description = "按 SKU ID 升序的第一个上架规格，含售罄规格；卡片展示名称、价格和加购均使用此规格，不自动切换到其他规格") Sku defaultSku
    ) {}

    @Schema(title = "商品详情")
    public record ProductDetail(
            @Schema(title = "商品 ID", description = "十进制字符串", example = "101") String id,
            @Schema(title = "分类 ID", description = "所属分类的十进制字符串 ID", example = "10") String categoryId,
            @Schema(title = "商品名称", description = "对用户展示的商品名称", example = "咔滋原切薯片") String name,
            @Schema(title = "商品描述", description = "商品说明，可为空", nullable = true) String description,
            @Schema(title = "商品主图", description = "HTTPS 主图 URL", example = "https://example.com/snack.png") String coverImageUrl,
            @Schema(title = "规格列表", description = "上架的 SKU，含售罄规格，按 ID 排序") List<Sku> skus
    ) {}

    @Schema(title = "商品规格")
    public record Sku(
            @Schema(title = "规格 ID", description = "SKU 的十进制字符串 ID", example = "1001") String id,
            @Schema(title = "规格名称", description = "口味、净含量等展示名称", example = "海盐味 · 65g") String specName,
            @Schema(title = "单买价", description = "单位为分", example = "690") int priceCents,
            @Schema(title = "拼单价", description = "单位为分，未配置时为 null", example = "590", nullable = true) Integer groupPriceCents,
            @Schema(title = "规格可售状态", description = "available 可售；sold_out 售罄；unavailable 不可售", allowableValues = {"available", "sold_out", "unavailable"}) String availability
    ) {}
}
