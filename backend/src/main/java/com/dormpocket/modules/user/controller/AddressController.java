package com.dormpocket.modules.user.controller;

import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.common.web.Ids;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.user.dto.AddressModels.Address;
import com.dormpocket.modules.user.dto.AddressModels.AddressInput;
import com.dormpocket.modules.user.dto.AddressModels.AddressPatch;
import com.dormpocket.modules.user.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/addresses")
@Tag(name = "我的收货地址", description = "仅限访问和修改当前账号的地址")
public class AddressController {

    private final AddressService service;

    public AddressController(AddressService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "查询我的收货地址")
    public ApiResponse<List<Address>> list(@Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal) {
        return ApiResponse.ok(service.list(principal.userId()));
    }

    @PostMapping
    @Operation(summary = "新建收货地址")
    public ResponseEntity<ApiResponse<Address>> create(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Valid @RequestBody AddressInput request) {
        Address address = service.create(principal.userId(), request);
        return ResponseEntity.created(URI.create("/api/v1/me/addresses/" + address.id())).body(ApiResponse.ok(address));
    }

    @PatchMapping("/{addressId}")
    @Operation(summary = "局部修改收货地址", description = "省略字段保持原值，只有房间号可用 null 清除")
    public ApiResponse<Address> patch(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "收货地址 ID（十进制字符串）", example = "201") @PathVariable String addressId,
            @Valid @RequestBody AddressPatch request) {
        return ApiResponse.ok(service.patch(principal.userId(), Ids.parse(addressId), request));
    }

    @DeleteMapping("/{addressId}")
    @Operation(summary = "删除收货地址", description = "删除后不影响已保存的订单和拼单地址快照")
    public ApiResponse<Void> delete(
            @Parameter(hidden = true) @AuthenticationPrincipal SessionPrincipal principal,
            @Parameter(description = "收货地址 ID（十进制字符串）", example = "201") @PathVariable String addressId) {
        service.delete(principal.userId(), Ids.parse(addressId));
        return ApiResponse.ok(null);
    }
}
