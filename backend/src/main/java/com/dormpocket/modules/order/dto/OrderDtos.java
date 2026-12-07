package com.dormpocket.modules.order.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record CartItem(
            @Schema(title = "SKU ID", description = "十进制字符串") @NotBlank String skuId,
            @Schema(title = "选购数量", description = "1 至 999，最终受库存校验") @NotNull @Min(1) @Max(999) Integer quantity
    ) {}

    public record CheckoutInput(
            @Schema(title = "结算方式", description = "direct 单买，group 拼单", allowableValues = {"direct", "group"}) @NotNull Mode mode,
            @Schema(title = "收货地址 ID", description = "单买必填，拼单不传", nullable = true) String addressId,
            @Schema(title = "单买选购清单", description = "单买 1 至 100 行；拼单不传", nullable = true) @Size(min = 1, max = 100) List<@NotNull @Valid CartItem> items,
            @Schema(title = "拼单 ID", description = "拼单必填，单买不传", nullable = true) String groupBuyId,
            @Schema(title = "订单备注", description = "最多 500 字符，按纯文本处理", nullable = true) @Size(max = 500) String customerNote
    ) {
        @JsonIgnore
        @AssertTrue(message = "direct 和 group 字段不可混用")
        public boolean isValidMode() {
            return mode == Mode.direct ? addressId != null && items != null && !items.isEmpty() && groupBuyId == null
                    : mode == Mode.group && groupBuyId != null && addressId == null && items == null;
        }
    }

    public enum Mode { direct, group }

    public record DeliveryAddress(
            @Schema(title = "服务位置 ID", description = "十进制字符串") String serviceLocationId,
            @Schema(title = "宿舍楼名称", description = "创建时地址快照") String buildingName,
            @Schema(title = "交付点", description = "服务范围内的交付说明") String deliveryPoint,
            @Schema(title = "房间号", description = "成员视图隐去", nullable = true) String room,
            @Schema(title = "收货联系人", description = "成员视图隐去", nullable = true) String contactName,
            @Schema(title = "联系电话", description = "仅付款人可读完整号码", nullable = true) String contactPhone
    ) {}

    public record Line(
            @Schema(title = "明细 ID", description = "预览时为 null，成交后为十进制字符串", nullable = true) String id,
            @Schema(title = "SKU ID", description = "十进制字符串") String skuId,
            @Schema(title = "选购成员 ID", description = "十进制字符串") String selectedByUserId,
            @Schema(title = "商品名称", description = "成交时快照") String productName,
            @Schema(title = "规格名称", description = "成交时快照") String specName,
            @Schema(title = "选购数量", description = "正整数") int quantity,
            @Schema(title = "成交单价（分）", description = "整数分，拼单价已计入") int unitPriceCents,
            @Schema(title = "行金额（分）", description = "单价乘数量") int lineAmountCents
    ) {}

    public record Money(
            @Schema(title = "商品金额（分）", description = "成交单价累计，已包含规格拼单价") int itemsAmountCents,
            @Schema(title = "整单优惠（分）", description = "不重复抵扣已计入单价的优惠") int discountCents,
            @Schema(title = "配送费（分）", description = "达到门槛为 0") int deliveryFeeCents,
            @Schema(title = "应付总额（分）", description = "商品金额减优惠加配送费") int totalCents
    ) {}

    public record Preview(
            @Schema(title = "结算方式", description = "direct 或 group") Mode mode,
            @Schema(title = "拼单 ID", description = "单买为 null", nullable = true) String groupBuyId,
            @Schema(title = "报价商品", description = "服务端重新核价的行明细") List<Line> items,
            @Schema(title = "收货地址", description = "服务端读取的交付快照") DeliveryAddress deliveryAddress,
            @Schema(title = "金额汇总", description = "所有金额均为整数分") Money money,
            @Schema(title = "免配送门槛（分）", description = "按优惠后商品金额判断") int freeDeliveryThresholdCents,
            @Schema(title = "距免配送差额（分）", description = "达到门槛为 0") int amountToFreeDeliveryCents,
            @Schema(title = "预计送达开始", description = "UTC ISO 8601") Instant etaStart,
            @Schema(title = "预计送达结束", description = "UTC ISO 8601") Instant etaEnd,
            @Schema(title = "可用支付场景", description = "仅返回实际配置的渠道，无支付渠道时为空") List<String> paymentScenes,
            @Schema(title = "服务器时间", description = "用于客户端校正倒计时，UTC") Instant serverTime
    ) {}

    public record Order(
            @Schema(title = "订单 ID", description = "十进制字符串") String id,
            @Schema(title = "订单编号", description = "唯一且不可预测的业务编号") String orderNo,
            @Schema(title = "拼单 ID", description = "单买为 null", nullable = true) String groupBuyId,
            @Schema(title = "付款人 ID", description = "十进制字符串") String buyerUserId,
            @Schema(title = "订单状态", description = "pending_payment 或 cancelled；后续支付模块扩展") String orderStatus,
            @Schema(title = "支付状态", description = "由真实支付记录决定") String paymentStatus,
            @Schema(title = "配送状态", description = "未支付时无配送任务", nullable = true) String deliveryStatus,
            @Schema(title = "退款状态", description = "当前无退款时为 none") String refundStatus,
            @Schema(title = "订单商品明细", description = "成交快照") List<Line> items,
            @Schema(title = "金额汇总", description = "下单时金额快照") Money money,
            @Schema(title = "收货地址", description = "付款人完整可见，其他选购成员裁剪个人信息") DeliveryAddress deliveryAddress,
            @Schema(title = "预计送达开始", description = "UTC，取消后可保留原承诺", nullable = true) Instant etaStart,
            @Schema(title = "预计送达结束", description = "UTC", nullable = true) Instant etaEnd,
            @Schema(title = "支付截止时间", description = "UTC") Instant paymentExpiresAt,
            @Schema(title = "实际支付时间", description = "真实认领收款时间", nullable = true) Instant paidAt,
            @Schema(title = "创建时间", description = "UTC") Instant createdAt,
            @Schema(title = "服务器时间", description = "UTC") Instant serverTime,
            @Schema(title = "可用动作", description = "按角色和状态计算；动作提交时再次校验") List<String> allowedActions
    ) {}

    public record ItemPreview(
            @Schema(title = "商品名称", description = "成交快照") String productName,
            @Schema(title = "规格名称", description = "成交快照") String specName,
            @Schema(title = "数量", description = "该行商品数量") int quantity,
            @Schema(title = "商品主图", description = "当前主图，缺图时为 null", nullable = true) String coverImageUrl
    ) {}

    public record Summary(
            @Schema(title = "订单 ID", description = "十进制字符串") String id,
            @Schema(title = "订单编号", description = "业务编号") String orderNo,
            @Schema(title = "拼单 ID", description = "单买为 null", nullable = true) String groupBuyId,
            @Schema(title = "订单状态", description = "稳定的小写状态值") String orderStatus,
            @Schema(title = "支付状态", description = "实际付款状态") String paymentStatus,
            @Schema(title = "配送状态", description = "无任务为 null", nullable = true) String deliveryStatus,
            @Schema(title = "退款汇总状态", description = "当前为 none") String refundStatus,
            @Schema(title = "商品总件数", description = "明细 quantity 累计") int itemCount,
            @Schema(title = "商品预览", description = "按明细 ID 至多前三行") List<ItemPreview> itemPreviews,
            @Schema(title = "金额汇总", description = "下单快照") Money money,
            @Schema(title = "创建时间", description = "UTC") Instant createdAt,
            @Schema(title = "可用动作", description = "按当前用户角色和状态生成") List<String> allowedActions
    ) {}

    public record CancelRequest(
            @Schema(title = "取消原因", description = "1 至 500 字符") @NotBlank @Size(max = 500) String reason
    ) {}

    public record AdminOrder(
            @com.fasterxml.jackson.annotation.JsonUnwrapped Order order,
            @Schema(title = "订单备注", description = "下单时填写；未填写时为 null", nullable = true) String customerNote,
            @Schema(title = "取消原因", description = "未取消时为 null", nullable = true) String cancelReason,
            @Schema(title = "取消时间", description = "UTC；未取消时为 null", nullable = true) Instant cancelledAt,
            @Schema(title = "取消操作者 ID", description = "十进制字符串；系统超时关闭时为 null", nullable = true) String cancelledByUserId
    ) {}
}
