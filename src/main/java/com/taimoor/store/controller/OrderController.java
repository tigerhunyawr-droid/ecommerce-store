package com.taimoor.store.controller;

import com.taimoor.store.dto.CheckoutRequest;
import com.taimoor.store.dto.OrderResponse;
import com.taimoor.store.dto.PageResponse;
import com.taimoor.store.model.OrderStatus;
import com.taimoor.store.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) { this.orders = orders; }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return orders.checkout(request);
    }

    @GetMapping("/{orderNumber}")
    public OrderResponse get(@PathVariable String orderNumber) {
        return orders.getByOrderNumber(orderNumber);
    }

    @GetMapping
    public PageResponse<OrderResponse> list(
            @RequestParam(required = false) String customerKey,
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return orders.list(customerKey, status, pageable);
    }

    @PatchMapping("/{orderNumber}/status")
    public OrderResponse updateStatus(@PathVariable String orderNumber,
                                      @RequestBody StatusRequest request) {
        return orders.updateStatus(orderNumber, request.status());
    }

    @PostMapping("/{orderNumber}/cancel")
    public OrderResponse cancel(@PathVariable String orderNumber) {
        return orders.cancel(orderNumber);
    }

    public record StatusRequest(OrderStatus status) {}
}
