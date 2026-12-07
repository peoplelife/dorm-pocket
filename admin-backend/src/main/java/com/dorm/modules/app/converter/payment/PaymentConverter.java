package com.dorm.modules.app.converter.payment;

import com.dorm.business.payment.model.PaymentModels;
import com.dorm.modules.app.dto.payment.AppPaymentDtos;

public final class PaymentConverter {
    private PaymentConverter() {}

    public static AppPaymentDtos.Launch toResponse(PaymentModels.Launch value) {
        if (value == null) return null;
        return new AppPaymentDtos.Launch(
                value.type(),
                value.appId(),
                value.partnerId(),
                value.prepayId(),
                value.packageValue(),
                value.nonceStr(),
                value.timeStamp(),
                value.sign(),
                value.orderString(),
                value.redirectUrl());
    }

    public static AppPaymentDtos.PaymentResponse toResponse(PaymentModels.PaymentResponse value) {
        if (value == null) return null;
        return new AppPaymentDtos.PaymentResponse(
                value.paymentId(),
                value.orderId(),
                value.status(),
                value.scene(),
                value.amountCents(),
                value.expiresAt(),
                toResponse(value.launch()));
    }

    public static AppPaymentDtos.PreparedPayment toResponse(PaymentModels.PreparedPayment value) {
        if (value == null) return null;
        return new AppPaymentDtos.PreparedPayment(toResponse(value.response()), value.created());
    }

    public static AppPaymentDtos.PaymentStatusResponse toResponse(
            PaymentModels.PaymentStatusResponse value) {
        if (value == null) return null;
        return new AppPaymentDtos.PaymentStatusResponse(
                value.id(),
                value.orderId(),
                value.scene(),
                value.status(),
                value.requestedAmountCents(),
                value.receivedAmountCents(),
                value.succeededAt(),
                value.expiresAt(),
                value.isAcceptedForOrder(),
                value.canStartNewPayment());
    }
}
