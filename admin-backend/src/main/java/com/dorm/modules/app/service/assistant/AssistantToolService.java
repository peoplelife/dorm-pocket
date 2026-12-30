package com.dorm.modules.app.service.assistant;

import com.dorm.business.assistant.model.AssistantModels;
import com.dorm.business.assistant.service.AssistantRecommendationService;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.model.AssistantCatalogModels;
import com.dorm.business.catalog.service.*;
import com.dorm.business.error.*;
import com.dorm.business.shop.service.ShopService;
import com.dorm.modules.app.converter.assistant.AssistantConverter;
import com.dorm.modules.app.dto.assistant.AssistantToolDtos.*;
import com.dorm.modules.app.security.AssistantPrincipal;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.cfg.*;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

/** Whitelist dispatch with strict per-tool input models. */
@Service
public class AssistantToolService {
    private final CatalogService catalog;
    private final AssistantCatalogService candidates;
    private final ShopService shop;
    private final CartService cart;
    private final AssistantRecommendationService recommendations;
    private final ObjectMapper json;
    public AssistantToolService(CatalogService catalog, AssistantCatalogService candidates, ShopService shop,
            CartService cart, AssistantRecommendationService recommendations, ObjectMapper json) {
        this.catalog=catalog; this.candidates=candidates; this.shop=shop; this.cart=cart; this.recommendations=recommendations;
        this.json=json.copy().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES).disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
        for (var shape:List.of(CoercionInputShape.Integer,CoercionInputShape.Float,CoercionInputShape.Boolean))
            this.json.coercionConfigFor(LogicalType.Textual).setCoercion(shape,CoercionAction.Fail);
        this.json.coercionConfigFor(LogicalType.Integer).setCoercion(CoercionInputShape.String,CoercionAction.Fail);
    }
    @Transactional(readOnly = true, timeout = 2)
    public Object execute(String tool,JsonNode body,AssistantPrincipal principal) {
        if(!principal.deadline().isAfter(Instant.now())) throw new BusinessException(BusinessFailure.DEPENDENCY_UNAVAILABLE,"助手回复超时，请稍后再试");
        if(body==null || !body.isObject()) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        Object result=switch(tool) {
            case "list_categories" -> {
                read(body,EmptyInput.class);
                yield new Categories(catalog.categories().stream().map(c -> new Category(c.id(),c.name())).toList());
            }
            case "search_variants" -> {
                var input=read(body,SearchInput.class);
                var found=candidates.search(new AssistantCatalogModels.SearchInput(input.keyword(),input.categoryId(),input.maxUnitPriceCents(),input.excludedKeywords(),input.excludedVariantIds()));
                yield new SearchResult(found.items().stream().map(v -> new CandidateVariant(v.productId(),v.variantId(),v.productName(),v.variantName(),v.description(),v.descriptionTruncated(),v.priceCents(),v.availableQuantity())).toList(),found.hasMore());
            }
            case "get_variants" -> {
                var input=read(body,VariantsInput.class);
                yield new VariantsResult(candidates.facts(input.variantIds()).stream().map(v -> new VariantFact(v.variantId(),v.availability(),v.productId(),v.productName(),v.variantName(),
                        v.description(),v.priceCents(),v.availableQuantity())).toList());
            }
            case "get_shop_rules" -> {
                read(body,EmptyInput.class);
                var settings=shop.settings();
                yield new ShopRules(settings.deliveryFeeCents(),settings.freeDeliveryThresholdCents());
            }
            case "get_current_cart" -> {
                read(body,EmptyInput.class);
                yield new CartFact(cart.list(principal.customerId()).items().stream().map(i -> new CartFactItem(i.variantId(),i.quantity(),i.selected(),i.availability(),i.priceCents(),i.availableQuantity())).toList());
            }
            case "build_recommendation" -> {
                var input=read(body,BuildInput.class);
                var preferences=input.preferredVariants()==null?null:input.preferredVariants().stream()
                        .map(v -> v==null?null:new AssistantModels.PreferredVariant(v.variantId(),v.reason())).toList();
                var built=recommendations.build(principal.customerId(),new AssistantModels.BuildInput(input.mode(),input.budgetCents(),input.budgetBasis(),preferences));
                yield new BuildResult(built.replyType(),built.text(),AssistantConverter.recommendation(built.recommendation()));
            }
            default -> throw BusinessException.of(BusinessFailure.NOT_FOUND);
        };
        if(!principal.deadline().isAfter(Instant.now())) throw new BusinessException(BusinessFailure.DEPENDENCY_UNAVAILABLE,"助手回复超时，请稍后再试");
        return result;
    }
    private <T> T read(JsonNode node,Class<T> type) {
        try { return json.treeToValue(node,type); }
        catch(Exception e) { throw BusinessException.of(BusinessFailure.INVALID_INPUT); }
    }
}
