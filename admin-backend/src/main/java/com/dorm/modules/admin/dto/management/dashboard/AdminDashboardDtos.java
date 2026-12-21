package com.dorm.modules.admin.dto.management.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

public final class AdminDashboardDtos {
    private AdminDashboardDtos() {}

    @Schema(description = "只包含当前获授权的待办指标")
    public record Todos(List<Todo> items) {}

    public record Todo(@Schema(description = "稳定键：preparing、delivering、soldOut、paymentProcessing、refundPendingReview、refundApproved、refundProcessing、refundFailed") String key,
            @Schema(description = "中文标题") String title, @Schema(description = "实时数据库条数") long count,
            @Schema(description = "已实现后台页面路径") String path,
            @Schema(description = "页面筛选字符串键值") Map<String, String> query) {}
}
