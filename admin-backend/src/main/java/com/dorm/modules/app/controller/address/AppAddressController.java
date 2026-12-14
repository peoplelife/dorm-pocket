package com.dorm.modules.app.controller.address;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.address.AppAddressDtos;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.address.AppAddressService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/app/account/addresses")
@Tag(name = "App收货地址")
public class AppAddressController {
    private final AppAddressService service;

    public AppAddressController(AppAddressService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "AD02 本人收货地址")
    public Result<List<AppAddressDtos.AddressResponse>> list(HttpServletRequest request) {
        return Result.ok(service.list(AppIdentity.customerId()), AppWeb.trace(request));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "AD03 新增自由填写的收货地址")
    public Result<AppAddressDtos.AddressResponse> create(
            @RequestBody AppAddressDtos.CreateRequest input, HttpServletRequest request) {
        return Result.ok(service.create(AppIdentity.customerId(), input), AppWeb.trace(request));
    }

    @PatchMapping("/{addressId}")
    @Operation(summary = "AD04 局部修改本人地址及默认状态")
    public Result<AppAddressDtos.AddressResponse> patch(
            @PathVariable("addressId") String addressId,
            @RequestBody AppAddressDtos.PatchRequest input,
            HttpServletRequest request) {
        return Result.ok(
                service.patch(AppIdentity.customerId(), BusinessIds.parse(addressId), input),
                AppWeb.trace(request));
    }

    @DeleteMapping("/{addressId}")
    @Operation(summary = "AD05 删除本人地址，重复删除成功")
    public Result<Void> delete(@PathVariable("addressId") String addressId, HttpServletRequest request) {
        service.delete(AppIdentity.customerId(), BusinessIds.parse(addressId));
        return Result.ok(null, AppWeb.trace(request));
    }
}
