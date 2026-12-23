package com.dorm.modules.app.dto.cart;

import com.dorm.modules.app.web.AppInput;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public final class AppCartDtos {
    private AppCartDtos() {}

    @Schema(name = "AppCartItemInput", description = "购物袋增量加购项")
    public record ItemInput(
            @Schema(description = "规格ID，十进制字符串", requiredMode = Schema.RequiredMode.REQUIRED) String variantId,
            @Schema(description = "本次新增数量，1～99件", requiredMode = Schema.RequiredMode.REQUIRED) Integer quantity)
            implements AppInput {}

    @Schema(name = "AppCartAddRequest", description = "单项或整组增量加购，全部成功或全部回滚")
    public record AddRequest(
            @Schema(description = "1～100个不同规格的新增数量", requiredMode = Schema.RequiredMode.REQUIRED) List<ItemInput> items)
            implements AppInput {}

    @Schema(name = "AppCartQuantityRequest", description = "设置购物袋某规格数量")
    public record QuantityRequest(
            @Schema(description = "目标数量，1～99件", requiredMode = Schema.RequiredMode.REQUIRED) Integer quantity)
            implements AppInput {}

    @Schema(name = "AppCartSelectionRequest", description = "设置本人购物袋条目的勾选状态")
    public record SelectionRequest(
            @Schema(description = "1～100个不同规格ID", requiredMode = Schema.RequiredMode.REQUIRED) List<String> variantIds,
            @Schema(description = "是否参与本次购物袋结算", requiredMode = Schema.RequiredMode.REQUIRED) Boolean selected)
            implements AppInput {}

    @Schema(name = "AppCartDeleteRequest", description = "单项或批量移除本人购物袋商品")
    public record DeleteRequest(
            @Schema(description = "1～100个不同规格ID", requiredMode = Schema.RequiredMode.REQUIRED) List<String> variantIds)
            implements AppInput {}

    @Schema(name = "AppCartItem", description = "购物袋条目与当前公开规格状态")
    public record Item(
            @Schema(description = "规格ID") String variantId,
            @Schema(description = "当前可公开商品ID，不可用时null", nullable = true) String productId,
            @Schema(description = "当前可公开商品名，不可用时null", nullable = true) String productName,
            @Schema(description = "当前可公开规格名，不可用时null", nullable = true) String variantName,
            @Schema(description = "商品主图，不可用时null", nullable = true) String coverImageUrl,
            @Schema(description = "当前普通单价，整数分，不可用时null", nullable = true) Integer priceCents,
            @Schema(description = "当前拼单单价，整数分，无优惠或不可用时null", nullable = true) Integer groupPriceCents,
            @Schema(description = "当前可售数量，不可用时0") int availableQuantity,
            @Schema(description = "available/sold_out/unavailable/not_found") String availability,
            @Schema(description = "已保存选购数量，1～99件") int quantity,
            @Schema(description = "是否勾选参与结算") boolean selected)
            implements AppInput {}

    @Schema(name = "AppCartSnapshot", description = "本人购物袋完整快照，按条目ID升序")
    public record Snapshot(@Schema(description = "购物袋商品项，最多100种规格") List<Item> items)
            implements AppInput {}
}
