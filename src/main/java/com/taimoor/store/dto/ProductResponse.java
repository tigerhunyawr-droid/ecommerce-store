package com.taimoor.store.dto;

import com.taimoor.store.model.Category;
import com.taimoor.store.model.Product;
import java.time.Instant;

public record ProductResponse(
        Long id, String sku, String name, String description, Category category,
        long priceMinor, int stockQuantity, boolean active, String imageUrl,
        Instant createdAt, Instant updatedAt) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(),
                product.getDescription(), product.getCategory(), product.getPriceMinor(),
                product.getStockQuantity(), product.isActive(), product.getImageUrl(),
                product.getCreatedAt(), product.getUpdatedAt());
    }
}
