package com.dormpocket.modules.catalog.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AdminCatalogDtos {
    private AdminCatalogDtos() {}

    public record AdminCategory(
            @Schema(title = "分类 ID", description = "十进制字符串") String id,
            @Schema(title = "分类名称") String name,
            @Schema(title = "分类图标", description = "白名单域名的 HTTPS 图片地址；未配置时为 null", nullable = true) String iconUrl,
            @Schema(title = "展示排序", description = "数值越小越靠前") int sortOrder,
            @Schema(title = "是否启用") boolean isActive) {}

    public record CategoryInput(
            @Schema(title = "分类名称") @NotBlank @Size(max = 64) String name,
            @Schema(title = "分类图标", description = "可选，白名单域名的 HTTPS 图片地址，最多 2048 字符", nullable = true) @Size(max = 2048) String iconUrl,
            @Schema(title = "展示排序") @NotNull Integer sortOrder,
            @Schema(title = "是否启用") @NotNull Boolean isActive) {}

    public static class CategoryPatch {
        @Schema(title = "分类名称") @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 64)
        public String name;
        @Schema(title = "展示排序") @JsonSetter(nulls = Nulls.FAIL)
        public Integer sortOrder;
        @Schema(title = "是否启用") @JsonSetter(nulls = Nulls.FAIL)
        public Boolean isActive;
        @Schema(title = "分类图标", description = "白名单域名的 HTTPS 图片地址；不传保留原值，传 null 清空，最多 2048 字符", nullable = true)
        @Size(max = 2048)
        private String iconUrl;
        private boolean iconSupplied;
        public String getIconUrl() { return iconUrl; }
        @JsonSetter("iconUrl")
        public void setIconUrl(String value) { iconUrl = value; iconSupplied = true; }
        public boolean iconWasSupplied() { return iconSupplied; }
    }

    public record AdminProduct(
            @Schema(title = "商品 ID", description = "十进制字符串") String id,
            @Schema(title = "分类 ID", description = "十进制字符串") String categoryId,
            @Schema(title = "商品名称") String name,
            @Schema(title = "商品描述", nullable = true) String description,
            @Schema(title = "商品主图", description = "白名单域名的 HTTPS URL", nullable = true) String coverImageUrl,
            @Schema(title = "商品状态", allowableValues = {"draft", "active", "inactive"}) String status,
            @Schema(title = "展示排序") int sortOrder,
            @Schema(title = "创建时间", description = "UTC 时间") Instant createdAt,
            @Schema(title = "更新时间", description = "UTC 时间") Instant updatedAt) {}

    public record AdminProductDetail(
            @Schema(title = "商品 ID", description = "十进制字符串") String id,
            @Schema(title = "分类 ID", description = "十进制字符串") String categoryId,
            @Schema(title = "商品名称") String name,
            @Schema(title = "商品描述", nullable = true) String description,
            @Schema(title = "商品主图", nullable = true) String coverImageUrl,
            @Schema(title = "商品状态", allowableValues = {"draft", "active", "inactive"}) String status,
            @Schema(title = "展示排序") int sortOrder,
            @Schema(title = "创建时间", description = "UTC 时间") Instant createdAt,
            @Schema(title = "更新时间", description = "UTC 时间") Instant updatedAt,
            @Schema(title = "商品规格列表", description = "包括已停用规格") List<AdminSku> skus) {}

    public record ProductInput(
            @Schema(title = "分类 ID", description = "十进制字符串") @NotBlank @Size(max = 19) String categoryId,
            @Schema(title = "商品名称") @NotBlank @Size(max = 160) String name,
            @Schema(title = "商品描述", nullable = true) @Size(max = 16000) String description,
            @Schema(title = "商品主图", description = "白名单域名的 HTTPS URL", nullable = true) @Size(max = 2048) String coverImageUrl,
            @Schema(title = "展示排序") @NotNull Integer sortOrder) {}

    public static class ProductPatch {
        @Schema(title = "分类 ID", description = "十进制字符串") @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 19)
        public String categoryId;
        @Schema(title = "商品名称") @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 160)
        public String name;
        @Schema(title = "展示排序") @JsonSetter(nulls = Nulls.FAIL)
        public Integer sortOrder;
        @Schema(title = "商品状态", allowableValues = {"draft", "active", "inactive"})
        @JsonSetter(nulls = Nulls.FAIL) @Pattern(regexp = "draft|active|inactive")
        public String status;
        @Schema(title = "商品描述", description = "传 null 清除描述", nullable = true) @Size(max = 16000)
        private String description;
        @Schema(title = "商品主图", description = "传 null 清除主图；上架商品必须有主图", nullable = true) @Size(max = 2048)
        private String coverImageUrl;
        private boolean descriptionSupplied;
        private boolean coverSupplied;
        public String getDescription() { return description; }
        public String getCoverImageUrl() { return coverImageUrl; }
        @JsonSetter("description")
        public void setDescription(String value) { description = value; descriptionSupplied = true; }
        @JsonSetter("coverImageUrl")
        public void setCoverImageUrl(String value) { coverImageUrl = value; coverSupplied = true; }
        public boolean descriptionWasSupplied() { return descriptionSupplied; }
        public boolean coverWasSupplied() { return coverSupplied; }
    }

    public record AdminSku(
            @Schema(title = "规格 ID", description = "十进制字符串") String id,
            @Schema(title = "商品 ID", description = "十进制字符串") String productId,
            @Schema(title = "规格编码", description = "系统内唯一") String skuCode,
            @Schema(title = "规格名称") String specName,
            @Schema(title = "单买价", description = "单位为分") int priceCents,
            @Schema(title = "拼单价", description = "单位为分；未配置时为 null", nullable = true) Integer groupPriceCents,
            @Schema(title = "规格状态", allowableValues = {"active", "inactive"}) String status,
            @Schema(title = "实际库存") int stockOnHand,
            @Schema(title = "占用库存") int stockReserved,
            @Schema(title = "规格可售状态", allowableValues = {"available", "sold_out", "unavailable"}) String availability) {}

    public record SkuInput(
            @Schema(title = "规格编码", description = "系统内唯一") @NotBlank @Size(max = 64) String skuCode,
            @Schema(title = "规格名称") @NotBlank @Size(max = 120) String specName,
            @Schema(title = "单买价", description = "非负整数，单位为分") @NotNull @PositiveOrZero Integer priceCents,
            @Schema(title = "拼单价", description = "非负整数，单位为分，不高于单买价", nullable = true) @PositiveOrZero Integer groupPriceCents,
            @Schema(title = "规格状态", allowableValues = {"active", "inactive"}) @NotNull @Pattern(regexp = "active|inactive") String status) {}

    public static class SkuPatch {
        @Schema(title = "规格名称") @JsonSetter(nulls = Nulls.FAIL) @Size(min = 1, max = 120)
        public String specName;
        @Schema(title = "单买价", description = "单位为分") @JsonSetter(nulls = Nulls.FAIL) @PositiveOrZero
        public Integer priceCents;
        @Schema(title = "规格状态", allowableValues = {"active", "inactive"}) @JsonSetter(nulls = Nulls.FAIL) @Pattern(regexp = "active|inactive")
        public String status;
        @Schema(title = "拼单价", description = "单位为分；传 null 取消拼单价", nullable = true) @PositiveOrZero
        private Integer groupPriceCents;
        private boolean groupPriceSupplied;
        public Integer getGroupPriceCents() { return groupPriceCents; }
        @JsonSetter("groupPriceCents")
        public void setGroupPriceCents(Integer value) { groupPriceCents = value; groupPriceSupplied = true; }
        public boolean groupPriceWasSupplied() { return groupPriceSupplied; }
    }
}
