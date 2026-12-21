package com.dorm.modules.app.dto.catalog;

import com.dorm.modules.app.web.AppInput;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AppCatalogDtos {
    private AppCatalogDtos() {}

    public enum SortBy {
        DEFAULT("default"),
        SALES("sales"),
        GROUP_PRICE("group_price");

        private final String value;

        SortBy(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }
    }

    @Schema(name = "AppCategory")
    public record Category(
            @Schema(description = "分类ID，十进制字符串") String id,
            @Schema(description = "分类名称") String name,
            @Schema(description = "分类图标URL，可空", nullable = true) String iconUrl) {}

    @Schema(name = "AppProductVariant")
    public record Variant(
            @Schema(description = "规格ID") String id,
            @Schema(description = "规格名称") String name,
            @Schema(description = "单买价，整数分") int priceCents,
            @Schema(description = "拼单价，整数分，可空", nullable = true) Integer groupPriceCents,
            @Schema(description = "实存减占用的可售数量") int availableQuantity,
            @Schema(description = "available或sold_out") String availability) {}

    @Schema(name = "AppProductSummary")
    public record ProductSummary(
            @Schema(description = "商品ID") String id,
            @Schema(description = "分类ID") String categoryId,
            @Schema(description = "商品名") String name,
            @Schema(description = "商品主图URL") String coverImageUrl,
            @Schema(description = "ID最小的启用规格，不因售罄切换") Variant defaultVariant) {}

    @Schema(name = "AppProductPage")
    public record ProductPage(
            @Schema(description = "本页商品") List<ProductSummary> items,
            @Schema(description = "页码，从1开始") int page,
            @Schema(description = "每页条数") int pageSize,
            @Schema(description = "过滤后的商品总数") long total) {}

    @Schema(name = "AppProductDetail")
    public record ProductDetail(
            @Schema(description = "商品ID") String id,
            @Schema(description = "分类ID") String categoryId,
            @Schema(description = "商品名称") String name,
            @Schema(description = "纯文本描述，可空", nullable = true) String description,
            @Schema(description = "主图URL") String coverImageUrl,
            @Schema(description = "首个启用规格ID") String defaultVariantId,
            @Schema(description = "按ID升序排列的全部启用规格") List<Variant> variants) {}

    @Schema(name = "AppVariantBatchRequest")
    public record BatchRequest(
            @Schema(
                            description = "1至100个不同规格ID，返回顺序与输入相同",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    @NotNull
                    @Size(min = 1, max = 100)
                    List<@NotNull String> variantIds)
            implements AppInput {}

    @Schema(name = "AppVariantStatus")
    public record VariantStatus(
            @Schema(description = "请求的规格ID") String variantId,
            @Schema(description = "可公开商品ID，不可用时null", nullable = true) String productId,
            @Schema(description = "可公开商品名，不可用时null", nullable = true) String productName,
            @Schema(description = "可公开规格名，不可用时null", nullable = true) String variantName,
            @Schema(description = "可公开商品主图，不可用时null", nullable = true) String coverImageUrl,
            @Schema(description = "单买价，整数分，不可用时null", nullable = true) Integer priceCents,
            @Schema(description = "拼单价，整数分，可空", nullable = true) Integer groupPriceCents,
            @Schema(description = "可售数量；不可用时0") int availableQuantity,
            @Schema(description = "available/sold_out/unavailable/not_found")
                    String availability) {}
}
