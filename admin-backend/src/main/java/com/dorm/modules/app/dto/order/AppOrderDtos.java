package com.dorm.modules.app.dto.order;

import com.dorm.modules.app.web.AppInput;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public final class AppOrderDtos {
    private AppOrderDtos() {}

    @Schema(name = "AppOrderItemInput", description = "ItemInput 订单业务字段")
    public record ItemInput(
            @Schema(description = "规格ID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String variantId,
            @Schema(description = "选购数量，1～99", requiredMode = Schema.RequiredMode.REQUIRED)
                    Integer quantity)
            implements AppInput {}

    @Schema(name = "AppOrderQuoteRequest", description = "QuoteRequest 订单业务字段")
    public record QuoteRequest(
            @Schema(
                            description = "individual个人购买，group拼单",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    String mode,
            @Schema(description = "个人购买地址ID；团单禁止") String addressId,
            @Schema(description = "个人规格清单，1～100行；团单禁止") List<ItemInput> items,
            @Schema(description = "团单ID；个人购买禁止") String groupId)
            implements AppInput {}

    @Schema(name = "AppOrderConfirmationItem", description = "ConfirmationItem 订单业务字段")
    public record ConfirmationItem(
            @Schema(description = "选购客户ID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String selectedByCustomerId,
            @Schema(description = "规格ID", requiredMode = Schema.RequiredMode.REQUIRED)
                    String variantId,
            @Schema(description = "已确认数量", requiredMode = Schema.RequiredMode.REQUIRED)
                    Integer quantity,
            @Schema(description = "确认的原单价，分", requiredMode = Schema.RequiredMode.REQUIRED)
                    Integer unitPriceCents,
            @Schema(description = "确认的成交单价，分", requiredMode = Schema.RequiredMode.REQUIRED)
                    Integer payableUnitPriceCents)
            implements AppInput {}

    @Schema(name = "AppOrderConfirmation", description = "Confirmation 订单业务字段")
    public record Confirmation(
            @JsonProperty(value = "groupVersion", required = true)
                    @Schema(description = "确认的团版本，个人单为空", nullable = true)
                    String groupVersion,
            @Schema(description = "确认的逐行单价及数量", requiredMode = Schema.RequiredMode.REQUIRED)
                    List<ConfirmationItem> items,
            @Schema(description = "确认的四项金额", requiredMode = Schema.RequiredMode.REQUIRED)
                    Money money)
            implements AppInput {}

    @Schema(name = "AppOrderCreateRequest", description = "CreateRequest 订单业务字段")
    public record CreateRequest(
            @Schema(description = "individual或group", requiredMode = Schema.RequiredMode.REQUIRED)
                    String mode,
            @Schema(description = "个人购买地址ID") String addressId,
            @Schema(description = "个人购买清单") List<ItemInput> items,
            @Schema(description = "拼单ID") String groupId,
            @Schema(description = "客户备注，最多500字") String customerNote,
            @Schema(description = "已确认的报价，后端独立重算", requiredMode = Schema.RequiredMode.REQUIRED)
                    Confirmation confirmation,
            @Schema(description = "是否从本人购物袋购买；缺省false，仅个人订单可为true，新建订单时同事务扣除本次数量") Boolean clearCart)
            implements AppInput {}

    @Schema(name = "AppOrderAddress", description = "Address 订单业务字段")
    public record Address(
            @Schema(description = "楼栋文字快照") String buildingName,
            @Schema(description = "房间，成员不可读") String room,
            @Schema(description = "收货人，成员不可读") String recipientName,
            @Schema(description = "收货电话，成员不可读") String recipientPhone)
            implements AppInput {}

    @Schema(name = "AppOrderMoney", description = "Money 订单业务字段")
    public record Money(
            @JsonProperty(value = "itemsAmountCents", required = true)
                    @Schema(description = "商品原价金额，分")
                    int itemsAmountCents,
            @JsonProperty(value = "discountCents", required = true) @Schema(description = "商品优惠，分")
                    int discountCents,
            @JsonProperty(value = "deliveryFeeCents", required = true)
                    @Schema(description = "配送费，分")
                    int deliveryFeeCents,
            @JsonProperty(value = "totalCents", required = true) @Schema(description = "应付总额，分")
                    int totalCents)
            implements AppInput {}

    @Schema(name = "AppOrderQuoteItem", description = "QuoteItem 订单业务字段")
    public record QuoteItem(
            @Schema(description = "选购客户ID") String selectedByCustomerId,
            @Schema(description = "选购人昵称") String selectedByNickname,
            @Schema(description = "规格ID") String variantId,
            @Schema(description = "商品名称") String productName,
            @Schema(description = "规格名称") String variantName,
            @Schema(description = "商品图片，可空") String coverImageUrl,
            @Schema(description = "数量") int quantity,
            @Schema(description = "原单价，分") int unitPriceCents,
            @Schema(description = "成交单价，分") int payableUnitPriceCents,
            @Schema(description = "原价行金额，分") int lineAmountCents,
            @Schema(description = "行优惠，分") int lineDiscountCents,
            @Schema(description = "行实付商品金额，分") int linePayableCents)
            implements AppInput {}

    @Schema(name = "AppOrderQuote", description = "Quote 订单业务字段")
    public record Quote(
            @Schema(description = "购买模式") String mode,
            @Schema(description = "团ID，可空") String groupId,
            @Schema(description = "团版本，可空") String groupVersion,
            @Schema(description = "报价收货信息") Address deliveryAddress,
            @Schema(description = "按选购人和规格排序的明细") List<QuoteItem> items,
            @Schema(description = "费用汇总") Money money,
            @Schema(description = "预计送达开始，UTC") Instant etaStart,
            @Schema(description = "预计送达结束，UTC") Instant etaEnd,
            @Schema(description = "当前端可选的支付场景；微信、支付宝当前通过渠道占位完成付款流程，不发生真实扣款") List<String> paymentScenes)
            implements AppInput {}

    @Schema(name = "AppOrderCreated", description = "Created 订单业务字段")
    public record Created(
            @Schema(description = "订单ID") String orderId,
            @Schema(description = "对客订单号") String orderNo,
            @Schema(description = "订单当前阶段") String lifecycleStatus,
            @Schema(description = "成交总额，分") int totalCents,
            @Schema(description = "付款截止，UTC") Instant paymentExpiresAt)
            implements AppInput {}

    @Schema(name = "AppOrderSubmission", description = "Submission 订单业务字段")
    public record Submission(
            @Schema(description = "found或not_found") String state,
            @Schema(description = "原单ID，无结果为空") String orderId,
            @Schema(description = "原单编号，无结果为空") String orderNo,
            @Schema(description = "原单阶段，无结果为空") String lifecycleStatus,
            @Schema(description = "原单应付，分，无结果为空") Integer totalCents,
            @Schema(description = "原单截止，无结果为空") Instant paymentExpiresAt)
            implements AppInput {}

    @Schema(name = "AppOrderCancelRequest", description = "CancelRequest 订单业务字段")
    public record CancelRequest(@Schema(description = "取消原因，最多240字") String reason)
            implements AppInput {}

    @Schema(name = "AppOrderCancelled", description = "Cancelled 订单业务字段")
    public record Cancelled(
            @Schema(description = "订单ID") String orderId,
            @Schema(description = "关闭阶段") String lifecycleStatus,
            @Schema(description = "关闭时间") Instant closedAt,
            @Schema(description = "关闭原因") String closeReason)
            implements AppInput {}

    @Schema(name = "AppOrderItemPreview", description = "ItemPreview 订单业务字段")
    public record ItemPreview(
            @Schema(description = "成交商品名称") String productName,
            @Schema(description = "成交规格名称") String variantName,
            @Schema(description = "成交图片，可空") String coverImageUrl,
            @Schema(description = "成交数量") int quantity)
            implements AppInput {}

    @Schema(name = "AppOrderOrderItem", description = "OrderItem 订单业务字段")
    public record OrderItem(
            @Schema(description = "明细ID") String id,
            @Schema(description = "选购客户ID") String selectedByCustomerId,
            @Schema(description = "选购昵称快照") String selectedByNickname,
            @Schema(description = "规格ID") String variantId,
            @Schema(description = "商品名快照") String productName,
            @Schema(description = "规格名快照") String variantName,
            @Schema(description = "图片快照") String coverImageUrl,
            @Schema(description = "成交数量") int quantity,
            @Schema(description = "原单价，分") int unitPriceCents,
            @Schema(description = "成交单价，分") int payableUnitPriceCents,
            @Schema(description = "原价行金额，分") int lineAmountCents,
            @Schema(description = "行优惠，分") int lineDiscountCents,
            @Schema(description = "行实付，分") int linePayableCents)
            implements AppInput {}

    @Schema(name = "AppOrderRefundSummary", description = "RefundSummary 订单业务字段")
    public record RefundSummary(
            @Schema(description = "退款申请ID") String id,
            @Schema(description = "customer或system") String source,
            @Schema(description = "申请金额，分") int amountCents,
            @Schema(description = "申请阶段") String status,
            @Schema(description = "申请时间") Instant createdAt)
            implements AppInput {}

    @Schema(name = "AppOrderDelivery", description = "Delivery 订单业务字段")
    public record Delivery(
            @Schema(description = "配送联系人，仅付款人可读") String courierName,
            @Schema(description = "配送电话，仅付款人可读") String courierPhone,
            @Schema(description = "开始配送时间") Instant startedAt,
            @Schema(description = "送达时间") Instant deliveredAt,
            @Schema(description = "中止时间") Instant stoppedAt)
            implements AppInput {}

    @Schema(name = "AppOrderSummary", description = "Summary 订单业务字段")
    public record Summary(
            @Schema(description = "订单ID") String id,
            @Schema(description = "订单编号") String orderNo,
            @Schema(description = "团ID，可空") String groupId,
            @Schema(description = "当前客户是否付款人") boolean isPayer,
            @Schema(description = "订单阶段") String lifecycleStatus,
            @Schema(description = "综合展示状态") String displayStatus,
            @Schema(description = "unpaid或paid") String paymentStatus,
            @Schema(description = "配送阶段，可空") String deliveryStatus,
            @Schema(description = "售后汇总状态") String refundStatus,
            @Schema(description = "全部件数") int itemCount,
            @Schema(description = "最多3行成交预览") List<ItemPreview> itemPreviews,
            @Schema(description = "成交总额，分") int totalCents,
            @Schema(description = "下单时间") Instant createdAt,
            @Schema(description = "原支付截止") Instant paymentExpiresAt,
            @Schema(description = "当前允许操作") List<String> allowedActions)
            implements AppInput {}

    @Schema(name = "AppOrderPage", description = "Page 订单业务字段")
    public record Page(
            @Schema(description = "订单列表") List<Summary> items,
            @Schema(description = "页码") int page,
            @Schema(description = "每页条数") int pageSize,
            @Schema(description = "筛选下订单总数") long total)
            implements AppInput {}

    @Schema(name = "AppOrderDetail", description = "Detail 订单业务字段")
    public record Detail(
            @Schema(description = "订单ID") String id,
            @Schema(description = "订单编号") String orderNo,
            @Schema(description = "团ID，可空") String groupId,
            @Schema(description = "本人是否付款人") boolean isPayer,
            @Schema(description = "订单阶段") String lifecycleStatus,
            @Schema(description = "展示状态") String displayStatus,
            @Schema(description = "收款状态") String paymentStatus,
            @Schema(description = "配送阶段") String deliveryStatus,
            @Schema(description = "退款汇总") String refundStatus,
            @Schema(description = "成交地址，成员隐去私密字段") Address deliveryAddress,
            @Schema(description = "全部成交明细") List<OrderItem> items,
            @Schema(description = "成交费用") Money money,
            @Schema(description = "核验实收总额，分") long receivedAmountCents,
            @Schema(description = "渠道成功已退，分") long refundedAmountCents,
            @Schema(description = "成交备注，仅付款人") String customerNote,
            @Schema(description = "预计送达开始") Instant etaStart,
            @Schema(description = "预计送达结束") Instant etaEnd,
            @Schema(description = "付款截止") Instant paymentExpiresAt,
            @Schema(description = "下单时间") Instant createdAt,
            @Schema(description = "履约付款认领时间") Instant paidAt,
            @Schema(description = "交付完成时间") Instant completedAt,
            @Schema(description = "关闭时间") Instant closedAt,
            @Schema(description = "关闭原因") String closeReason,
            @Schema(description = "配送任务，可空") Delivery delivery,
            @Schema(description = "退款申请摘要，仅付款人") List<RefundSummary> refunds,
            @Schema(description = "最近支付ID，仅付款人") String latestPaymentId,
            @Schema(description = "允许操作") List<String> allowedActions)
            implements AppInput {}
}
