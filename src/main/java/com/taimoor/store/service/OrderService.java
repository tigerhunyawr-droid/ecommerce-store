package com.taimoor.store.service;

import com.taimoor.store.dto.CheckoutRequest;
import com.taimoor.store.dto.OrderResponse;
import com.taimoor.store.dto.PageResponse;
import com.taimoor.store.model.Cart;
import com.taimoor.store.model.CartItem;
import com.taimoor.store.model.Coupon;
import com.taimoor.store.model.Money;
import com.taimoor.store.model.Order;
import com.taimoor.store.model.OrderItem;
import com.taimoor.store.model.OrderStatus;
import com.taimoor.store.model.Product;
import com.taimoor.store.repository.OrderRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OrderRepository orders;
    private final ProductService products;
    private final CartService carts;
    private final CouponService coupons;

    public OrderService(OrderRepository orders, ProductService products,
                        CartService carts, CouponService coupons) {
        this.orders = orders;
        this.products = products;
        this.carts = carts;
        this.coupons = coupons;
    }

    /**
     * Checkout is one transaction: stock is re-checked and decremented, the
     * order and its price snapshots are written, coupon usage is recorded and
     * the cart is cleared. If any step fails, nothing is written.
     */
    public OrderResponse checkout(CheckoutRequest request) {
        Cart cart = carts.findCartWithItems(request.customerKey());
        if (cart == null || cart.getItems().isEmpty()) {
            throw new StoreException("Cart is empty; add products before checkout.");
        }
        // Re-validate stock at checkout time: stock may have changed since the cart was filled.
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            if (!product.isActive()) {
                throw new StoreException("Product " + product.getName() + " is no longer for sale.");
            }
            if (item.getQuantity() > product.getStockQuantity()) {
                throw new StoreException("Only " + product.getStockQuantity()
                        + " of " + product.getName() + " left in stock.");
            }
        }
        long subtotal = cart.getItems().stream()
                .mapToLong(item -> Money.lineTotal(
                        item.getProduct().getPriceMinor(), item.getQuantity()))
                .reduce(0L, Money::add);

        String couponCode = null;
        long discount = 0L;
        Coupon coupon = null;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            couponCode = request.couponCode().trim().toUpperCase();
            coupon = coupons.usableCoupon(couponCode, subtotal, LocalDate.now());
            discount = Money.discountFor(subtotal, coupon.getDiscountType(), coupon.getDiscountValue());
        }
        long total = Money.subtract(subtotal, discount);

        Order order = new Order(generateOrderNumber(), request.customerKey(),
                request.shippingName(), request.shippingAddress(), request.shippingCity(),
                request.shippingPostalCode(), subtotal, discount, total, couponCode);
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            product.setStockQuantity(product.getStockQuantity() - item.getQuantity());
            product.setUpdatedAt(Instant.now());
            order.getItems().add(new OrderItem(order, product.getId(), product.getName(),
                    product.getPriceMinor(), item.getQuantity()));
        }
        Order saved = orders.save(order);
        if (coupon != null) {
            coupons.recordUse(coupon);
        }
        carts.deleteCart(cart);
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getByOrderNumber(String orderNumber) {
        return OrderResponse.from(findWithItems(orderNumber));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> list(String customerKey, OrderStatus status, Pageable pageable) {
        Page<Order> page;
        if (customerKey != null && !customerKey.isBlank() && status != null) {
            page = orders.findByCustomerKeyAndStatus(customerKey.trim(), status, pageable);
        } else if (customerKey != null && !customerKey.isBlank()) {
            page = orders.findByCustomerKey(customerKey.trim(), pageable);
        } else if (status != null) {
            page = orders.findByStatus(status, pageable);
        } else {
            page = orders.findAll(pageable);
        }
        // Map inside the transaction: order items are lazy, and open-in-view is off.
        return PageResponse.from(page.map(order -> OrderResponse.from(findWithItems(order.getOrderNumber()))));
    }

    public OrderResponse updateStatus(String orderNumber, OrderStatus newStatus) {
        Order order = findByNumber(orderNumber);
        if (order.getStatus() == newStatus) {
            return OrderResponse.from(findWithItems(orderNumber));
        }
        if (!order.getStatus().canMoveTo(newStatus)) {
            throw new StoreException("Order " + orderNumber + " cannot move from "
                    + order.getStatus() + " to " + newStatus + ".");
        }
        order.setStatus(newStatus);
        order.setUpdatedAt(Instant.now());
        orders.save(order);
        return OrderResponse.from(findWithItems(orderNumber));
    }

    /** Cancelling restores the stock that checkout reserved. Only PLACED/PAID orders can cancel. */
    public OrderResponse cancel(String orderNumber) {
        Order order = findWithItems(orderNumber);
        if (!order.getStatus().canMoveTo(OrderStatus.CANCELLED)) {
            throw new StoreException("Order " + orderNumber + " in status " + order.getStatus()
                    + " cannot be cancelled.");
        }
        for (OrderItem item : order.getItems()) {
            // The product may have been deleted since the order was placed;
            // then there is no stock to restore, and the cancel still goes ahead.
            try {
                Product product = products.findById(item.getProductId());
                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                product.setUpdatedAt(Instant.now());
            } catch (ResourceNotFoundException ignored) {
                // Nothing to restore for a deleted product.
            }
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(Instant.now());
        orders.save(order);
        return OrderResponse.from(order);
    }

    private Order findByNumber(String orderNumber) {
        return orders.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderNumber + " not found."));
    }

    private Order findWithItems(String orderNumber) {
        return orders.findWithItemsByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderNumber + " not found."));
    }

    /** e.g. ORD-20261229-4821. Date part plus a random suffix; collisions retry via uniqueness. */
    static String generateOrderNumber() {
        String suffix = String.format("%04d", RANDOM.nextInt(10000));
        return "ORD-" + LocalDate.now().format(DATE) + "-" + suffix;
    }
}
