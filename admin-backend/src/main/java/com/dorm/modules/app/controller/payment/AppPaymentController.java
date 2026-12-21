package com.dorm.modules.app.controller.payment;

import static com.dorm.modules.app.dto.payment.AppPaymentDtos.*;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.security.AppIdentity;
import com.dorm.modules.app.service.payment.AppPaymentService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App支付", description = "服务端创建及查询支付，不接受客户端宣称的付款结果")
public class AppPaymentController {
    private final AppPaymentService service;

    public AppPaymentController(AppPaymentService service) {
        this.service = service;
    }

    @PostMapping("/orders/{orderId}/payments")
    @Operation(summary = "PY01 创建或恢复订单支付", description = "仅付款人；同场景复用原未决支付，不同场景须先确认原单关闭")
    public ResponseEntity<Result<PaymentResponse>> create(
            @PathVariable("orderId") String orderId,
            @RequestHeader("X-Client-Type") String clientType,
            @Valid @RequestBody CreatePaymentRequest body,
            HttpServletRequest request) {
        PreparedPayment result =
                service.create(
                        AppIdentity.customerId(),
                        BusinessIds.parse(orderId),
                        clientType,
                        body.scene());
        return ResponseEntity.status(result.created() ? 201 : 200)
                .body(Result.ok(result.response(), AppWeb.trace(request)));
    }

    @PostMapping("/payments/{paymentId}/confirm")
    @Operation(summary = "PY03 确认付款", description = "仅付款人；按渠道能力确认付款；当前占位渠道仅校验六位数字，不扣钱；真实渠道使用SDK或托管页面授权，重复确认不重复履约")
    public Result<PaymentStatusResponse> confirm(
            @PathVariable("paymentId") String paymentId,
            @Valid @RequestBody PaymentConfirmRequest body,
            HttpServletRequest request) {
        return Result.ok(
                service.confirm(AppIdentity.customerId(), BusinessIds.parse(paymentId), body.password()),
                AppWeb.trace(request));
    }

    @GetMapping("/payments/{paymentId}")
    @Operation(summary = "PY02 查询已核验支付结果", description = "仅付款人；未决支付先在事务外向渠道查单，再应用核验结果，不依赖后台对账开关；已成功/关闭记录仅读取，不因支付截止即假定渠道已关闭")
    public Result<PaymentStatusResponse> status(
            @PathVariable("paymentId") String paymentId, HttpServletRequest request) {
        return Result.ok(
                service.status(AppIdentity.customerId(), BusinessIds.parse(paymentId)),
                AppWeb.trace(request));
    }
}
