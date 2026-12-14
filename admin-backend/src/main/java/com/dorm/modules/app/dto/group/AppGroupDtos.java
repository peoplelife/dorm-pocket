package com.dorm.modules.app.dto.group;

import com.dorm.modules.app.web.AppInput;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class AppGroupDtos {
    private AppGroupDtos() {}

    @Schema(name = "AppGroupSummary")
    public record Summary(
            @Schema(description = "拼单ID，十进制字符串") String id,
            @Schema(description = "有效状态：open/locked/completed/cancelled/expired") String status,
            @Schema(description = "当前用户是否发起人") boolean isHost,
            @Schema(description = "发起人当前昵称") String hostNickname,
            @Schema(description = "建团楼栋文字快照") String buildingName,
            @Schema(description = "房间快照；非发起人或未填写时null", nullable = true) String room,
            @Schema(description = "最低成团人数快照") int minMembers,
            @Schema(description = "成员人数上限快照") int maxMembers,
            @Schema(description = "当前未退出成员数，含发起人") int memberCount,
            @Schema(description = "选购截止时间，UTC") Instant expiresAt,
            @Schema(description = "创建时间，UTC") Instant createdAt,
            @Schema(description = "已生成订单ID，否则null", nullable = true) String orderId,
            @Schema(description = "在团成员选购的商品总件数") int itemCount,
            @Schema(description = "最多两张不重复的商品图片，无图片时空数组") List<String> previewImageUrls,
            @Schema(description = "开放且可计算时的预计金额，其余null，金额为整数分", nullable = true) Money money) {}

    @Schema(name = "AppGroupPage")
    public record Page(
            @Schema(description = "本页拼单摘要") List<Summary> items,
            @Schema(description = "页码，从1开始") int page,
            @Schema(description = "每页条数，1～50") int pageSize,
            @Schema(description = "当前筛选下本人在团记录总数") long total) {}

    @Schema(name = "AppGroupCreateRequest")
    public record CreateRequest(
            @Schema(description = "发起人本人常用地址ID", requiredMode = Schema.RequiredMode.REQUIRED)
                    @NotNull
                    String addressId)
            implements AppInput {}

    @Schema(name = "AppGroupQuantityRequest")
    public record QuantityRequest(
            @Schema(
                            description = "本人该规格目标数量，0移除",
                            minimum = "0",
                            maximum = "99",
                            requiredMode = Schema.RequiredMode.REQUIRED)
                    @NotNull
                    @Min(0)
                    @Max(99)
                    Integer quantity)
            implements AppInput {}

    @Schema(name = "AppGroupCreated")
    public record Created(
            @Schema(description = "新拼单ID") String groupId,
            @Schema(description = "团版本，字符串") String version,
            @Schema(description = "截止时间，UTC") Instant expiresAt) {}

    @Schema(name = "AppGroupJoined")
    public record Joined(
            @Schema(description = "拼单ID") String groupId,
            @Schema(description = "加入后版本") String version,
            @Schema(description = "本次加入时间，UTC") Instant joinedAt) {}

    @Schema(name = "AppGroupQuantityChanged")
    public record Changed(
            @Schema(description = "拼单ID") String groupId,
            @Schema(description = "变更后的版本") String version,
            @Schema(description = "本人变更规格ID") String variantId,
            @Schema(description = "本人最终数量") int quantity) {}

    @Schema(name = "AppGroupCancelled")
    public record Cancelled(
            @Schema(description = "拼单ID") String groupId,
            @Schema(description = "cancelled") String status,
            @Schema(description = "当前版本") String version) {}

    @Schema(name = "AppGroupAddress")
    public record Address(
            @Schema(description = "楼栋快照") String buildingName,
            @Schema(description = "房间，非发起人null", nullable = true) String room,
            @Schema(description = "联系人，非发起人null", nullable = true) String recipientName,
            @Schema(description = "电话，非发起人null", nullable = true) String recipientPhone) {}

    @Schema(name = "AppGroupMember")
    public record Member(
            @Schema(description = "客户ID") String customerId,
            @Schema(description = "当前昵称") String nickname,
            @Schema(description = "是否发起人") boolean isHost,
            @Schema(description = "本次加入时间，UTC") Instant joinedAt) {}

    @Schema(name = "AppGroupItem")
    public record Item(
            @Schema(description = "成员记录ID") String memberId,
            @Schema(description = "选购客户ID") String selectedByCustomerId,
            @Schema(description = "选购人昵称") String selectedByNickname,
            @Schema(description = "规格ID") String variantId,
            @Schema(description = "商品名，已有选购可读") String productName,
            @Schema(description = "规格名") String variantName,
            @Schema(description = "图片URL，可空", nullable = true) String coverImageUrl,
            @Schema(description = "该成员选购数量") int quantity,
            @Schema(description = "当前单买价，分；不可售null", nullable = true) Integer unitPriceCents,
            @Schema(description = "预计拼单单价，分；不可售null", nullable = true)
                    Integer payableUnitPriceCents,
            @Schema(description = "可售数量，未占用") int availableQuantity,
            @Schema(description = "available/sold_out/unavailable") String availability) {}

    @Schema(name = "AppGroupMoney")
    public record Money(
            @Schema(description = "商品原价合计，分") int itemsAmountCents,
            @Schema(description = "预计优惠，分") int discountCents,
            @Schema(description = "预计配送费，分") int deliveryFeeCents,
            @Schema(description = "预计应付，分") int totalCents) {}

    @Schema(name = "AppGroupDetail")
    public record Detail(
            @Schema(description = "拼单ID") String id,
            @Schema(description = "有效团状态") String status,
            @Schema(description = "清单与成员版本") String version,
            @Schema(description = "发起客户ID") String hostCustomerId,
            @Schema(description = "当前客户是否发起人") boolean isHost,
            @Schema(description = "最低人数快照") int minMembers,
            @Schema(description = "最高人数快照") int maxMembers,
            @Schema(description = "当前未退出人数") int memberCount,
            @Schema(description = "团截止时间，UTC") Instant expiresAt,
            @Schema(description = "开放阶段邀请码，其他null", nullable = true) String invitationCode,
            @Schema(description = "真实公开入口生成的邀请URL，未配置null", nullable = true) String invitationUrl,
            @Schema(description = "已生成订单ID，可空", nullable = true) String orderId,
            @Schema(description = "创建团时收货快照") Address deliveryAddress,
            @Schema(description = "在团成员") List<Member> members,
            @Schema(description = "在团成员选购明细") List<Item> items,
            @Schema(description = "可计算时的预计金额，可空", nullable = true) Money money,
            @Schema(description = "当前允许操作") List<String> allowedActions) {}

    @Schema(name = "AppGroupInvitation")
    public record Invitation(
            @Schema(description = "发起人昵称") String hostNickname,
            @Schema(description = "楼栋，不含房间电话") String buildingName,
            @Schema(description = "当前人数") int memberCount,
            @Schema(description = "人数上限") int maxMembers,
            @Schema(description = "有效团状态") String status,
            @Schema(description = "截止时间，UTC") Instant expiresAt,
            @Schema(description = "目前是否允许加入") boolean canJoin) {}
}
