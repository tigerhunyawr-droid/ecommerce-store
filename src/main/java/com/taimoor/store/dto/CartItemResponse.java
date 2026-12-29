package com.taimoor.store.dto;

import com.taimoor.store.model.CartItem;
import com.taimoor.store.model.Money;

public record CartItemResponse(
        Long id, Long productId, String productName, long unitPriceMinor,
        int quantity, long lineTotalMinor) {
    public static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getId(), item.getProduct().getId(),
                item.getProduct().getName(), item.getProduct().getPriceMinor(),
                item.getQuantity(),
                Money.lineTotal(item.getProduct().getPriceMinor(), item.getQuantity()));
    }
}
