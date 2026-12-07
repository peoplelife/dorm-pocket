package com.dormpocket.modules.order.service;

import com.dormpocket.modules.order.mapper.OrderMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpiry {
    private final OrderMapper mapper;
    private final OrderService orders;
    public OrderExpiry(OrderMapper mapper, OrderService orders) { this.mapper=mapper; this.orders=orders; }

    @Scheduled(fixedDelayString = "${dormpocket.order.expiry-delay-ms:30000}", initialDelay = 30000)
    public void closeExpired() {
        for (long id:mapper.expired()) orders.expire(id);
    }
}
