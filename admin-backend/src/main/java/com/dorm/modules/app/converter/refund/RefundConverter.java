package com.dorm.modules.app.converter.refund;

import com.dorm.business.refund.model.RefundModels;
import com.dorm.modules.app.dto.refund.AppRefundDtos;

public final class RefundConverter {
    private RefundConverter() {}

    public static AppRefundDtos.RefundCreated toResponse(RefundModels.RefundCreated value) {
        if (value == null) return null;
        return new AppRefundDtos.RefundCreated(
                value.refundRequestId(), value.status(), value.amountCents(), value.createdAt());
    }

    public static AppRefundDtos.RefundTransaction toResponse(RefundModels.RefundTransaction value) {
        if (value == null) return null;
        return new AppRefundDtos.RefundTransaction(
                value.id(),
                value.amountCents(),
                value.status(),
                value.createdAt(),
                value.succeededAt());
    }

    public static AppRefundDtos.RefundDetail toResponse(RefundModels.RefundDetail value) {
        if (value == null) return null;
        return new AppRefundDtos.RefundDetail(
                value.id(),
                value.orderId(),
                value.source(),
                value.reason(),
                value.amountCents(),
                value.refundedAmountCents(),
                value.status(),
                value.statusMessage(),
                value.reviewNote(),
                value.createdAt(),
                value.reviewedAt(),
                value.transactions() == null
                        ? null
                        : value.transactions().stream().map(RefundConverter::toResponse).toList());
    }
}
