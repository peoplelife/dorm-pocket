package com.dorm.modules.app.converter.assistant;

import com.dorm.business.assistant.model.AssistantModels;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;

public final class AssistantConverter {
    private AssistantConverter() {}
    public static AppAssistantDtos.Recommendation recommendation(AssistantModels.Recommendation r) {
        if (r == null) return null;
        return new AppAssistantDtos.Recommendation(r.mode(), r.budgetCents(), r.budgetBasis(),
                r.items().stream().map(i -> new AppAssistantDtos.Item(i.productId(), i.variantId(), i.productName(),
                        i.variantName(), i.coverImageUrl(), i.quantity(), i.unitPriceCents(), i.lineAmountCents(), i.availableQuantity(), i.reason())).toList(),
                r.baseCartItems().stream().map(i -> new AppAssistantDtos.BaseCartItem(i.variantId(), i.quantity(), i.selected())).toList(),
                r.baseItemsAmountCents(), r.addedItemsAmountCents(), r.estimatedItemsAmountCents(), r.estimatedDeliveryFeeCents(),
                r.estimatedTotalCents(), r.freeDeliveryThresholdCents(), r.remainingForFreeDeliveryCents());
    }
}
