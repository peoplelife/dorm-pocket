package com.dorm.modules.admin.dto.management.inventory;

import com.dorm.business.inventory.model.InventoryManagementModels.*;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.ZoneOffset;

public final class AdminInventoryDtos {
    private AdminInventoryDtos() {}

    @Schema(description = "人工库存调整；不包含请求键，不允许修改占用数")
    public record Adjust(
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") @Schema(description = "规格ID，正整数十进制字符串") String variantId,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) @Schema(description = "人员读取时的实存，0至2147483647") Integer expectedOnHandQuantity,
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) @Schema(description = "目标实存，不得小于最新占用；补货必须大于预期实存") Integer targetOnHandQuantity,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Pattern(regexp = "restock|adjust") @Schema(description = "restock补货、adjust盘点", allowableValues = {"restock", "adjust"}) String kind,
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 240) @Schema(description = "必填原因，1至240字符") String reason) {
        public Adjustment toDomain() {
            return new Adjustment(AdminManagementInputs.id(variantId, "variantId"), expectedOnHandQuantity,
                    targetOnHandQuantity, kind, reason);
        }
    }

    @Schema(description = "当前规格库存，含停用商品/规格")
    public record Balance(
            @Schema(description = "规格ID字符串") String variantId,
            @Schema(description = "商品ID字符串") String productId,
            @Schema(description = "当前商品名称") String productName,
            @Schema(description = "当前规格名称") String variantName,
            @Schema(description = "商品状态", allowableValues = {"draft", "active", "inactive"}) String productStatus,
            @Schema(description = "规格是否启用") boolean enabled,
            @Schema(description = "实存，非负整数") int onHandQuantity,
            @Schema(description = "已占用，0至实存") int reservedQuantity,
            @Schema(description = "可售，实存减占用") int availableQuantity,
            @Schema(description = "规格UTC更新时间") Instant updatedAt) {
        public static Balance from(VariantBalance row) {
            return new Balance(Long.toString(row.variantId()), Long.toString(row.productId()), row.productName(),
                    row.variantName(), row.productStatus(), row.enabled(), row.onHandQuantity(), row.reservedQuantity(),
                    row.onHandQuantity() - row.reservedQuantity(), row.updatedAt().toInstant(ZoneOffset.UTC));
        }
    }

    @Schema(description = "applied为本次调整；unchanged只代表目标已达到，不能证明原请求已成功")
    public record Adjusted(
            @Schema(description = "调整结果", allowableValues = {"applied", "unchanged"}) String status,
            @Schema(description = "最新库存余额") Balance balance,
            @Schema(description = "仅applied返回本次真实流水ID；unchanged为空", nullable = true) String movementId) {
        public static Adjusted from(AdjustmentResult result) {
            return new Adjusted(result.status(), Balance.from(result.balance()),
                    result.movementId() == null ? null : result.movementId().toString());
        }
    }

    @Schema(description = "只读库存账本；商品规格名称为当前资料，增减量和余额为发生时事实")
    public record StockMovement(
            @Schema(description = "流水ID字符串") String id,
            @Schema(description = "规格ID字符串") String variantId,
            @Schema(description = "商品ID字符串") String productId,
            @Schema(description = "当前商品名称") String productName,
            @Schema(description = "当前规格名称") String variantName,
            @Schema(description = "关联订单ID；人工补货/盘点为空", nullable = true) String orderId,
            @Schema(description = "变动类型", allowableValues = {"restock", "adjust", "reserve", "release", "sale"}) String kind,
            @Schema(description = "实存变化量，带符号整数") int onHandDelta,
            @Schema(description = "占用变化量，带符号整数") int reservedDelta,
            @Schema(description = "变动后实存") int onHandAfter,
            @Schema(description = "变动后占用") int reservedAfter,
            @Schema(description = "变动原因") String reason,
            @Schema(description = "稳定操作主体：admin:人员ID、customer:客户ID或system:任务名") String actorRef,
            @Schema(description = "操作账户；无账号客户显示昵称，系统处理显示业务名称") String actorName,
            @Schema(description = "UTC发生时间") Instant createdAt) {
        public static StockMovement from(Movement row) {
            return new StockMovement(Long.toString(row.id()), Long.toString(row.variantId()), Long.toString(row.productId()),
                    row.productName(), row.variantName(), row.orderId() == null ? null : row.orderId().toString(), row.kind(),
                    row.onHandDelta(), row.reservedDelta(), row.onHandAfter(), row.reservedAfter(), row.reason(), row.actorRef(), row.actorName(),
                    row.createdAt().toInstant(ZoneOffset.UTC));
        }
    }
}
