package com.dorm.business.catalog.model;

import java.util.List;

public final class CatalogModels {
    private CatalogModels() {}

    public enum ProductSort {
        DEFAULT("default"),
        SALES("sales"),
        GROUP_PRICE("group_price");

        private final String value;

        ProductSort(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }
    }

    public record Category(String id, String name, String iconUrl) {}

    public record Variant(
            String id,
            String name,
            int priceCents,
            Integer groupPriceCents,
            int availableQuantity,
            String availability) {}

    public record ProductSummary(
            String id,
            String categoryId,
            String name,
            String coverImageUrl,
            Variant defaultVariant) {}

    public record ProductPage(List<ProductSummary> items, int page, int pageSize, long total) {}

    public record ProductDetail(
            String id,
            String categoryId,
            String name,
            String description,
            String coverImageUrl,
            String defaultVariantId,
            List<Variant> variants) {}

    public record BatchRequest(List<String> variantIds) {}

    public record VariantStatus(
            String variantId,
            String productId,
            String productName,
            String variantName,
            String coverImageUrl,
            Integer priceCents,
            Integer groupPriceCents,
            int availableQuantity,
            String availability) {}

    public record CategoryRow(long id, String name, String iconUrl) {}

    public record ProductRow(
            long id, long categoryId, String name, String description, String coverImageUrl) {}

    public record VariantRow(
            long id,
            long productId,
            String name,
            int priceCents,
            Integer groupPriceCents,
            boolean enabled,
            int availableQuantity,
            String productStatus,
            boolean categoryEnabled,
            String productName,
            String coverImageUrl) {}
}
