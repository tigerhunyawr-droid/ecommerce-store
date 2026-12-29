package com.taimoor.store.dto;

import com.taimoor.store.model.OrderStatus;
import java.util.List;
import java.util.Map;

public record AdminStatsResponse(
        long totalRevenueMinor,
        long totalOrders,
        Map<OrderStatus, Long> ordersByStatus,
        long totalProducts,
        long activeProducts,
        long lowStockProducts,
        List<TopSellerResponse> topSelling) {

    public record TopSellerResponse(Long productId, String productName, long unitsSold) {}
}
