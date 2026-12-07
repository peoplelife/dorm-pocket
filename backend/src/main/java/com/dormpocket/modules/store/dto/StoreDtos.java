package com.dormpocket.modules.store.dto;

import com.dormpocket.modules.store.service.StoreHours.Slot;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public final class StoreDtos {
    private StoreDtos() {}

    @Schema(title = "公开店铺信息")
    public record StoreInfo(
            @Schema(title = "店铺名称", description = "店铺展示名", example = "寝口袋") String name,
            @Schema(title = "当前是否营业", description = "营业开关已启用且当前在营业时段内") boolean isOpen,
            @Schema(title = "每周营业时段", description = "采用 timeZone 指定的时区") List<Slot> businessHours,
            @Schema(title = "营业时区", description = "IANA 时区标识", example = "Asia/Shanghai") String timeZone,
            @Schema(title = "配送费", description = "默认配送费，单位为分", example = "200") int deliveryFeeCents,
            @Schema(title = "免配送门槛", description = "优惠后商品金额达到该值时免配送费，单位为分", example = "1900") int freeDeliveryThresholdCents,
            @Schema(title = "拼单最低人数", description = "新拼单所需的最少成员数", example = "2") int groupMinMembers,
            @Schema(title = "拼单人数上限", description = "新拼单允许的最多成员数", example = "4") int groupMaxMembers,
            @Schema(title = "拼单有效时长", description = "新拼单从创建到截止的分钟数", example = "15") int groupDurationMinutes,
            @Schema(title = "预计最早送达", description = "UTC 时间；无可确认的公开配送估计时为 null", nullable = true) Instant etaStart,
            @Schema(title = "预计最晚送达", description = "UTC 时间；无可确认的公开配送估计时为 null", nullable = true) Instant etaEnd,
            @Schema(title = "服务器时间", description = "当前服务器 UTC 时间") Instant serverTime,
            @Schema(title = "客服联系方式", description = "公开客服入口，未配置时为 null", nullable = true) String supportContact,
            @Schema(title = "隐私政策链接", description = "公开隐私政策 URL，未配置时为 null", nullable = true) String privacyPolicyUrl,
            @Schema(title = "账户注销指引链接", description = "公开注销流程 URL，未配置时为 null", nullable = true) String accountClosureGuideUrl
    ) {}

    @Schema(title = "可配送位置")
    public record ServiceLocation(
            @Schema(title = "服务位置 ID", description = "十进制字符串", example = "1") String id,
            @Schema(title = "宿舍楼名称", description = "服务范围内的宿舍楼展示名称", example = "南苑 6 栋") String buildingName,
            @Schema(title = "交付地点", description = "楼下交付点或配送交付说明", example = "一楼大厅") String deliveryPoint
    ) {}
}
