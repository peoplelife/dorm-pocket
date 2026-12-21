package com.dorm.business.delivery.service;

import com.dorm.business.delivery.mapper.DeliveryManagementMapper;
import com.dorm.business.delivery.model.DeliveryManagementModels.Filter;
import com.dorm.business.order.model.OrderManagementModels.Page;
import com.dorm.business.order.service.OrderManagementService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryManagementService {
    private final DeliveryManagementMapper mapper;
    private final OrderManagementService orders;

    public DeliveryManagementService(DeliveryManagementMapper mapper, OrderManagementService orders) {
        this.mapper = mapper;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public Page page(Filter filter, int limit, long offset) {
        return new Page(orders.facts(mapper.page(filter, limit, offset)), mapper.count(filter));
    }

    public long countActive(String status) { return mapper.countActive(status); }
}
