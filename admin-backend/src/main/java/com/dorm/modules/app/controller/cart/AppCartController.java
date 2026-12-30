package com.dorm.modules.app.controller.cart;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.cart.AppCartDtos;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.cart.AppCartService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app/cart")
@Tag(name = "App购物袋")
public class AppCartController {
    private final AppCartService service;

    public AppCartController(AppCartService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "CA01 查询本人购物袋与最新规格状态")
    public Result<AppCartDtos.Snapshot> list(HttpServletRequest request) {
        return Result.ok(service.list(AppIdentity.customerId()), AppWeb.trace(request));
    }

    @PostMapping("/items")
    @Operation(summary = "CA02 单项或整组增量加购")
    public Result<AppCartDtos.Snapshot> add(@RequestBody AppCartDtos.AddRequest input, HttpServletRequest request) {
        return Result.ok(com.dorm.modules.app.service.assistant.AssistantObservability.cart(
                request.getHeader("X-Assistant-Conversation-Id"),
                request.getHeader("X-Assistant-Message-Id"), request.getHeader("X-Assistant-Action"),
                AppWeb.trace(request), input, () -> service.add(AppIdentity.customerId(), input)), AppWeb.trace(request));
    }

    @PutMapping("/items/{variantId}")
    @Operation(summary = "CA03 修改本人购物袋某规格数量")
    public Result<AppCartDtos.Snapshot> quantity(@PathVariable("variantId") String variantId,
            @RequestBody AppCartDtos.QuantityRequest input, HttpServletRequest request) {
        return Result.ok(service.quantity(AppIdentity.customerId(), BusinessIds.parse(variantId), input), AppWeb.trace(request));
    }

    @PutMapping("/selection")
    @Operation(summary = "CA04 单项或批量设置购物袋勾选状态")
    public Result<AppCartDtos.Snapshot> selection(@RequestBody AppCartDtos.SelectionRequest input, HttpServletRequest request) {
        return Result.ok(service.selection(AppIdentity.customerId(), input), AppWeb.trace(request));
    }

    @DeleteMapping("/items")
    @Operation(summary = "CA05 单项或批量移除本人购物袋商品")
    public Result<AppCartDtos.Snapshot> delete(@RequestBody AppCartDtos.DeleteRequest input, HttpServletRequest request) {
        return Result.ok(service.delete(AppIdentity.customerId(), input), AppWeb.trace(request));
    }
}
