package com.dorm.business.payment.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.payment.entity.PaymentEntity;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.model.PaymentOrderRow;

import org.springframework.stereotype.Service;

/** Payment accounting queries shared with refund workflows. */
@Service
public class PaymentAccountingService {
    private final PaymentMapper mapper;

    public PaymentAccountingService(PaymentMapper mapper) {
        this.mapper = mapper;
    }

    public PaymentOrderRow order(long orderId) {
        return mapper.order(orderId);
    }

    /** Joins the caller's transaction and keeps the existing group-before-order lock sequence. */
    public PaymentOrderRow lockOrderWithGroup(long orderId) {
        PaymentOrderRow reference = mapper.order(orderId);
        if (reference == null) {
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        }
        if (reference.groupId() != null) {
            mapper.lockGroup(reference.groupId());
        }
        PaymentOrderRow locked = mapper.lockOrder(orderId);
        if (locked == null) {
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        }
        return locked;
    }

    /** Called after the group/order locks, within the existing caller-owned transaction. */
    public PaymentEntity lockPayment(long paymentId) {
        return mapper.lockPayment(paymentId);
    }
}
