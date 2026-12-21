package com.dorm.business.account.model;

import java.time.LocalDateTime;
import java.util.List;

public final class CustomerManagementModels {
    private CustomerManagementModels() {}
    public record Query(Long id, String keyword, String status, LocalDateTime createdFrom,
                        LocalDateTime createdTo, int page, int pageSize) {}
    public record CustomerRow(long id, String username, String nickname, String phone, String status,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record OrderBrief(long id, String lifecycleStatus, int totalCents, LocalDateTime createdAt) {}
    public record GroupBrief(long id, String status, LocalDateTime createdAt) {}
    public record Detail(CustomerRow customer, List<OrderBrief> recentOrders, List<GroupBrief> recentGroups) {}
    public record Page(List<CustomerRow> list, int page, int pageSize, long total) {}
}
