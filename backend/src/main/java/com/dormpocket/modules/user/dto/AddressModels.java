package com.dormpocket.modules.user.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AddressModels {

    private AddressModels() {
    }

    @Schema(description = "新建收货地址请求")
    public record AddressInput(
            @Schema(title = "服务位置 ID", description = "可选宿舍楼交付点的十进制字符串 ID", example = "101")
            @NotBlank @Size(max = 19) String serviceLocationId,
            @Schema(title = "宿舍房间号", description = "最多 40 字符；楼下交付时可省略", example = "302")
            @Size(max = 40) String room,
            @Schema(title = "收货联系人", description = "履约联系人姓名，1 至 80 字符", example = "张同学")
            @NotBlank @Size(max = 80) String contactName,
            @Schema(title = "收货联系电话", description = "含 7 至 15 位数字，可加国际区号和常用分隔符；最多 32 字符", example = "13800000000")
            @NotBlank @Size(max = 32) String contactPhone,
            @Schema(title = "设为默认地址", description = "为 true 时，同一账号的原默认地址会被取消默认")
            @NotNull Boolean isDefault
    ) {
    }

    @Schema(description = "局部修改收货地址请求；省略字段保持原值")
    public static class AddressPatch {
        @Schema(title = "服务位置 ID", description = "新的有效交付点 ID；十进制字符串，不能为 null", example = "101")
        @JsonSetter(nulls = Nulls.FAIL)
        @Size(min = 1, max = 19)
        public String serviceLocationId;

        @Schema(title = "收货联系人", description = "新的联系人姓名，1 至 80 字符，不能为 null", example = "张同学")
        @JsonSetter(nulls = Nulls.FAIL)
        @Size(min = 1, max = 80)
        public String contactName;

        @Schema(title = "收货联系电话", description = "新的联系电话，最多 32 字符，不能为 null", example = "13800000000")
        @JsonSetter(nulls = Nulls.FAIL)
        @Size(min = 1, max = 32)
        public String contactPhone;

        @Schema(title = "是否设为默认地址", description = "true 设为默认；false 取消默认；不能为 null")
        @JsonSetter(nulls = Nulls.FAIL)
        public Boolean isDefault;

        @Schema(title = "宿舍房间号", description = "最多 40 字符；显式传 null 清除房间号", nullable = true, example = "302")
        @Size(max = 40)
        private String room;

        private boolean roomSupplied;

        public String getRoom() {
            return room;
        }

        @JsonSetter("room")
        public void setRoom(String room) {
            this.room = room;
            roomSupplied = true;
        }

        public boolean roomWasSupplied() {
            return roomSupplied;
        }
    }

    @Schema(description = "当前账号的收货地址")
    public record Address(
            @Schema(title = "收货地址 ID", description = "收货地址的十进制字符串 ID", example = "201")
            String id,
            @Schema(title = "服务位置 ID", description = "所选交付点的十进制字符串 ID", example = "101")
            String serviceLocationId,
            @Schema(title = "宿舍楼名称", description = "服务范围配置中的宿舍楼名称", example = "南苑 6 栋")
            String buildingName,
            @Schema(title = "交付点说明", description = "配置的楼下交付点或交付说明", example = "宿舍楼一楼门厅")
            String deliveryPoint,
            @Schema(title = "宿舍房间号", description = "未设置时为 null", nullable = true, example = "302")
            String room,
            @Schema(title = "收货联系人", description = "仅当前收货地址所属账号可读", example = "张同学")
            String contactName,
            @Schema(title = "收货联系电话", description = "原有分隔符移除；仅当前收货地址所属账号可读完整号码", example = "13800000000")
            String contactPhone,
            @Schema(title = "是否为默认地址", description = "每个账号最多有一个默认地址")
            boolean isDefault
    ) {
    }
}
