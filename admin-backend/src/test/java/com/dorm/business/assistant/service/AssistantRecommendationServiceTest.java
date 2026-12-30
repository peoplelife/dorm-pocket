package com.dorm.business.assistant.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.assistant.model.AssistantModels.*;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.model.AssistantCatalogModels.VariantFact;
import com.dorm.business.catalog.service.AssistantCatalogService;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.service.ShopService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;

class AssistantRecommendationServiceTest {
    private final AssistantCatalogService catalog = mock(AssistantCatalogService.class);
    private final CartService cart = mock(CartService.class);
    private final ShopService shop = mock(ShopService.class);
    private final AssistantRecommendationService service = new AssistantRecommendationService(catalog, shop, cart);

    @BeforeEach void setup() {
        rules(200, 1000);
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of()));
        when(catalog.facts(List.of("12"))).thenReturn(List.of(fact("12", 300, 20)));
    }

    @Test void usesConcreteVariantAndOrdinaryPriceWithoutSpendingTheBudget() {
        var result = build("recommend", 900, "items");
        assertThat(result.replyType()).isEqualTo("recommendation");
        var r = result.recommendation();
        assertThat(r.items()).singleElement().satisfies(item -> {
            assertThat(item.variantId()).isEqualTo("12");
            assertThat(item.quantity()).isEqualTo(1);
            assertThat(item.unitPriceCents()).isEqualTo(300);
        });
        assertThat(r.estimatedTotalCents()).isEqualTo(500);
        verifyNoInteractions(cart);
    }

    @Test void topUpOnlyCountsSelectedItemsAndPreservesCompleteBase() {
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("1", 2, 200, true, 10), item("2", 1, 800, false, 10))));
        var result = build("top_up", 600, "additional_items");
        assertThat(result.replyType()).isEqualTo("recommendation");
        var r = result.recommendation();
        assertThat(r.baseItemsAmountCents()).isEqualTo(400);
        assertThat(r.baseCartItems()).hasSize(2);
        assertThat(r.addedItemsAmountCents()).isEqualTo(600);
        assertThat(r.estimatedDeliveryFeeCents()).isZero();
        assertThat(r.items().getFirst().quantity()).isEqualTo(2);
        verify(cart).list(7);
    }

    @Test void enforcesAllThreeBudgetBases() {
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("1", 2, 200, true, 10))));
        assertThat(build("top_up", 600, "additional_items").replyType()).isEqualTo("recommendation");
        assertThat(build("top_up", 600, "items").replyType()).isEqualTo("no_match");
        assertThat(build("recommend", 400, "estimated_total").replyType()).isEqualTo("no_match");
        assertThat(build("recommend", 500, "estimated_total").replyType()).isEqualTo("recommendation");
    }

    @Test void nullZeroAndReachedThresholdDoNotForceExtraPurchases() {
        rules(200, null);
        assertThat(build("top_up", 600, "additional_items").replyType()).isEqualTo("information");
        rules(200, 0);
        assertThat(build("top_up", 600, "additional_items").replyType()).isEqualTo("information");
        rules(200, 1000);
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("1", 5, 200, true, 10))));
        assertThat(build("top_up", 600, "additional_items").replyType()).isEqualTo("information");
    }

    @Test void rejectsInvalidSelectedBaseAndDoesNotRecommendUnselectedExistingVariant() {
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("1", 2, 200, true, 1))));
        assertThat(build("top_up", null, null).replyType()).isEqualTo("information");
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("12", 1, 300, false, 20))));
        assertThat(build("top_up", 1000, "additional_items").replyType()).isEqualTo("no_match");
    }

    @Test void considersAccumulatedNinetyNineLimitAndStock() {
        rules(200, 30000);
        when(catalog.facts(List.of("12"))).thenReturn(List.of(fact("12", 300, 120)));
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(List.of(item("12", 98, 300, true, 120))));
        assertThat(build("top_up", null, null).replyType()).isEqualTo("no_match");
        rules(200, 29700);
        assertThat(build("top_up", null, null).recommendation().items().getFirst().quantity()).isEqualTo(1);
    }

    @Test void overflowAndEmptyCandidatesProduceNoInventedRecommendation() {
        rules(200, null);
        when(catalog.facts(List.of("12"))).thenReturn(List.of(fact("12", Integer.MAX_VALUE, 2)));
        assertThat(build("recommend", null, null).replyType()).isEqualTo("no_match");
        assertThat(service.build(7, new BuildInput("recommend", null, null, List.of())).replyType()).isEqualTo("no_match");
    }

    @Test void canReachThresholdWithinTotalBudgetEvenWhenSmallerCombinationCostsMoreWithDelivery() {
        rules(500, 600);
        var result=build("recommend",600,"estimated_total");
        assertThat(result.replyType()).isEqualTo("recommendation");
        assertThat(result.recommendation().items().getFirst().quantity()).isEqualTo(2);
        assertThat(result.recommendation().estimatedTotalCents()).isEqualTo(600);
    }

    @Test void combinesDifferentVariantsAndRespectsCartKindCapacity() {
        rules(200,700);
        when(catalog.facts(List.of("12","13"))).thenReturn(List.of(fact("12",400,1),fact("13",300,1)));
        var input=new BuildInput("top_up",700,"additional_items",List.of(new PreferredVariant("12","海盐"),new PreferredVariant("13","小包")));
        var result=service.build(7,input);
        assertThat(result.recommendation().items()).hasSize(2);
        assertThat(result.recommendation().addedItemsAmountCents()).isEqualTo(700);
        var full=java.util.stream.IntStream.range(100,200).mapToObj(i -> item(Integer.toString(i),1,0,true,1)).toList();
        when(cart.list(7)).thenReturn(new CartModels.Snapshot(full));
        assertThat(service.build(7,input).replyType()).isEqualTo("no_match");
    }

    private BuildResult build(String mode, Integer budget, String basis) {
        return service.build(7, new BuildInput(mode, budget, basis, List.of(new PreferredVariant("12", "海盐口味"))));
    }
    private void rules(int fee, Integer threshold) {
        when(shop.settings()).thenReturn(new ShopSettings(1, "店", fee, threshold, 1, 2, 15, 2, 10, 30, "", "", "", ""));
    }
    private static VariantFact fact(String id, int price, int stock) {
        return new VariantFact(id, "available", "5", "薯片", "海盐味", "公开资料", "cover", price, stock);
    }
    private static CartModels.Item item(String id, int quantity, int price, boolean selected, int stock) {
        return new CartModels.Item(id, "5", "商品", "规格", "cover", price, 1, stock, "available", quantity, selected);
    }
}
