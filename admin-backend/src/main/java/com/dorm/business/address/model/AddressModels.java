package com.dorm.business.address.model;

import java.time.Instant;
import java.util.Set;

public final class AddressModels {
    private AddressModels() {}

    public record AddressResponse(
            String id,
            String buildingName,
            String room,
            String recipientName,
            String recipientPhone,
            boolean isDefault,
            Instant createdAt,
            Instant updatedAt) {}

    public record CreateRequest(
            String buildingName,
            String room,
            String recipientName,
            String recipientPhone,
            boolean isDefault) {}

    public record PatchRequest(
            String buildingName,
            String room,
            String recipientName,
            String recipientPhone,
            Boolean isDefault,
            Set<String> changedFields) {}
}
