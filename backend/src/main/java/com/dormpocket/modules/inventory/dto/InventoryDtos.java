package com.dormpocket.modules.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record InventoryItem(
            @Schema(title = "商品规格 ID", description = "十进制字符串", example = "201") String skuId,
            @Schema(title = "商品名称", description = "规格所属商品的当前名称") String productName,
            @Schema(title = "规格名称", description = "当前口味、包装或其他规格名称") String specName,
            @Schema(title = "实际库存", description = "当前库存总量，含订单占用量") int stockOnHand,
            @Schema(title = "占用库存", description = "已被订单锁定、尚未扣减的数量") int stockReserved,
            @Schema(title = "可用库存", description = "实际库存减去占用库存") int availableStock) {}

    public record AdjustmentInput(
            @NotNull @Schema(title = "实际库存变化量", description = "非零整数，正数增加，负数减少", example = "5") Integer onHandDelta,
            @NotNull @Schema(title = "调整原因", description = "去除首尾空白后 1～240 个字符", example = "到货补货") String reason) {}

    public record Adjustment(
            @Schema(title = "库存流水 ID", description = "本次调整的流水 ID，幂等重试返回原 ID") String movementId,
            @Schema(title = "商品规格 ID", description = "调整对象的十进制字符串 ID") String skuId,
            @Schema(title = "实际库存", description = "返回时的当前库存总量") int stockOnHand,
            @Schema(title = "占用库存", description = "返回时的订单占用数量") int stockReserved) {}

    public record Movement(
            @Schema(title = "库存流水 ID", description = "十进制字符串") String id,
            @Schema(title = "流水类型", description = "订单占用、扣减、释放、人工调整或退回",
                    allowableValues = {"reserve", "commit", "release", "adjust", "restock"}) String movementType,
            @Schema(title = "实际库存变化量", description = "库存总量的有符号变化量") int onHandDelta,
            @Schema(title = "占用库存变化量", description = "订单占用量的有符号变化量") int reservedDelta,
            @Schema(title = "变动原因", description = "经营者填写或系统生成的说明") String reason,
            @Schema(title = "操作者用户 ID", description = "十进制字符串，系统操作可能为 null") String actorUserId,
            @Schema(title = "变动时间", description = "UTC ISO 8601 时间") Instant createdAt) {}
}
