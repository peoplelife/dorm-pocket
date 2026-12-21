package com.dorm.modules.admin.controller.management.group;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.group.AdminGroupDtos.*;
import com.dorm.modules.admin.service.management.group.AdminGroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@Validated
@RequestMapping("/v1/admin/groups")
@Tag(name = "经营拼单监控", description = "仅只读；completed表示付款认领，不是送达")
public class AdminGroupController {
    private final AdminGroupService groups;
    public AdminGroupController(AdminGroupService groups) { this.groups = groups; }
    @GetMapping
    @Permission("group:read")
    @Operation(summary = "G01 拼单经营列表", description = "按真实阶段及发起客户分页查询，不提供代改成员或强制成团。")
    public Result<AdminPage<GroupSummary>> list(
            @Parameter(description = "精确拼单ID，可省略") @RequestParam(name = "id", required = false) String id,
            @Parameter(description = "发起客户ID，可省略") @RequestParam(name = "ownerCustomerId", required = false) String owner,
            @Parameter(description = "open/locked/completed/expired/cancelled，可省略") @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "UTC创建时间下界，可省略") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "UTC创建时间上界，可省略") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @Parameter(description = "页码默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(groups.list(id, owner, status, from, to, page, size), trace);
    }
    @GetMapping("/{id}")
    @Permission("group:read")
    @Operation(summary = "G02 拼单经营详情", description = "收货/规则快照、成员及各人当前选购；额外group:invite:read提供邀请码，orders:privacy:read提供完整收货与成员手机。")
    public Result<GroupDetail> detail(
            @Parameter(description = "拼单ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(groups.detail(actor, id), trace);
    }
}
