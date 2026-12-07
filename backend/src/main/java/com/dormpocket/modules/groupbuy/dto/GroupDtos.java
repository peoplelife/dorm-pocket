package com.dormpocket.modules.groupbuy.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class GroupDtos {
    private GroupDtos() {}

    public record CreateGroup(
            @Schema(title = "收货地址 ID", description = "当前账号的有效收货地址；十进制字符串", example = "201")
            @NotBlank @Size(max = 19) String addressId) {}

    public record Quantity(
            @Schema(title = "选购数量", description = "当前成员对该 SKU 设置的总数量，1 至 99 件", example = "2")
            @NotNull @Min(1) @Max(99) Integer quantity) {}

    public record CancelGroup(
            @Schema(title = "取消原因", description = "发起人填写的取消原因，1 至 500 字符", example = "临时有事")
            @NotBlank @Size(max = 500) String reason) {}

    public record DeliveryAddress(
            @Schema(title = "服务位置 ID", description = "十进制字符串") String serviceLocationId,
            @Schema(title = "宿舍楼名称", description = "创建拼单时保存的楼栋名称") String buildingName,
            @Schema(title = "交付点说明", description = "创建拼单时保存的交付地点说明") String deliveryPoint,
            @Schema(title = "宿舍房间号", description = "仅发起人可查看；其余情况为 null", nullable = true) String room,
            @Schema(title = "收货联系人", description = "仅发起人可查看；其余情况为 null", nullable = true) String contactName,
            @Schema(title = "收货联系电话", description = "仅发起人可查看；其余情况为 null", nullable = true) String contactPhone) {

        public DeliveryAddress masked() {
            return new DeliveryAddress(serviceLocationId, buildingName, deliveryPoint, null, null, null);
        }
    }

    public record GroupMember(
            @Schema(title = "成员用户 ID", description = "十进制字符串") String userId,
            @Schema(title = "成员昵称", description = "成员公开昵称") String nickname,
            @Schema(title = "是否发起人", description = "true 表示该成员发起拼单") boolean isHost,
            @Schema(title = "加入时间", description = "本次加入拼单的 UTC 时间") Instant joinedAt) {}

    public record GroupItem(
            @Schema(title = "选购项 ID", description = "十进制字符串") String id,
            @Schema(title = "商品规格 ID", description = "SKU 的十进制字符串 ID") String skuId,
            @Schema(title = "选购成员用户 ID", description = "该行商品的选购成员，十进制字符串") String selectedByUserId,
            @Schema(title = "商品名称", description = "商品当前展示名称") String productName,
            @Schema(title = "规格名称", description = "选购 SKU 的展示名称") String specName,
            @Schema(title = "选购数量", description = "该成员选择该 SKU 的总件数") int quantity,
            @Schema(title = "预估成交单价", description = "拼单价或无拼单价时的单买价，单位为分") int unitPriceCents,
            @Schema(title = "预估行金额", description = "数量乘以预估成交单价，单位为分") long lineAmountCents,
            @Schema(title = "可购状态", description = "按拼单对 SKU 的总需求判断", allowableValues = {"available", "sold_out", "unavailable"}) String availability) {}

    public record GroupMoney(
            @Schema(title = "商品原价小计", description = "按单买价计算的金额，单位为分") long itemsAmountCents,
            @Schema(title = "拼单优惠", description = "单买价和拼单价的差额合计，单位为分") long discountCents,
            @Schema(title = "预计配送费", description = "优惠后金额达到免配送门槛时为 0，单位为分") long deliveryFeeCents,
            @Schema(title = "预计合计", description = "商品原价小计减优惠加配送费，单位为分") long totalCents) {}

    public record GroupBuy(
            @Schema(title = "拼单 ID", description = "十进制字符串") String id,
            @Schema(title = "拼单状态", description = "拼单生命周期状态", allowableValues = {"forming", "locked", "succeeded", "failed", "cancelled"}) String status,
            @Schema(title = "发起人用户 ID", description = "十进制字符串") String hostUserId,
            @Schema(title = "最低成团人数", description = "拼单创建时保存的最低人数") int minMembers,
            @Schema(title = "成员人数上限", description = "拼单创建时保存的最多人数") int maxMembers,
            @Schema(title = "当前成员数", description = "有效成员数") int memberCount,
            @Schema(title = "当前成员", description = "有效成员及公开昵称") List<GroupMember> members,
            @Schema(title = "室友选购清单", description = "有效成员分别选购的商品；不返回库存数量") List<GroupItem> items,
            @Schema(title = "配送地址", description = "创建时保存的地址快照；室友视图隐藏房间与联系方式") DeliveryAddress deliveryAddress,
            @Schema(title = "拼单截止时间", description = "允许加入和修改选购的截止时间，UTC") Instant expiresAt,
            @Schema(title = "服务器时间", description = "当前服务端时间，UTC") Instant serverTime,
            @Schema(title = "预估金额", description = "当前商品、优惠与配送费的金额估算") GroupMoney money,
            @Schema(title = "当前账号能否结算", description = "仅有满足结算条件的发起人可进入结算") boolean canCheckout,
            @Schema(title = "拼单邀请", description = "仅在创建成功时随拼单返回")
            @JsonInclude(JsonInclude.Include.NON_NULL) GroupInvite invite) {}

    public record GroupInvite(
            @Schema(title = "拼单 ID", description = "十进制字符串") String groupBuyId,
            @Schema(title = "拼单邀请码", description = "不可预测的邀请凭据，勿在公开日志中记录") String inviteCode,
            @Schema(title = "分享链接", description = "供室友打开并加入的入口") String shareUrl) {}

    public record InvitePreview(
            @Schema(title = "拼单 ID", description = "十进制字符串") String groupBuyId,
            @Schema(title = "拼单状态", description = "有效邀请对应的拼单状态", example = "forming") String status,
            @Schema(title = "发起人昵称", description = "仅公开昵称") String hostNickname,
            @Schema(title = "当前成员数", description = "有效成员数") int memberCount,
            @Schema(title = "成员人数上限", description = "该拼单可容纳的最大人数") int maxMembers,
            @Schema(title = "拼单截止时间", description = "允许加入的截止时间，UTC") Instant expiresAt,
            @Schema(title = "服务器时间", description = "当前服务端时间，UTC") Instant serverTime,
            @Schema(title = "宿舍楼名称", description = "只显示楼栋名称，不含房间号及联系人") String buildingName) {}
}
