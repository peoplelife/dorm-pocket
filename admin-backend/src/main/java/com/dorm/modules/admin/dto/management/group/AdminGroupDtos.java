package com.dorm.modules.admin.dto.management.group;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

public final class AdminGroupDtos {
    private AdminGroupDtos() {}

    public record GroupSummary(
            @Schema(description = "拼单ID，非空正整数字符串") String id,
            @Schema(description = "发起客户ID，非空正整数字符串") String ownerCustomerId,
            @Schema(description = "open/locked/completed/expired/cancelled；completed表示认领付款") String status,
            @Schema(description = "最低人数快照，2～20") int minMembers,
            @Schema(description = "人数上限快照，不小于最低人数且不大于20") int maxMembers,
            @Schema(description = "尚未退出的成员数量，非负") int memberCount,
            @Schema(description = "关联订单ID，可空", nullable = true) String orderId,
            @Schema(description = "UTC选购截止时间") Instant expiresAt,
            @Schema(description = "UTC创建时间") Instant createdAt,
            @Schema(description = "UTC更新时间") Instant updatedAt) {}

    public record Shipping(
            @Schema(description = "收货楼栋文字快照") String buildingName,
            @Schema(description = "房间文字快照，可空", nullable = true) String room,
            @Schema(description = "收货姓名快照") String recipientName,
            @Schema(description = "收货电话快照，与登录手机独立") String recipientPhone) {}

    public record Member(
            @Schema(description = "成员记录ID，正整数字符串") String id,
            @Schema(description = "客户ID，正整数字符串") String customerId,
            @Schema(description = "当前昵称") String nickname,
            @Schema(description = "登录手机，可空；无orders:privacy:read时脱敏", nullable = true) String phone,
            @Schema(description = "UTC最近加入时间") Instant joinedAt,
            @Schema(description = "UTC退出时间，未退出为空", nullable = true) Instant leftAt) {}

    @Schema(name = "AdminGroupItem")
    public record Item(
            @Schema(description = "成员选购行ID，正整数字符串") String id,
            @Schema(description = "选购成员记录ID，正整数字符串") String memberId,
            @Schema(description = "选购客户ID，正整数字符串") String customerId,
            @Schema(description = "规格ID，正整数字符串") String variantId,
            @Schema(description = "选购数量，1～99") int quantity,
            @Schema(description = "当前商品名称；成交快照由关联订单读取") String productName,
            @Schema(description = "当前规格名称") String variantName,
            @Schema(description = "当前单买价，正整数分") int priceCents,
            @Schema(description = "当前拼单价，可空整数分", nullable = true) Integer groupPriceCents) {}

    public record GroupDetail(
            @Schema(description = "完整拼单摘要，非空") GroupSummary group,
            @Schema(description = "清单版本，正整数字符串，只读") String version,
            @Schema(description = "原邀请码；仅group:invite:read额外授权时提供，否则JSON省略", nullable = true)
            @JsonInclude(JsonInclude.Include.NON_NULL) String invitationCode,
            @Schema(description = "收货快照，仅orders:privacy:read额外授权时提供，否则null", nullable = true) Shipping shipping,
            @Schema(description = "成员资料，按ID升序，最多100；可能包含退出成员") List<Member> members,
            @Schema(description = "当前成员选购，按ID升序，最多1000") List<Item> items,
            @Schema(description = "是否有超过100条的成员记录未包含") boolean membersTruncated,
            @Schema(description = "是否有超过1000条的选购行未包含") boolean itemsTruncated) {}
}
