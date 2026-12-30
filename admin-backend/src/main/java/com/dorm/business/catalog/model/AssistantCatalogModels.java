package com.dorm.business.catalog.model;

import java.util.List;

/** Public catalog facts for read-only shopping assistance. */
public final class AssistantCatalogModels {
    private AssistantCatalogModels() {}

    public record SearchInput(String keyword, String categoryId, Integer maxUnitPriceCents,
            List<String> excludedKeywords, List<String> excludedVariantIds) {}
    public record CandidateVariant(String productId, String variantId, String productName,
            String variantName, String description, boolean descriptionTruncated,
            int priceCents, int availableQuantity) {}
    public record SearchResult(List<CandidateVariant> items, boolean hasMore) {}
    // Cover and full description stay in Java; the HTTP tool projection omits the cover.
    public record VariantFact(String variantId, String availability, String productId,
            String productName, String variantName, String description, String coverImageUrl,
            Integer priceCents, int availableQuantity) {}
    public record VariantRow(long id, long productId, String productName, String variantName,
            String description, String coverImageUrl, int priceCents, int availableQuantity,
            boolean enabled, String productStatus, boolean categoryEnabled) {}
}
