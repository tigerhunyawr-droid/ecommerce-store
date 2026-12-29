package com.taimoor.store.service;

import com.taimoor.store.config.StoreProperties;
import com.taimoor.store.dto.AdminStatsResponse;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.model.OrderStatus;
import com.taimoor.store.repository.OrderItemRepository;
import com.taimoor.store.repository.OrderRepository;
import com.taimoor.store.repository.ProductRepository;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminService {
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final StoreProperties properties;

    public AdminService(OrderRepository orders, OrderItemRepository orderItems,
                        ProductRepository products, StoreProperties properties) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.products = products;
        this.properties = properties;
    }

    public AdminStatsResponse stats() {
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status, orders.countByStatus(status));
        }
        List<AdminStatsResponse.TopSellerResponse> topSelling = orderItems
                .topSelling(PageRequest.of(0, 5)).stream()
                .map(t -> new AdminStatsResponse.TopSellerResponse(
                        t.getProductId(), t.getProductName(), t.getUnitsSold()))
                .toList();
        return new AdminStatsResponse(
                orders.totalRevenueMinor(),
                orders.count(),
                byStatus,
                products.count(),
                products.findByActive(true, PageRequest.of(0, 1)).getTotalElements(),
                products.findByStockQuantityLessThanEqual(
                        properties.getLowStockThreshold(), PageRequest.of(0, 1)).getTotalElements(),
                topSelling);
    }

    public List<ProductResponse> lowStock(Integer threshold) {
        int limit = threshold != null ? threshold : properties.getLowStockThreshold();
        return products.findByStockQuantityLessThanEqual(limit, PageRequest.of(0, 100))
                .map(ProductResponse::from)
                .getContent();
    }

    public List<AdminStatsResponse.TopSellerResponse> topSelling(int limit) {
        return orderItems.topSelling(PageRequest.of(0, Math.max(1, Math.min(limit, 50)))).stream()
                .map(t -> new AdminStatsResponse.TopSellerResponse(
                        t.getProductId(), t.getProductName(), t.getUnitsSold()))
                .toList();
    }
}
