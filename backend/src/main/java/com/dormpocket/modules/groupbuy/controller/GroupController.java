package com.dormpocket.modules.groupbuy.controller;

import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.common.web.Ids;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.service.AuthRateLimit;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.CancelGroup;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.CreateGroup;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupBuy;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupInvite;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.InvitePreview;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.Quantity;
import com.dormpocket.modules.groupbuy.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "宿舍拼单", description = "创建、邀请、加入与共享选购")
public class GroupController {
    private final GroupService service;
    private final AuthRateLimit limiter;

    public GroupController(GroupService service, AuthRateLimit limiter) {
        this.service = service;
        this.limiter = limiter;
    }

    @PostMapping("/group-buys")
    @Operation(summary = "创建拼单", description = "创建时保存本人收货地址和拼单规则，发起人自动加入")
    public ResponseEntity<ApiResponse<GroupBuy>> create(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Valid @RequestBody CreateGroup input) {
        GroupBuy group = service.create(principal.userId(), Ids.parse(input.addressId()));
        return ResponseEntity.created(URI.create("/api/v1/group-buys/" + group.id())).body(ApiResponse.ok(group));
    }

    @GetMapping("/group-buys/{groupBuyId}")
    @Operation(summary = "查询拼单详情", description = "仅限当前成员，非发起人无法查看房间号及联系信息")
    public ApiResponse<GroupBuy> detail(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId) {
        return ApiResponse.ok(service.detail(principal.userId(), Ids.parse(groupBuyId)));
    }

    @GetMapping("/group-buys/{groupBuyId}/invite")
    @Operation(summary = "获取拼单邀请", description = "仅限当前成员")
    public ApiResponse<GroupInvite> invite(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId) {
        return ApiResponse.ok(service.invite(principal.userId(), Ids.parse(groupBuyId)));
    }

    @GetMapping("/group-invites/{inviteCode}")
    @Operation(summary = "预览拼单邀请", description = "仅返回加入前可见信息，不返回商品和联系人")
    public ApiResponse<InvitePreview> preview(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "32 位 URL 安全邀请码") @PathVariable String inviteCode,
            @Parameter(hidden = true) HttpServletResponse response) {
        limitInvite(principal, response);
        return ApiResponse.ok(service.preview(inviteCode));
    }

    @PutMapping("/group-invites/{inviteCode}/membership")
    @Operation(summary = "加入拼单", description = "已是当前成员时返回拼单详情，不重复增加人数")
    public ApiResponse<GroupBuy> join(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "32 位 URL 安全邀请码") @PathVariable String inviteCode,
            @Parameter(hidden = true) HttpServletResponse response) {
        limitInvite(principal, response);
        return ApiResponse.ok(service.join(principal.userId(), inviteCode));
    }

    @DeleteMapping("/group-buys/{groupBuyId}/members/me")
    @Operation(summary = "退出拼单", description = "非发起人成员退出时清除本人选购商品")
    public ApiResponse<Void> leave(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId) {
        service.leave(principal.userId(), Ids.parse(groupBuyId));
        return ApiResponse.ok(null);
    }

    @PutMapping("/group-buys/{groupBuyId}/items/{skuId}")
    @Operation(summary = "设置我的选购数量", description = "设定本人 SKU 的总数量，服务端校验拼单累计需求和可售库存")
    public ApiResponse<GroupBuy> setItem(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId,
            @Parameter(description = "商品规格 ID（十进制字符串）", example = "301") @PathVariable String skuId,
            @Valid @RequestBody Quantity input) {
        return ApiResponse.ok(service.setItem(principal.userId(), Ids.parse(groupBuyId), Ids.parse(skuId), input.quantity()));
    }

    @DeleteMapping("/group-buys/{groupBuyId}/items/{skuId}")
    @Operation(summary = "移除我的选购商品", description = "不影响其他成员对同一 SKU 的选择")
    public ApiResponse<Void> deleteItem(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId,
            @Parameter(description = "商品规格 ID（十进制字符串）", example = "301") @PathVariable String skuId) {
        service.deleteItem(principal.userId(), Ids.parse(groupBuyId), Ids.parse(skuId));
        return ApiResponse.ok(null);
    }

    @PostMapping("/group-buys/{groupBuyId}/cancel")
    @Operation(summary = "取消拼单", description = "仅发起人可取消尚未锁定且未过期的拼单")
    public ApiResponse<GroupBuy> cancel(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "拼单 ID（十进制字符串）", example = "101") @PathVariable String groupBuyId,
            @Valid @RequestBody CancelGroup input) {
        return ApiResponse.ok(service.cancel(principal.userId(), Ids.parse(groupBuyId), input.reason()));
    }

    private void limitInvite(SessionPrincipal principal, HttpServletResponse response) {
        limiter.check(response, "group-invite:user:" + principal.userId(), 60);
    }
}
