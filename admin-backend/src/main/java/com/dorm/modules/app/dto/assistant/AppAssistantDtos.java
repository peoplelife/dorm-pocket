package com.dorm.modules.app.dto.assistant;

import com.dorm.modules.app.web.AppInput;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

/** App contract, independent of Python runtime and shared business models. */
public final class AppAssistantDtos {
    private AppAssistantDtos() {}
    @Schema(name = "AppAssistantMessageInput", description = "发送导购消息，不接受客户身份或模型配置")
    public record MessageInput(
            @Schema(description = "已有本人会话UUID；为空创建", nullable = true) String conversationId,
            @Schema(description = "用户文字，去首尾空白后1～500字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank String text) implements AppInput {}

    @Schema(name = "AppAssistantMessage", description = "导购完整回复")
    public record Message(
            @Schema(description = "当前会话UUID") String conversationId,
            @Schema(description = "本条回复UUID") String messageId,
            @Schema(description = "近期上下文缓存到期时间，UTC；不代表历史删除时间") Instant expiresAt,
            @Schema(description = "recommendation/clarification/no_match/information/unsupported") String replyType,
            @Schema(description = "助手纯文本，1～2000字符") String text,
            @Schema(description = "仅推荐回复非空", nullable = true) Recommendation recommendation) {}

    @Schema(name = "AppAssistantConversation", description = "本人长期保存的导购会话")
    public record Conversation(
            @Schema(description = "会话UUID") String conversationId,
            @Schema(description = "首次成功提问前40字") String title,
            @Schema(description = "创建时间，UTC") Instant createdAt,
            @Schema(description = "最近成功回复时间，UTC") Instant updatedAt) {}

    @Schema(name = "AppAssistantConversationPage", description = "本人会话，最近更新优先")
    public record ConversationPage(
            @Schema(description = "本页会话") List<Conversation> items,
            @Schema(description = "页码，从1开始") int page,
            @Schema(description = "每页条数，1～50") int pageSize,
            @Schema(description = "本人会话总数") long total) {}

    @Schema(name = "AppAssistantHistoryMessage", description = "已成功保存的用户提问或助手回复")
    public record HistoryMessage(
            @Schema(description = "消息UUID") String messageId,
            @Schema(description = "user或assistant") String role,
            @Schema(description = "消息完整纯文本") String text,
            @Schema(description = "创建时间，UTC；同轮用户消息先于助手") Instant createdAt,
            @Schema(description = "助手回复类型；用户消息为null", nullable = true) String replyType,
            @Schema(description = "推荐快照；用户和非推荐回复为null", nullable = true) Recommendation recommendation) {}

    @Schema(name = "AppAssistantMessagePage", description = "第1页为最新一页，页内按创建时间及消息UUID正序")
    public record MessagePage(
            @Schema(description = "本人会话UUID") String conversationId,
            @Schema(description = "本页历史消息") List<HistoryMessage> items,
            @Schema(description = "页码，从1开始；第1页最新") int page,
            @Schema(description = "每页条数，1～50") int pageSize,
            @Schema(description = "会话历史消息总数") long total) {}

    @Schema(name = "AppAssistantRecommendation", description = "只读估算；点击加购与下单均需重新核对")
    public record Recommendation(
            @Schema(description = "recommend独立选购或top_up凑单") String mode,
            @Schema(description = "预算，整数分，未指定为null", nullable = true) Integer budgetCents,
            @Schema(description = "items/additional_items/estimated_total，与预算同时为空", nullable = true) String budgetBasis,
            @Schema(description = "本次新增，1～3种不同规格") List<Item> items,
            @Schema(description = "凑单时完整购物袋基数，最多100项；独立推荐为空") List<BaseCartItem> baseCartItems,
            @Schema(description = "原勾选商品金额，整数分") int baseItemsAmountCents,
            @Schema(description = "本次新增商品金额，整数分") int addedItemsAmountCents,
            @Schema(description = "原勾选加新增商品金额，整数分") int estimatedItemsAmountCents,
            @Schema(description = "预计配送费，整数分") int estimatedDeliveryFeeCents,
            @Schema(description = "商品加配送预计合计，整数分") int estimatedTotalCents,
            @Schema(description = "免配送门槛，null未启用、0始终免配送", nullable = true) Integer freeDeliveryThresholdCents,
            @Schema(description = "剩余免配送差额，未启用为null", nullable = true) Integer remainingForFreeDeliveryCents) {}

    @Schema(name = "AppAssistantRecommendationItem", description = "真实具体规格与本次新增数量")
    public record Item(
            @Schema(description = "商品ID，十进制字符串") String productId,
            @Schema(description = "具体规格ID，十进制字符串") String variantId,
            @Schema(description = "当前商品名称") String productName,
            @Schema(description = "当前规格名称") String variantName,
            @Schema(description = "当前商品主图") String coverImageUrl,
            @Schema(description = "本次新增数量，1～10") int quantity,
            @Schema(description = "普通单价，整数分") int unitPriceCents,
            @Schema(description = "本项新增金额，整数分") int lineAmountCents,
            @Schema(description = "查询时可售数量，不代表预留") int availableQuantity,
            @Schema(description = "依据公开资料的简短理由，1～200字符") String reason) {}

    @Schema(name = "AppAssistantBaseCartItem", description = "加购预检的完整购物袋基数条目")
    public record BaseCartItem(
            @Schema(description = "规格ID，十进制字符串") String variantId,
            @Schema(description = "原购物袋数量，1～99") int quantity,
            @Schema(description = "是否勾选") boolean selected) {}

    @Schema(name = "AppAssistantEventInput", description = "已登录客户的轻量行为事件，不包含聊天正文")
    public record EventInput(
            @Schema(description = "事件UUID") @JsonProperty(required = true) String eventId,
            @Schema(description = "assistant_open/assistant_message_submit/assistant_product_open/assistant_cart_open/assistant_conversation_clear") @JsonProperty(required = true) String eventName,
            @Schema(description = "发生时间，UTC") @JsonProperty(required = true) Instant occurredAt,
            @Schema(description = "会话UUID，不适用为null", nullable = true) @JsonProperty(required = true) String conversationId,
            @Schema(description = "回复UUID，不适用为null", nullable = true) @JsonProperty(required = true) String messageId,
            @Schema(description = "avatar/bubble/single/group，不适用为null", nullable = true) @JsonProperty(required = true) String source,
            @Schema(description = "商品ID，不适用为null", nullable = true) @JsonProperty(required = true) String productId,
            @Schema(description = "规格ID，不适用为null", nullable = true) @JsonProperty(required = true) String variantId) implements AppInput {}
}
