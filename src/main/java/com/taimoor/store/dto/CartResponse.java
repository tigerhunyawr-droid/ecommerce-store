package com.taimoor.store.dto;

import com.taimoor.store.model.Cart;
import com.taimoor.store.model.Money;
import java.util.List;

public record CartResponse(
        String customerKey, List<CartItemResponse> items, int itemCount, long totalMinor) {
    public static CartResponse from(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(CartItemResponse::from)
                .toList();
        long total = items.stream()
                .mapToLong(CartItemResponse::lineTotalMinor)
                .reduce(0L, Money::add);
        int count = items.stream().mapToInt(CartItemResponse::quantity).sum();
        return new CartResponse(cart.getCustomerKey(), items, count, total);
    }

    /** Empty cart for a customer who has never added anything. */
    public static CartResponse empty(String customerKey) {
        return new CartResponse(customerKey, List.of(), 0, 0L);
    }
}
