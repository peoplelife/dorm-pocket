package com.dorm.business.order.job;

import com.dorm.business.order.service.OrderService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "dorm.jobs.enabled", havingValue = "true")
public class OrderExpiryJob {
    private final OrderService orders;

    public OrderExpiryJob(OrderService orders) {
        this.orders = orders;
    }

    @Scheduled(fixedDelayString = "${dorm.jobs.order-expiry-delay-ms:30000}")
    public void expire() {
        orders.expire();
    }
}
