package com.dorm.modules.app.service.refund;

import com.dorm.business.refund.service.RefundService;
import com.dorm.modules.app.converter.refund.RefundConverter;
import com.dorm.modules.app.dto.refund.AppRefundDtos;

import org.springframework.stereotype.Service;

@Service
public class AppRefundService {
    private final RefundService refunds;

    public AppRefundService(RefundService refunds) {
        this.refunds = refunds;
    }

    public AppRefundDtos.RefundCreated create(long customer, long order, String reason) {
        return RefundConverter.toResponse(refunds.create(customer, order, reason));
    }

    public AppRefundDtos.RefundDetail detail(long customer, long request) {
        return RefundConverter.toResponse(refunds.detail(customer, request));
    }
}
