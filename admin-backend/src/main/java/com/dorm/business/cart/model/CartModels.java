package com.dorm.business.cart.model;

import java.util.List;

public final class CartModels {
    private CartModels() {}

    public record ItemInput(String variantId, Integer quantity) {}

    public record Item(
            String variantId,
            String productId,
            String productName,
            String variantName,
            String coverImageUrl,
            Integer priceCents,
            Integer groupPriceCents,
            int availableQuantity,
            String availability,
            int quantity,
            boolean selected) {}

    public record Snapshot(List<Item> items) {}
}
