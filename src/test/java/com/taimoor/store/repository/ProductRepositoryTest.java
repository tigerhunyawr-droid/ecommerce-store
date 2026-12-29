package com.taimoor.store.repository;

import com.taimoor.store.model.Category;
import com.taimoor.store.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
class ProductRepositoryTest {
    @Autowired ProductRepository products;

    private Product save(String sku, String name, String description, Category category,
                         long priceMinor, int stock) {
        return products.save(new Product(sku, name, description, category,
                priceMinor, stock, true, null));
    }

    @Test
    void searchFindsByNameDescriptionAndSku() {
        save("KB-001", "Mechanical Keyboard", "Hot-swappable switches", Category.ELECTRONICS, 149950L, 10);
        save("MS-001", "Mouse", "Wireless mouse", Category.ELECTRONICS, 49900L, 20);
        assertEquals(1, products.search("keyboard", PageRequest.of(0, 20)).getTotalElements());
        assertEquals(1, products.search("wireless", PageRequest.of(0, 20)).getTotalElements());
        assertEquals(1, products.search("ms-001", PageRequest.of(0, 20)).getTotalElements());
        assertEquals(0, products.search("headphones", PageRequest.of(0, 20)).getTotalElements());
    }

    @Test
    void lowStockQueryRespectsThreshold() {
        save("KB-001", "Keyboard", "desc", Category.ELECTRONICS, 149950L, 2);
        save("MS-001", "Mouse", "desc", Category.ELECTRONICS, 49900L, 50);
        var low = products.findByStockQuantityLessThanEqual(5, PageRequest.of(0, 20));
        assertEquals(1, low.getTotalElements());
        assertEquals("KB-001", low.getContent().get(0).getSku());
    }

    @Test
    void findByCategory() {
        save("BK-001", "Java Book", "desc", Category.BOOKS, 299900L, 5);
        save("KB-001", "Keyboard", "desc", Category.ELECTRONICS, 149950L, 10);
        var books = products.findByCategory(Category.BOOKS, PageRequest.of(0, 20));
        assertEquals(1, books.getTotalElements());
        assertEquals("BK-001", books.getContent().get(0).getSku());
    }
}
