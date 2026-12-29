package com.taimoor.store.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One line of an order. Prices and the product name are snapshots taken at
 * checkout, so later price changes or product edits never rewrite history.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /** Id of the product as ordered; kept even if the product is later deleted. */
    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private String productName;

    /** Unit price in minor units at checkout time. */
    @Column(nullable = false)
    private long unitPriceMinor;

    @Column(nullable = false)
    private int quantity;

    protected OrderItem() {}

    public OrderItem(Order order, Long productId, String productName, long unitPriceMinor, int quantity) {
        this.order = order;
        this.productId = productId;
        this.productName = productName;
        this.unitPriceMinor = unitPriceMinor;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public long getUnitPriceMinor() { return unitPriceMinor; }
    public int getQuantity() { return quantity; }
    public long getLineTotalMinor() { return Money.lineTotal(unitPriceMinor, quantity); }
}
