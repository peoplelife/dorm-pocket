package com.dormpocket.modules.store.dto;

import com.dormpocket.modules.store.service.StoreHours.Slot;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AdminStoreDtos {
    private AdminStoreDtos() {}

    public record StoreSettings(
            @Schema(title = "营业开关") boolean isOpen,
            @Schema(title = "每周营业时段", description = "按北京时间配置") List<Slot> businessHours,
            @Schema(title = "配送费", description = "单位为分") int deliveryFeeCents,
            @Schema(title = "免配送门槛", description = "单位为分") int freeDeliveryThresholdCents,
            @Schema(title = "拼单最低人数") int groupMinMembers,
            @Schema(title = "拼单人数上限") int groupMaxMembers,
            @Schema(title = "拼单有效时长", description = "单位为分钟") int groupDurationMinutes,
            @Schema(title = "同时履约订单上限", description = "null 表示不限", nullable = true) Integer maxActiveOrders
    ) {}

    @Schema(description = "局部修改店铺设置；省略字段保留原值")
    public static class StoreSettingsPatch {
        @Schema(title = "营业开关")
        @JsonSetter(nulls = Nulls.FAIL)
        public Boolean isOpen;

        @Schema(title = "每周营业时段", description = "传空数组清空；同一天时段不得重叠")
        @JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
        public List<Slot> businessHours;

        @Schema(title = "配送费", description = "非负整数，单位为分")
        @JsonSetter(nulls = Nulls.FAIL)
        @PositiveOrZero
        public Integer deliveryFeeCents;

        @Schema(title = "免配送门槛", description = "非负整数，单位为分")
        @JsonSetter(nulls = Nulls.FAIL)
        @PositiveOrZero
        public Integer freeDeliveryThresholdCents;

        @Schema(title = "拼单最低人数", description = "至少 2 人")
        @JsonSetter(nulls = Nulls.FAIL)
        @Min(2) @Max(32767)
        public Integer groupMinMembers;

        @Schema(title = "拼单人数上限", description = "不得少于拼单最低人数")
        @JsonSetter(nulls = Nulls.FAIL)
        @Min(2) @Max(32767)
        public Integer groupMaxMembers;

        @Schema(title = "拼单有效时长", description = "正整数，单位为分钟")
        @JsonSetter(nulls = Nulls.FAIL)
        @Positive
        public Integer groupDurationMinutes;

        @Schema(title = "同时履约订单上限", description = "传 null 取消上限", nullable = true)
        @Positive
        private Integer maxActiveOrders;
        private boolean capacitySupplied;

        public Integer getMaxActiveOrders() { return maxActiveOrders; }

        @JsonSetter("maxActiveOrders")
        public void setMaxActiveOrders(Integer maxActiveOrders) {
            this.maxActiveOrders = maxActiveOrders;
            capacitySupplied = true;
        }

        public boolean capacityWasSupplied() { return capacitySupplied; }
    }

    public record AdminServiceLocation(
            @Schema(title = "服务位置 ID", description = "十进制字符串") String id,
            @Schema(title = "宿舍楼名称") String buildingName,
            @Schema(title = "交付地点") String deliveryPoint,
            @Schema(title = "是否启用") boolean isActive,
            @Schema(title = "展示排序", description = "数值越小越靠前") int sortOrder
    ) {}

    public record LocationInput(
            @Schema(title = "宿舍楼名称") @NotBlank @Size(max = 80) String buildingName,
            @Schema(title = "交付地点") @NotBlank @Size(max = 160) String deliveryPoint,
            @Schema(title = "是否启用") @NotNull Boolean isActive,
            @Schema(title = "展示排序", description = "数值越小越靠前") @NotNull Integer sortOrder
    ) {}

    @Schema(description = "局部修改服务位置；省略字段保留原值")
    public static class LocationPatch {
        @Schema(title = "宿舍楼名称")
        @JsonSetter(nulls = Nulls.FAIL)
        @Size(min = 1, max = 80)
        public String buildingName;

        @Schema(title = "交付地点")
        @JsonSetter(nulls = Nulls.FAIL)
        @Size(min = 1, max = 160)
        public String deliveryPoint;

        @Schema(title = "是否启用")
        @JsonSetter(nulls = Nulls.FAIL)
        public Boolean isActive;

        @Schema(title = "展示排序", description = "数值越小越靠前")
        @JsonSetter(nulls = Nulls.FAIL)
        public Integer sortOrder;
    }
}
