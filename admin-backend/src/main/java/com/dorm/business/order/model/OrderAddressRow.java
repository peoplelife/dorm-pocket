package com.dorm.business.order.model;


public record OrderAddressRow(
        String buildingName, String room, String recipientName, String recipientPhone) {}
