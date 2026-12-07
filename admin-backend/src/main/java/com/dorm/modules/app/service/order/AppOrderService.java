package com.dorm.modules.app.service.order;

import com.dorm.business.order.service.OrderService;
import com.dorm.modules.app.converter.order.OrderConverter;
import com.dorm.modules.app.dto.order.AppOrderDtos;

import org.springframework.stereotype.Service;

@Service
public class AppOrderService {
    private final OrderService orders;

    public AppOrderService(OrderService orders) {
        this.orders = orders;
    }

    public AppOrderDtos.Quote quote(
            long customer, AppOrderDtos.QuoteRequest request, String client) {
        return OrderConverter.toResponse(
                orders.quote(customer, OrderConverter.toDomain(request), client));
    }

    public Creation create(
            long customer, String key, AppOrderDtos.CreateRequest request, String client) {
        var creation = orders.create(customer, key, OrderConverter.toDomain(request), client);
        return new Creation(OrderConverter.toResponse(creation.data()), creation.created());
    }

    public AppOrderDtos.Submission submission(long customer, String key) {
        return OrderConverter.toResponse(orders.submission(customer, key));
    }

    public AppOrderDtos.Detail detail(long customer, long order) {
        return OrderConverter.toResponse(orders.detail(customer, order));
    }

    public AppOrderDtos.Page page(long customer, String tab, int page, int size) {
        return OrderConverter.toResponse(orders.page(customer, tab, page, size));
    }

    public AppOrderDtos.Cancelled cancel(long customer, long order, String reason) {
        return OrderConverter.toResponse(orders.cancel(customer, order, reason));
    }

    public record Creation(AppOrderDtos.Created data, boolean created) {}
}
