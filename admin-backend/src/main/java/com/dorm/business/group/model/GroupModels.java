package com.dorm.business.group.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class GroupModels {
    private GroupModels() {}

    public record Created(String groupId, String version, Instant expiresAt) {}

    public record Joined(String groupId, String version, Instant joinedAt) {}

    public record Changed(String groupId, String version, String variantId, int quantity) {}

    public record Cancelled(String groupId, String status, String version) {}

    public record Address(
            String buildingName, String room, String recipientName, String recipientPhone) {}

    public record Member(String customerId, String nickname, boolean isHost, Instant joinedAt) {}

    public record Item(
            String memberId,
            String selectedByCustomerId,
            String selectedByNickname,
            String variantId,
            String productName,
            String variantName,
            String coverImageUrl,
            int quantity,
            Integer unitPriceCents,
            Integer payableUnitPriceCents,
            int availableQuantity,
            String availability) {}

    public record Money(
            int itemsAmountCents, int discountCents, int deliveryFeeCents, int totalCents) {}

    public record Summary(
            String id, String status, boolean isHost, String hostNickname,
            String buildingName, String room, int minMembers, int maxMembers, int memberCount,
            Instant expiresAt, Instant createdAt, String orderId, int itemCount,
            List<String> previewImageUrls, Money money) {}

    public record Page(List<Summary> items, int page, int pageSize, long total) {}

    public record Overview(long groupId, String hostNickname, int memberCount, Long orderId) {}

    public record Detail(
            String id,
            String status,
            String version,
            String hostCustomerId,
            boolean isHost,
            int minMembers,
            int maxMembers,
            int memberCount,
            Instant expiresAt,
            String invitationCode,
            String invitationUrl,
            String orderId,
            Address deliveryAddress,
            List<Member> members,
            List<Item> items,
            Money money,
            List<String> allowedActions) {}

    public record Invitation(
            String hostNickname,
            String buildingName,
            int memberCount,
            int maxMembers,
            String status,
            Instant expiresAt,
            boolean canJoin) {}

    public record MemberView(long id, long customerId, String nickname, LocalDateTime joinedAt) {}

    public record ItemView(
            long groupId,
            long memberId,
            long customerId,
            String nickname,
            long variantId,
            String productName,
            String variantName,
            String coverImageUrl,
            int quantity,
            int priceCents,
            Integer groupPriceCents,
            int availableQuantity,
            boolean variantEnabled,
            String productStatus,
            boolean categoryEnabled) {}
}
