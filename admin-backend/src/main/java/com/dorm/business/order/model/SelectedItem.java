package com.dorm.business.order.model;


public record SelectedItem(long customerId, String nickname, long variantId, int quantity) {}
