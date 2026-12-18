package com.dorm.business.inventory.model;

import java.time.LocalDateTime;

public final class InventoryManagementModels {
    private InventoryManagementModels() {}

    public record VariantFilter(Long variantId, Long productId, String keyword, Boolean soldOut) {}

    public record VariantBalance(long variantId, long productId, String productName, String variantName,
            String productStatus, boolean enabled, int onHandQuantity, int reservedQuantity, LocalDateTime updatedAt) {}

    public record Adjustment(long variantId, int expectedOnHandQuantity, int targetOnHandQuantity, String kind, String reason) {}

    public record AdjustmentResult(String status, VariantBalance balance, Long movementId) {}

    public record MovementFilter(Long variantId, Long orderId, String actorRef, String kind,
            LocalDateTime createdFrom, LocalDateTime createdTo) {}

    public record Movement(long id, long variantId, long productId, String productName, String variantName,
            Long orderId, String kind, int onHandDelta, int reservedDelta, int onHandAfter,
            int reservedAfter, String reason, String actorRef, String adminUsername, String customerUsername,
            String customerNickname, LocalDateTime createdAt) {
        public String actorName() {
            return switch (actorRef) {
                case "system:order" -> "订单自动处理";
                case "system:app-seed" -> "初始化入库";
                default -> adminUsername != null ? adminUsername
                        : customerUsername != null ? customerUsername
                        : customerNickname != null ? customerNickname : actorRef;
            };
        }
    }
}
