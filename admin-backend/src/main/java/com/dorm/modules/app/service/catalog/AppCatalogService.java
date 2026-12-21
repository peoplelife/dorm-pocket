package com.dorm.modules.app.service.catalog;

import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.modules.app.dto.catalog.AppCatalogDtos;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AppCatalogService {
    private final CatalogService service;

    public AppCatalogService(CatalogService service) {
        this.service = service;
    }

    public List<AppCatalogDtos.Category> categories() {
        return service.categories().stream().map(AppCatalogService::toCategory).toList();
    }

    public AppCatalogDtos.ProductPage products(
            String categoryId,
            String keyword,
            AppCatalogDtos.SortBy sortBy,
            int page,
            int pageSize) {
        return toProductPage(
                service.products(
                        categoryId,
                        keyword,
                        CatalogModels.ProductSort.valueOf(sortBy.name()),
                        page,
                        pageSize));
    }

    public AppCatalogDtos.ProductDetail detail(long productId) {
        return toProductDetail(service.detail(productId));
    }

    public List<AppCatalogDtos.VariantStatus> batch(AppCatalogDtos.BatchRequest input) {
        return service.batch(toDomain(input)).stream()
                .map(AppCatalogService::toVariantStatus)
                .toList();
    }

    private static AppCatalogDtos.Category toCategory(CatalogModels.Category value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.Category(value.id(), value.name(), value.iconUrl());
    }

    private static AppCatalogDtos.Variant toVariant(CatalogModels.Variant value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.Variant(
                value.id(),
                value.name(),
                value.priceCents(),
                value.groupPriceCents(),
                value.availableQuantity(),
                value.availability());
    }

    private static AppCatalogDtos.ProductSummary toProductSummary(
            CatalogModels.ProductSummary value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.ProductSummary(
                value.id(),
                value.categoryId(),
                value.name(),
                value.coverImageUrl(),
                toVariant(value.defaultVariant()));
    }

    private static AppCatalogDtos.ProductPage toProductPage(CatalogModels.ProductPage value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.ProductPage(
                value.items().stream().map(AppCatalogService::toProductSummary).toList(),
                value.page(),
                value.pageSize(),
                value.total());
    }

    private static AppCatalogDtos.ProductDetail toProductDetail(CatalogModels.ProductDetail value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.ProductDetail(
                value.id(),
                value.categoryId(),
                value.name(),
                value.description(),
                value.coverImageUrl(),
                value.defaultVariantId(),
                value.variants().stream().map(AppCatalogService::toVariant).toList());
    }

    private static CatalogModels.BatchRequest toDomain(AppCatalogDtos.BatchRequest input) {
        return new CatalogModels.BatchRequest(input.variantIds());
    }

    private static AppCatalogDtos.VariantStatus toVariantStatus(CatalogModels.VariantStatus value) {
        if (value == null) {
            return null;
        }
        return new AppCatalogDtos.VariantStatus(
                value.variantId(),
                value.productId(),
                value.productName(),
                value.variantName(),
                value.coverImageUrl(),
                value.priceCents(),
                value.groupPriceCents(),
                value.availableQuantity(),
                value.availability());
    }
}
