package com.dorm.modules.app.controller.shop;

import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.shop.AppShopDtos;
import com.dorm.modules.app.service.shop.AppShopService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app/shop")
@Tag(name = "App店铺")
public class AppShopController {
    private final AppShopService service;

    public AppShopController(AppShopService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "SH01 读取店铺、配送费用及当前端支付能力")
    public Result<AppShopDtos.ShopResponse> shop(
            @RequestHeader(name = "X-Client-Type", defaultValue = "h5") String client,
            HttpServletRequest request) {
        return Result.ok(service.shop(client), AppWeb.trace(request));
    }
}
