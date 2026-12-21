package com.dorm.business.catalog.model;

import java.time.Instant;
import java.util.List;

/** Catalog management commands and projections shared by entry modules. */
public final class CatalogManagementModels {
    private CatalogManagementModels() {}

    public record Page<T>(List<T> list, int page, int pageSize, long total) {}

    public record CategoryRow(long id, String name, String iconUrl, int sortOrder,
                              boolean enabled, Instant createdAt, Instant updatedAt) {}

    public record CategoryCreate(String name, String iconUrl, int sortOrder, boolean enabled) {}

    public record CategoryUpdate(String name, String iconUrl, int sortOrder, boolean enabled,
                                 Instant expectedUpdatedAt) {}

    public record ProductRow(long id, long categoryId, String categoryName, String name,
                             String description, String coverImageUrl, String status,
                             int sortOrder, Instant createdAt, Instant updatedAt) {}

    public record VariantRow(long id, long productId, String name, int priceCents,
                             Integer groupPriceCents, boolean enabled, int onHandQuantity,
                             int reservedQuantity, Instant createdAt, Instant updatedAt) {}

    public record ProductDetail(ProductRow product, String defaultVariantId,
                                List<VariantRow> variants, List<String> allowedActions) {}

    public record ProductCreate(long categoryId, String name, String coverImageUrl,
                                String description, int sortOrder, List<VariantCreate> variants) {}

    public record ProductUpdate(long categoryId, String name, String coverImageUrl,
                                String description, int sortOrder, Instant expectedUpdatedAt) {}

    public record VariantCreate(String name, int priceCents, Integer groupPriceCents,
                                boolean enabled) {}

    public record VariantUpdate(String name, int priceCents, Integer groupPriceCents,
                                Instant expectedUpdatedAt) {}
}
