package com.dormpocket.modules.store.controller;

import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.common.web.Ids;
import com.dormpocket.modules.store.dto.StoreDtos.ServiceLocation;
import com.dormpocket.modules.store.dto.StoreDtos.StoreInfo;
import com.dormpocket.modules.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "店铺与配送范围")
public class StoreController {
    private final StoreService store;

    public StoreController(StoreService store) {
        this.store = store;
    }

    @GetMapping("/store")
    @Operation(summary = "查询店铺营业与配送规则")
    public ApiResponse<StoreInfo> info(
            @Parameter(name = "serviceLocationId", description = "待校验的服务位置，十进制字符串 ID", example = "1")
            @RequestParam(name = "serviceLocationId", required = false) String locationId
    ) {
        return ApiResponse.ok(store.info(locationId == null ? null : Ids.parse(locationId)));
    }

    @GetMapping("/service-locations")
    @Operation(summary = "列出可配送位置")
    public ApiResponse<List<ServiceLocation>> serviceLocations() {
        return ApiResponse.ok(store.serviceLocations());
    }
}
