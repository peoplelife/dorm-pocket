package com.dorm.business.order.service;

import com.dorm.business.order.mapper.OrderMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Order state writes participating in a caller-owned transaction after its order lock. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class OrderLifecycleService {
    private final OrderMapper mapper;

    public OrderLifecycleService(OrderMapper mapper) {
        this.mapper = mapper;
    }

    public int acceptPayment(
            long orderId, long paymentId, LocalDateTime paidAt, LocalDateTime now) {
        return mapper.accept(orderId, paymentId, paidAt, now);
    }

    public int completeDelivery(long orderId, LocalDateTime now) {
        return mapper.completeOrder(orderId, now);
    }

    public int closeAfterRefund(long orderId, LocalDateTime now) {
        return mapper.closeRefundedOrder(orderId, now);
    }
}
