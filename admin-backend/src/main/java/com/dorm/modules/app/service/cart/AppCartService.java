package com.dorm.modules.app.service.cart;

import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.modules.app.dto.cart.AppCartDtos;

import org.springframework.stereotype.Service;

@Service
public class AppCartService {
    private final CartService carts;

    public AppCartService(CartService carts) {
        this.carts = carts;
    }

    public AppCartDtos.Snapshot list(long customerId) {
        return response(carts.list(customerId));
    }

    public AppCartDtos.Snapshot add(long customerId, AppCartDtos.AddRequest input) {
        var items = input.items() == null ? null : input.items().stream()
                .map(item -> item == null ? null : new CartModels.ItemInput(item.variantId(), item.quantity()))
                .toList();
        return response(carts.add(customerId, items));
    }

    public AppCartDtos.Snapshot quantity(long customerId, long variantId, AppCartDtos.QuantityRequest input) {
        return response(carts.quantity(customerId, variantId, input.quantity()));
    }

    public AppCartDtos.Snapshot selection(long customerId, AppCartDtos.SelectionRequest input) {
        return response(carts.selection(customerId, input.variantIds(), input.selected()));
    }

    public AppCartDtos.Snapshot delete(long customerId, AppCartDtos.DeleteRequest input) {
        return response(carts.delete(customerId, input.variantIds()));
    }

    private static AppCartDtos.Snapshot response(CartModels.Snapshot snapshot) {
        return new AppCartDtos.Snapshot(snapshot.items().stream().map(item -> new AppCartDtos.Item(
                item.variantId(), item.productId(), item.productName(), item.variantName(),
                item.coverImageUrl(), item.priceCents(), item.groupPriceCents(),
                item.availableQuantity(), item.availability(), item.quantity(), item.selected())).toList());
    }
}
