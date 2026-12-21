package com.dorm.modules.app.controller.refund;

import static com.dorm.modules.app.dto.refund.AppRefundDtos.*;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.refund.AppRefundService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App售后", description = "付款人提交人工审核申请及查看实际渠道退款进度")
public class AppRefundController {
    private final AppRefundService service;

    public AppRefundController(AppRefundService service) {
        this.service = service;
    }

    @PostMapping("/orders/{orderId}/refund-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "RF01 提交退款申请", description = "仅原订单付款人，服务端计算剩余可退金额；已有在途申请不能重复创建")
    public Result<RefundCreated> create(
            @PathVariable("orderId") String orderId,
            @Valid @RequestBody CreateRefundRequest body,
            HttpServletRequest request) {
        return Result.ok(
                service.create(AppIdentity.customerId(), BusinessIds.parse(orderId), body.reason()),
                AppWeb.trace(request));
    }

    @GetMapping("/refund-requests/{refundRequestId}")
    @Operation(summary = "RF02 查询退款处理进度", description = "仅订单付款人可查看，包括系统创建的异常收款退款；申请成功不等于退款成功")
    public Result<RefundDetail> detail(
            @PathVariable("refundRequestId") String refundRequestId, HttpServletRequest request) {
        return Result.ok(
                service.detail(AppIdentity.customerId(), BusinessIds.parse(refundRequestId)),
                AppWeb.trace(request));
    }
}
