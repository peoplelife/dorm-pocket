package com.dorm.business.refund.service;

import com.dorm.business.refund.mapper.RefundMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Admits anomalous receipts for refund under the existing order and payment locks. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class SystemRefundService {
    private final RefundMapper mapper;

    public SystemRefundService(RefundMapper mapper) {
        this.mapper = mapper;
    }

    public void ensureCreated(long orderId, long paymentId, int amount, LocalDateTime now) {
        if (mapper.systemRefund(paymentId) == null) {
            mapper.createSystemRefund(orderId, paymentId, amount, now);
        }
    }
}
