package com.dorm.business.group.model;

import java.time.LocalDateTime;
import java.util.List;

public final class GroupManagementModels {
    private GroupManagementModels() {}
    public record Query(Long id, Long ownerCustomerId, String status, LocalDateTime createdFrom,
                        LocalDateTime createdTo, int page, int pageSize) {}
    public record GroupRow(long id, long ownerCustomerId, String status, int minMembers, int maxMembers,
                           int memberCount, Long orderId, LocalDateTime expiresAt, LocalDateTime createdAt,
                           LocalDateTime updatedAt, long version, String invitationCode, String buildingName,
                           String room, String recipientName, String recipientPhone) {}
    public record MemberRow(long id, long customerId, String nickname, String phone, LocalDateTime joinedAt, LocalDateTime leftAt) {}
    public record ItemRow(long id, long memberId, long customerId, long variantId, int quantity,
                          String productName, String variantName, int priceCents, Integer groupPriceCents) {}
    public record Detail(GroupRow group, List<MemberRow> members, List<ItemRow> items,
                         boolean membersTruncated, boolean itemsTruncated) {}
    public record Page(List<GroupRow> list, int page, int pageSize, long total) {}
}
