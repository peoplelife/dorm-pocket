package com.dorm.business.order.model;


public record VariantPricingRow(
        long id,
        String productName,
        String variantName,
        String coverImageUrl,
        int priceCents,
        Integer groupPriceCents,
        boolean enabled,
        String productStatus,
        boolean categoryEnabled,
        int onHandQuantity,
        int reservedQuantity) {}
