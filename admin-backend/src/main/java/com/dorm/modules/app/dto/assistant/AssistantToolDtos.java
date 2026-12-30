package com.dorm.modules.app.dto.assistant;

import com.dorm.modules.app.web.AppInput;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Private, named tool contracts; runtime identity is never a tool argument. */
public final class AssistantToolDtos {
    private AssistantToolDtos() {}
    public record EmptyInput() implements AppInput {}
    public record SearchInput(
            @Schema(description = "搜索词，最多80字符", nullable = true) String keyword,
            @Schema(description = "分类ID", nullable = true) String categoryId,
            @Schema(description = "普通单价上限，整数分", nullable = true) Integer maxUnitPriceCents,
            @Schema(description = "排除词，缺省为空") List<String> excludedKeywords,
            @Schema(description = "排除规格ID，缺省为空") List<String> excludedVariantIds) implements AppInput {}
    public record VariantsInput(@Schema(description = "1～100个不同规格ID") @JsonProperty(required = true) List<String> variantIds) implements AppInput {}
    public record PreferredVariant(@Schema(description = "已查询规格ID") @JsonProperty(required = true) String variantId,
            @Schema(description = "简短理由，1～200字符") @JsonProperty(required = true) String reason) implements AppInput {}
    public record BuildInput(@Schema(description = "recommend/top_up") @JsonProperty(required = true) String mode,
            @Schema(description = "预算整数分", nullable = true) @JsonProperty(required = true) Integer budgetCents,
            @Schema(description = "items/additional_items/estimated_total", nullable = true) @JsonProperty(required = true) String budgetBasis,
            @Schema(description = "按偏好排序，0～12个不同规格") @JsonProperty(required = true) List<PreferredVariant> preferredVariants) implements AppInput {}
    public record Category(@Schema(description = "分类ID") String id, @Schema(description = "分类名") String name) {}
    public record Categories(@Schema(description = "可见分类") List<Category> items) {}
    public record CandidateVariant(@Schema(description = "商品ID") String productId, @Schema(description = "规格ID") String variantId,
            @Schema(description = "商品名") String productName, @Schema(description = "规格名") String variantName,
            @Schema(description = "公开描述，最多500字符") String description, @Schema(description = "描述是否截断") boolean descriptionTruncated,
            @Schema(description = "普通价，整数分") int priceCents, @Schema(description = "可售量") int availableQuantity) {}
    public record SearchResult(@Schema(description = "最多24个具体规格") List<CandidateVariant> items,
            @Schema(description = "本次结果是否被截断") boolean hasMore) {}
    public record VariantFact(@Schema(description = "规格ID") String variantId,
            @Schema(description = "available/sold_out/unavailable/not_found") String availability,
            @Schema(description = "公开商品ID，不可公开为null", nullable = true) String productId,
            @Schema(description = "公开商品名，不可公开为null", nullable = true) String productName,
            @Schema(description = "公开规格名，不可公开为null", nullable = true) String variantName,
            @Schema(description = "完整公开描述，不可公开为null", nullable = true) String description,
            @Schema(description = "普通单价，不可公开为null", nullable = true) Integer priceCents,
            @Schema(description = "可售量，不可公开为0") int availableQuantity) {}
    public record VariantsResult(@Schema(description = "按请求顺序的规格状态") List<VariantFact> items) {}
    public record ShopRules(@Schema(description = "配送费，整数分") int deliveryFeeCents,
            @Schema(description = "免配送门槛，null未启用", nullable = true) Integer freeDeliveryThresholdCents) {}
    public record CartFactItem(@Schema(description = "规格ID") String variantId,
            @Schema(description = "已保存数量") int quantity, @Schema(description = "勾选状态") boolean selected,
            @Schema(description = "available/sold_out/unavailable/not_found") String availability,
            @Schema(description = "当前普通价，不可公开为null", nullable = true) Integer priceCents,
            @Schema(description = "当前可售量") int availableQuantity) {}
    public record CartFact(@Schema(description = "完整本人购物袋") List<CartFactItem> items) {}
    public record BuildResult(@Schema(description = "recommendation/information/no_match") String replyType,
            @Schema(description = "核算结果说明") String text,
            @Schema(description = "仅推荐时有值", nullable = true) AppAssistantDtos.Recommendation recommendation) {}
}
