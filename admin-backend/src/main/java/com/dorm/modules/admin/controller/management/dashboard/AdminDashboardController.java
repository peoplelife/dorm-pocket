package com.dorm.modules.admin.controller.management.dashboard;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.dashboard.AdminDashboardDtos.Todos;
import com.dorm.modules.admin.service.management.dashboard.AdminDashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/dashboard")
@Tag(name = "经营待办", description = "按当前实时权限返回可访问的数据库事实")
public class AdminDashboardController {
    private final AdminDashboardService service;

    public AdminDashboardController(AdminDashboardService service) { this.service = service; }

    @GetMapping("/todos")
    @Permission("dashboard:todos:read")
    @Operation(operationId = "adminDashboardTodos", summary = "A02 履约与库存实时待办", description = "没有模块权限时整项省略；查询失败不以0替代。")
    public Result<Todos> todos(@Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.todos(actor), traceId);
    }
}
