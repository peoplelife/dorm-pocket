package com.dorm.business.delivery.model;

import java.time.LocalDateTime;

public final class DeliveryManagementModels {
    private DeliveryManagementModels() {}

    public record Filter(String status, String orderNo, String buildingName,
            LocalDateTime createdFrom, LocalDateTime createdTo) {}
}
