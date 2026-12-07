package com.dorm.modules.app.service.payment;

import com.dorm.business.payment.service.PaymentService;
import com.dorm.modules.app.converter.payment.PaymentConverter;
import com.dorm.modules.app.dto.payment.AppPaymentDtos;

import org.springframework.stereotype.Service;

@Service
public class AppPaymentService {
    private final PaymentService payments;

    public AppPaymentService(PaymentService payments) {
        this.payments = payments;
    }

    public AppPaymentDtos.PreparedPayment create(
            long customer, long order, String client, String scene) {
        return PaymentConverter.toResponse(payments.create(customer, order, client, scene));
    }

    public AppPaymentDtos.PaymentStatusResponse confirm(long customer, long payment, String password) {
        return PaymentConverter.toResponse(payments.confirm(customer, payment, password));
    }

    public AppPaymentDtos.PaymentStatusResponse status(long customer, long payment) {
        return PaymentConverter.toResponse(payments.status(customer, payment));
    }
}
