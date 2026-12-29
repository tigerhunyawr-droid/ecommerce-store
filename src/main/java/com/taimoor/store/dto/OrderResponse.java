package com.taimoor.store.dto;

import com.taimoor.store.model.Order;
import com.taimoor.store.model.OrderStatus;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String orderNumber, String customerKey, OrderStatus status,
        String shippingName, String shippingAddress, String shippingCity, String shippingPostalCode,
        long subtotalMinor, long discountMinor, long totalMinor, String couponCode,
        List<OrderItemResponse> items, Instant createdAt, Instant updatedAt) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getOrderNumber(), order.getCustomerKey(), order.getStatus(),
                order.getShippingName(), order.getShippingAddress(), order.getShippingCity(),
                order.getShippingPostalCode(), order.getSubtotalMinor(), order.getDiscountMinor(),
                order.getTotalMinor(), order.getCouponCode(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt(), order.getUpdatedAt());
    }
}
