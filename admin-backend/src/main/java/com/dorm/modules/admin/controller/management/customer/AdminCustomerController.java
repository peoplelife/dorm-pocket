package com.dorm.modules.admin.controller.management.customer;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.customer.AdminCustomerDtos.*;
import com.dorm.modules.admin.service.management.customer.AdminCustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@Validated
@RequestMapping("/v1/admin/customers")
@Tag(name = "经营客户", description = "客户与后台账号分离；默认脱敏，无账号凭据")
public class AdminCustomerController {
    private final AdminCustomerService customers;
    public AdminCustomerController(AdminCustomerService customers) { this.customers = customers; }
    @GetMapping
    @Permission("customer:read")
    @Operation(summary = "U01 客户列表", description = "按账号/昵称、状态及注册时间分页，手机号默认脱敏。")
    public Result<AdminPage<CustomerSummary>> list(
            @Parameter(description = "精确客户ID，可省略") @RequestParam(name = "id", required = false) String id,
            @Parameter(description = "账号或昵称包含匹配，最多80字符") @RequestParam(name = "keyword", required = false) @Size(max = 80) String keyword,
            @Parameter(description = "active/disabled，可省略") @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "UTC注册开始时间，可省略") @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "UTC注册结束时间，可省略") @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @Parameter(description = "页码默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(customers.list(id, keyword, status, from, to, page, size), trace);
    }
    @GetMapping("/{id}")
    @Permission("customer:read")
    @Operation(summary = "U02 客户脱敏详情", description = "有实时orders:read/group:read时才附最新最多5条关联摘要，不返回地址簿、哈希、令牌或验证码。")
    public Result<CustomerDetail> detail(
            @Parameter(description = "客户ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(customers.detail(actor, id), trace);
    }
    @PutMapping("/{id}/status")
    @Permission({"customer:status", "customer:read"})
    @Operation(summary = "U03 调整客户启用状态", description = "锁客户并比较版本，禁用同事务撤销全部旧会话；启用不复活旧会话，不改交易及手机号/密码。")
    public Result<CustomerDetail> status(
            @Parameter(description = "客户ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody StatusChange input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String trace) {
        return Result.ok(customers.setStatus(actor, id, input), trace);
    }
}
