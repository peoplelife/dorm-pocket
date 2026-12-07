package com.dorm.modules.app.controller.group;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.group.AppGroupDtos;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.group.AppGroupService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App宿舍拼单")
public class AppGroupController {
    private final AppGroupService service;

    public AppGroupController(AppGroupService service) {
        this.service = service;
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "GR01 按本人地址发起拼单")
    public Result<AppGroupDtos.Created> create(
            @Valid @RequestBody AppGroupDtos.CreateRequest input, HttpServletRequest request) {
        return Result.ok(
                service.create(AppIdentity.customerId(), BusinessIds.parse(input.addressId())),
                AppWeb.trace(request));
    }

    @GetMapping("/groups/{groupId}")
    @Operation(summary = "GR02 在团成员读取拼单清单")
    public Result<AppGroupDtos.Detail> detail(
            @PathVariable String groupId,
            @RequestHeader(name = "X-Client-Type", defaultValue = "h5") String client,
            HttpServletRequest request) {
        return Result.ok(
                service.detail(AppIdentity.customerId(), BusinessIds.parse(groupId), client),
                AppWeb.trace(request));
    }

    @GetMapping("/group-invitations/{invitationCode}")
    @Operation(summary = "GR03 限流读取公开邀请摘要")
    public Result<AppGroupDtos.Invitation> invitation(
            @PathVariable String invitationCode, HttpServletRequest request) {
        return Result.ok(
                service.invitation(invitationCode, request.getRemoteAddr()), AppWeb.trace(request));
    }

    @PostMapping("/group-invitations/{invitationCode}/join")
    @Operation(summary = "GR04 当前客户加入拼单")
    public Result<AppGroupDtos.Joined> join(
            @PathVariable String invitationCode, HttpServletRequest request) {
        return Result.ok(
                service.join(AppIdentity.customerId(), invitationCode), AppWeb.trace(request));
    }

    @PutMapping("/groups/{groupId}/items/{variantId}")
    @Operation(summary = "GR05 设置本人选购的绝对数量")
    public Result<AppGroupDtos.Changed> quantity(
            @PathVariable String groupId,
            @PathVariable String variantId,
            @Valid @RequestBody AppGroupDtos.QuantityRequest input,
            HttpServletRequest request) {
        return Result.ok(
                service.quantity(
                        AppIdentity.customerId(),
                        BusinessIds.parse(groupId),
                        BusinessIds.parse(variantId),
                        input.quantity()),
                AppWeb.trace(request));
    }

    @DeleteMapping("/groups/{groupId}/membership")
    @Operation(summary = "GR06 非发起成员退出开放拼单")
    public Result<Void> leave(@PathVariable String groupId, HttpServletRequest request) {
        service.leave(AppIdentity.customerId(), BusinessIds.parse(groupId));
        return Result.ok(null, AppWeb.trace(request));
    }

    @PostMapping("/groups/{groupId}/cancel")
    @Operation(summary = "GR07 发起人取消开放拼单")
    public Result<AppGroupDtos.Cancelled> cancel(
            @PathVariable String groupId, HttpServletRequest request) {
        return Result.ok(
                service.cancel(AppIdentity.customerId(), BusinessIds.parse(groupId)),
                AppWeb.trace(request));
    }
}
