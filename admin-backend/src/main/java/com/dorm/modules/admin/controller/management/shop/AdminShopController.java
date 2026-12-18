package com.dorm.modules.admin.controller.management.shop;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.shop.AdminShopDtos.Shop;
import com.dorm.modules.admin.dto.management.shop.AdminShopDtos.Update;
import com.dorm.modules.admin.service.management.shop.AdminShopService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/shop")
@Tag(name = "经营店铺设置", description = "全天营业的店铺白名单配置，不包含渠道凭据")
public class AdminShopController {
    private final AdminShopService service;

    public AdminShopController(AdminShopService service) { this.service = service; }

    @GetMapping
    @Permission("shop:settings:read")
    @Operation(operationId = "adminShopSettings", summary = "S01 读取店铺设置及并发版本")
    public Result<Shop> settings(@Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.settings(), traceId);
    }

    @PatchMapping
    @Permission("shop:settings:update")
    @Operation(operationId = "adminShopUpdate", summary = "S02 保存店铺白名单配置", description = "完整提交白名单字段，以expectedUpdatedAt拒绝覆盖其他经营者的新保存；成功与审计一致提交。")
    public Result<Shop> update(@Valid @RequestBody Update request,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME) String traceId) {
        return Result.ok(service.update(actor, request), traceId);
    }
}
