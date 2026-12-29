package com.taimoor.store.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-facing number, e.g. ORD-20261229-4821. Unique. */
    @Column(nullable = false, unique = true)
    private String orderNumber;

    @Column(nullable = false)
    private String customerKey;

    @Column(nullable = false)
    private String shippingName;

    @Column(nullable = false, length = 1000)
    private String shippingAddress;

    @Column(nullable = false)
    private String shippingCity;

    @Column(nullable = false)
    private String shippingPostalCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PLACED;

    /** Snapshot of money at checkout time, all in minor units. */
    @Column(nullable = false)
    private long subtotalMinor;

    @Column(nullable = false)
    private long discountMinor;

    @Column(nullable = false)
    private long totalMinor;

    private String couponCode;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected Order() {}

    public Order(String orderNumber, String customerKey, String shippingName, String shippingAddress,
                 String shippingCity, String shippingPostalCode,
                 long subtotalMinor, long discountMinor, long totalMinor, String couponCode) {
        this.orderNumber = orderNumber;
        this.customerKey = customerKey;
        this.shippingName = shippingName;
        this.shippingAddress = shippingAddress;
        this.shippingCity = shippingCity;
        this.shippingPostalCode = shippingPostalCode;
        this.subtotalMinor = subtotalMinor;
        this.discountMinor = discountMinor;
        this.totalMinor = totalMinor;
        this.couponCode = couponCode;
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public String getCustomerKey() { return customerKey; }
    public String getShippingName() { return shippingName; }
    public String getShippingAddress() { return shippingAddress; }
    public String getShippingCity() { return shippingCity; }
    public String getShippingPostalCode() { return shippingPostalCode; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public long getSubtotalMinor() { return subtotalMinor; }
    public long getDiscountMinor() { return discountMinor; }
    public long getTotalMinor() { return totalMinor; }
    public String getCouponCode() { return couponCode; }
    public List<OrderItem> getItems() { return items; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
