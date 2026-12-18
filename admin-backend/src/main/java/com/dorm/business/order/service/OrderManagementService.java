package com.dorm.business.order.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.order.entity.OrderItemEntity;
import com.dorm.business.order.mapper.OrderManagementMapper;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.model.OrderDeliveryRow;
import com.dorm.business.order.model.OrderPaymentRow;
import com.dorm.business.order.model.OrderRefundRow;
import com.dorm.business.order.model.OrderManagementModels.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderManagementService {
    private final OrderManagementMapper management;
    private final OrderMapper orders;

    public OrderManagementService(OrderManagementMapper management, OrderMapper orders) {
        this.management = management;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public Page page(Filter filter, int limit, long offset) {
        return new Page(facts(management.page(filter, limit, offset)), management.count(filter));
    }

    @Transactional(readOnly = true)
    public Facts detail(long id) {
        var order = orders.order(id);
        if (order == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return new Facts(order, orders.items(id), orders.delivery(id), orders.payments(id), orders.refunds(id));
    }

    public List<PaymentBrief> payments(long orderId) { return management.payments(orderId); }

    /** Fixed batch queries for a bounded page, shared by order and delivery read projections. */
    public List<Facts> facts(List<OrderEntity> rows) {
        if (rows.isEmpty()) return List.of();
        var ids = rows.stream().map(OrderEntity::id).toList();
        var items = orders.pageItems(ids).stream().collect(Collectors.groupingBy(OrderItemEntity::orderId));
        var payments = orders.pagePayments(ids).stream().collect(Collectors.groupingBy(OrderPaymentRow::orderId));
        var refunds = orders.pageRefunds(ids).stream().collect(Collectors.groupingBy(OrderRefundRow::orderId));
        var deliveries = orders.pageDeliveries(ids).stream().collect(Collectors.toMap(OrderDeliveryRow::orderId, Function.identity()));
        return rows.stream().map(row -> new Facts(row, items.getOrDefault(row.id(), List.of()), deliveries.get(row.id()),
                payments.getOrDefault(row.id(), List.of()), refunds.getOrDefault(row.id(), List.of()))).toList();
    }
}
