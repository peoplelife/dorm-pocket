package com.dorm.business.delivery.service;

import com.dorm.business.delivery.mapper.DeliveryMapper;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.order.service.OrderLifecycleService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Internal fulfilment transitions only. The App cannot mark its own order as delivered. */
@Service
public class DeliveryService {
    private final DeliveryMapper mapper;
    private final OrderLifecycleService orders;

    public DeliveryService(DeliveryMapper mapper, OrderLifecycleService orders) {
        this.mapper = mapper;
        this.orders = orders;
    }

    @Transactional
    public void start(long orderId, String courierName, String courierPhone) {
        startTransition(orderId, courierName, courierPhone);
    }

    @Transactional
    public boolean startManaged(long orderId, String courierName, String courierPhone) {
        return startTransition(orderId, courierName, courierPhone);
    }

    private boolean startTransition(long orderId, String courierName, String courierPhone) {
        if (courierName == null
                || courierName.isBlank()
                || courierName.length() > 80
                || courierPhone == null
                || !courierPhone.trim().matches("(?=(?:[^0-9]*[0-9]){7})[0-9 +()\\-]{7,32}"))
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        lock(orderId);
        String status = mapper.lockDelivery(orderId);
        if ("delivering".equals(status)) return false;
        if (!"preparing".equals(status))
            throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
        if (mapper.start(
                        orderId,
                        courierName.trim(),
                        courierPhone.trim(),
                        LocalDateTime.now(ZoneOffset.UTC))
                != 1) throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
        return true;
    }

    @Transactional
    public void delivered(long orderId) {
        deliveredTransition(orderId);
    }

    @Transactional
    public boolean deliveredManaged(long orderId) {
        return deliveredTransition(orderId);
    }

    private boolean deliveredTransition(long orderId) {
        Long group = mapper.group(orderId);
        if (group != null) mapper.lockGroup(group);
        String lifecycle = mapper.lockOrder(orderId);
        String status = mapper.lockDelivery(orderId);
        if ("completed".equals(lifecycle) && "delivered".equals(status)) return false;
        if (!"processing".equals(lifecycle) || !"delivering".equals(status))
            throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (mapper.delivered(orderId, now) != 1 || orders.completeDelivery(orderId, now) != 1)
            throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
        return true;
    }

    /** Called under the payment transaction's existing order lock. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void prepare(long orderId, LocalDateTime now) {
        if (mapper.delivery(orderId) == null) mapper.createDelivery(orderId, now);
    }

    /** Called after group, order and payment/refund locks in the refund transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public String statusForRefund(long orderId) {
        return mapper.deliveryStatus(orderId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int stopForRefund(long orderId, LocalDateTime now) {
        return mapper.stopDelivery(orderId, now);
    }

    private void lock(long orderId) {
        Long group = mapper.group(orderId);
        if (group != null) mapper.lockGroup(group);
        if (!"processing".equals(mapper.lockOrder(orderId)))
            throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
    }
}
