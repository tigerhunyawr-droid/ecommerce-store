package com.taimoor.store.controller;

import com.taimoor.store.dto.CartItemRequest;
import com.taimoor.store.dto.CartResponse;
import com.taimoor.store.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService carts;

    public CartController(CartService carts) { this.carts = carts; }

    @GetMapping
    public CartResponse get(@RequestParam String customerKey) {
        return carts.getCart(customerKey);
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse addItem(@Valid @RequestBody CartItemRequest request) {
        return carts.addItem(request);
    }

    @PutMapping("/items/{itemId}")
    public CartResponse updateQuantity(@PathVariable long itemId, @RequestBody QuantityRequest request) {
        return carts.updateQuantity(itemId, request.quantity());
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(@PathVariable long itemId) {
        return carts.removeItem(itemId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@RequestParam String customerKey) {
        carts.clearCart(customerKey);
    }

    public record QuantityRequest(int quantity) {}
}
