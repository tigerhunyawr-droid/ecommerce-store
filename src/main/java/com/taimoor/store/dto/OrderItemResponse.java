package com.taimoor.store.dto;

import com.taimoor.store.model.OrderItem;

public record OrderItemResponse(
        Long id, Long productId, String productName, long unitPriceMinor,
        int quantity, long lineTotalMinor) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProductId(), item.getProductName(),
                item.getUnitPriceMinor(), item.getQuantity(), item.getLineTotalMinor());
    }
}
