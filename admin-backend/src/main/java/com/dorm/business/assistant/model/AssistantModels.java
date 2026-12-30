package com.dorm.business.assistant.model;

import java.util.List;

public final class AssistantModels {
    private AssistantModels() {}
    public record PreferredVariant(String variantId, String reason) {}
    public record BuildInput(String mode, Integer budgetCents, String budgetBasis, List<PreferredVariant> preferredVariants) {}
    public record BaseCartItem(String variantId, int quantity, boolean selected) {}
    public record Item(String productId, String variantId, String productName, String variantName,
            String coverImageUrl, int quantity, int unitPriceCents, int lineAmountCents,
            int availableQuantity, String reason) {}
    public record Recommendation(String mode, Integer budgetCents, String budgetBasis, List<Item> items,
            List<BaseCartItem> baseCartItems, int baseItemsAmountCents, int addedItemsAmountCents,
            int estimatedItemsAmountCents, int estimatedDeliveryFeeCents, int estimatedTotalCents,
            Integer freeDeliveryThresholdCents, Integer remainingForFreeDeliveryCents) {}
    public record BuildResult(String replyType, String text, Recommendation recommendation) {}
}
