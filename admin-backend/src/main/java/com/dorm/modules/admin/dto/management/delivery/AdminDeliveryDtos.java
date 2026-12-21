package com.dorm.modules.admin.dto.management.delivery;

import com.dorm.business.order.model.OrderManagementModels.Facts;
import com.dorm.business.error.BusinessException;
import com.dorm.business.order.model.OrderDeliveryRow;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.dorm.modules.admin.dto.management.order.AdminOrderDtos;
import com.dorm.modules.admin.dto.management.order.AdminOrderDtos.Address;
import com.dorm.modules.admin.dto.management.order.AdminOrderDtos.Item;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class AdminDeliveryDtos {
    private AdminDeliveryDtos() {}

    public record Start(
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 80)
            @Schema(description = "配送联系人，1至80字符") String courierName,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 32)
            @Schema(description = "配送电话，7至32字符且至少7个数字；允许空格+()-") String courierPhone) {
        @JsonAnySetter
        public void unknown(String name, JsonNode ignored) {
            throw BusinessException.field(name, "只接受配送联系人和电话，不接受其他配送变更字段");
        }
    }

    @Schema(description = "送达动作只接受无正文或空对象，不接受客户端状态和时间")
    public record Complete() {
        @JsonAnySetter
        public void unknown(String name, JsonNode ignored) {
            throw BusinessException.field(name, "确认送达只接受空对象");
        }
    }

    @Schema(description = "共享订单成交快照的配送任务；历史联系信息按权限脱敏")
    public record Task(String id, String orderId, String orderNo, String groupId, String type,
            String lifecycleStatus, String status, Address deliveryAddress, boolean contactVisible, String customerNote,
            List<Item> items, int quantity, String courierName, String courierPhone,
            Instant startedAt, Instant deliveredAt, Instant stoppedAt, Instant createdAt, List<String> allowedActions) {
        public static Task from(Facts f, boolean visible, List<String> actions) {
            var o = f.order();
            var d = f.delivery();
            return new Task(Long.toString(d.id()), Long.toString(o.id()), o.orderNo(), o.groupId() == null ? null : o.groupId().toString(),
                    o.groupId() == null ? "single" : "group", o.lifecycleStatus(), d.status(), Address.from(o, visible), visible,
                    visible ? o.customerNote() : null, AdminOrderDtos.items(f), AdminOrderDtos.quantity(f),
                    visible ? d.courierName() : AdminOrderDtos.maskedName(d.courierName()),
                    visible ? d.courierPhone() : AdminOrderDtos.maskedPhone(d.courierPhone()),
                    AdminOrderDtos.utc(d.startedAt()), AdminOrderDtos.utc(d.deliveredAt()), AdminOrderDtos.utc(d.stoppedAt()),
                    AdminOrderDtos.utc(d.createdAt()), actions.stream().filter(a -> !"close".equals(a)).toList());
        }
    }

    @Schema(description = "原配送任务最新事实；重复动作changed=false且不覆盖联系人或时间")
    public record Changed(String id, String orderId, String status, String courierName, String courierPhone,
            Instant startedAt, Instant deliveredAt, Instant stoppedAt, boolean changed) {
        public static Changed from(OrderDeliveryRow d, boolean visible, boolean changed) {
            return new Changed(Long.toString(d.id()), Long.toString(d.orderId()), d.status(),
                    visible ? d.courierName() : AdminOrderDtos.maskedName(d.courierName()),
                    visible ? d.courierPhone() : AdminOrderDtos.maskedPhone(d.courierPhone()),
                    AdminOrderDtos.utc(d.startedAt()), AdminOrderDtos.utc(d.deliveredAt()), AdminOrderDtos.utc(d.stoppedAt()), changed);
        }
    }
}
