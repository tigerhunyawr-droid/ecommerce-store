package com.taimoor.store.service;

import com.taimoor.store.dto.PageResponse;
import com.taimoor.store.dto.ProductRequest;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.model.Category;
import com.taimoor.store.model.Product;
import com.taimoor.store.repository.ProductRepository;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) { this.products = products; }

    public ProductResponse create(ProductRequest request) {
        if (products.existsBySku(request.sku())) {
            throw new StoreException("A product with SKU " + request.sku() + " already exists.");
        }
        Product product = new Product(request.sku(), request.name(), request.description(),
                request.category(), request.priceMinor(), request.stockQuantity(),
                request.active(), request.imageUrl());
        return ProductResponse.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(long id) {
        return ProductResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String query, Category category, Boolean active, Pageable pageable) {
        Page<Product> page;
        if (query != null && !query.isBlank()) {
            page = products.search(query.trim(), pageable);
        } else if (category != null && active != null) {
            page = products.findByCategoryAndActive(category, active, pageable);
        } else if (category != null) {
            page = products.findByCategory(category, pageable);
        } else if (active != null) {
            page = products.findByActive(active, pageable);
        } else {
            page = products.findAll(pageable);
        }
        return PageResponse.from(page.map(ProductResponse::from));
    }

    public ProductResponse update(long id, ProductRequest request) {
        Product product = findById(id);
        if (!product.getSku().equals(request.sku()) && products.existsBySku(request.sku())) {
            throw new StoreException("A product with SKU " + request.sku() + " already exists.");
        }
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPriceMinor(request.priceMinor());
        product.setStockQuantity(request.stockQuantity());
        product.setActive(request.active());
        product.setImageUrl(request.imageUrl());
        product.setUpdatedAt(Instant.now());
        return ProductResponse.from(products.save(product));
    }

    /** Change only the stock level, e.g. after a warehouse count. */
    public ProductResponse setStock(long id, int stockQuantity) {
        if (stockQuantity < 0) {
            throw new StoreException("Stock quantity must not be negative.");
        }
        Product product = findById(id);
        product.setStockQuantity(stockQuantity);
        product.setUpdatedAt(Instant.now());
        return ProductResponse.from(products.save(product));
    }

    public void delete(long id) {
        products.delete(findById(id));
    }

    Product findById(long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + id + " not found."));
    }
}
