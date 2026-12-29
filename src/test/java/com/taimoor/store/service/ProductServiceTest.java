package com.taimoor.store.service;

import com.taimoor.store.dto.ProductRequest;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.model.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ProductServiceTest {
    @Autowired ProductService products;

    static ProductRequest request(String sku, String name, long priceMinor, int stock) {
        return new ProductRequest(sku, name, "Test product " + name, Category.ELECTRONICS,
                priceMinor, stock, true, null);
    }

    @Test
    void createAndGetProduct() {
        ProductResponse created = products.create(request("KB-001", "Keyboard", 149950L, 10));
        ProductResponse fetched = products.get(created.id());
        assertEquals("Keyboard", fetched.name());
        assertEquals(149950L, fetched.priceMinor());
        assertEquals(10, fetched.stockQuantity());
        assertTrue(fetched.active());
    }

    @Test
    void duplicateSkuIsRejected() {
        products.create(request("KB-001", "Keyboard", 149950L, 10));
        assertThrows(StoreException.class,
                () -> products.create(request("KB-001", "Other Keyboard", 99900L, 5)));
    }

    @Test
    void searchFindsByName() {
        products.create(request("KB-001", "Mechanical Keyboard", 149950L, 10));
        products.create(request("MS-001", "Mouse", 49900L, 20));
        var page = products.list("keyboard", null, null,
                org.springframework.data.domain.PageRequest.of(0, 20));
        assertEquals(1, page.totalElements());
        assertEquals("Mechanical Keyboard", page.content().get(0).name());
    }

    @Test
    void listFiltersByCategory() {
        products.create(request("BK-001", "Java Book", 299900L, 5));
        ProductRequest clothing = new ProductRequest("SH-001", "Shirt", "Cotton shirt",
                Category.CLOTHING, 199900L, 8, true, null);
        products.create(clothing);
        var page = products.list(null, Category.CLOTHING, null,
                org.springframework.data.domain.PageRequest.of(0, 20));
        assertEquals(1, page.totalElements());
        assertEquals("Shirt", page.content().get(0).name());
    }

    @Test
    void updateChangesFields() {
        ProductResponse created = products.create(request("KB-001", "Keyboard", 149950L, 10));
        ProductResponse updated = products.update(created.id(),
                request("KB-001", "Keyboard Pro", 199950L, 7));
        assertEquals("Keyboard Pro", updated.name());
        assertEquals(199950L, updated.priceMinor());
        assertEquals(7, updated.stockQuantity());
    }

    @Test
    void updateToDuplicateSkuIsRejected() {
        products.create(request("KB-001", "Keyboard", 149950L, 10));
        ProductResponse other = products.create(request("MS-001", "Mouse", 49900L, 20));
        assertThrows(StoreException.class,
                () -> products.update(other.id(), request("KB-001", "Mouse", 49900L, 20)));
    }

    @Test
    void setStockRejectsNegative() {
        ProductResponse created = products.create(request("KB-001", "Keyboard", 149950L, 10));
        assertThrows(StoreException.class, () -> products.setStock(created.id(), -1));
    }

    @Test
    void deleteThenGetThrowsNotFound() {
        ProductResponse created = products.create(request("KB-001", "Keyboard", 149950L, 10));
        products.delete(created.id());
        assertThrows(ResourceNotFoundException.class, () -> products.get(created.id()));
    }
}
