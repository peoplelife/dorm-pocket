package com.dorm.business.payment.gateway;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import java.util.List;

/** Payment options for checkout only. No credentials, charge or simulated payment result. */
public final class DisabledPaymentGateway implements PaymentGateway {
    @Override
    public List<String> scenes(String clientType) {
        if ("h5".equals(clientType)) return List.of("wechat_h5", "alipay_wap");
        if ("ios".equals(clientType) || "android".equals(clientType))
            return List.of("wechat_app", "alipay_app");
        return List.of();
    }

    @Override
    public void requireConfigured() {
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE, "支付暂未接入，请稍后再试");
    }

    @Override
    public PaymentResult start(PaymentCommand command) {
        throw unavailable();
    }

    @Override
    public PaymentResult query(PaymentCommand command) {
        throw unavailable();
    }

    @Override
    public PaymentResult close(PaymentCommand command) {
        throw unavailable();
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        throw unavailable();
    }

    @Override
    public RefundResult queryRefund(RefundCommand command) {
        throw unavailable();
    }
}
