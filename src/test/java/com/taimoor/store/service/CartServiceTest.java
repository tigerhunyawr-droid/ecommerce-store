package com.taimoor.store.service;

import com.taimoor.store.dto.CartItemRequest;
import com.taimoor.store.dto.CartResponse;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.model.Category;
import com.taimoor.store.dto.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class CartServiceTest {
    @Autowired CartService carts;
    @Autowired ProductService products;

    private ProductResponse product(String sku, long priceMinor, int stock, boolean active) {
        return products.create(new ProductRequest(sku, "Product " + sku, "desc",
                Category.ELECTRONICS, priceMinor, stock, active, null));
    }

    @Test
    void emptyCartForNewCustomer() {
        CartResponse cart = carts.getCart("customer-1");
        assertTrue(cart.items().isEmpty());
        assertEquals(0L, cart.totalMinor());
    }

    @Test
    void addItemCreatesCartAndComputesTotalServerSide() {
        ProductResponse keyboard = product("KB-001", 149950L, 10, true);
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 2));
        assertEquals(1, cart.items().size());
        assertEquals(2, cart.itemCount());
        // 2 x 149950, computed from the stored price, not from the client.
        assertEquals(299900L, cart.totalMinor());
        assertEquals(299900L, cart.items().get(0).lineTotalMinor());
    }

    @Test
    void addingSameProductMergesQuantity() {
        ProductResponse keyboard = product("KB-001", 149950L, 10, true);
        carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 2));
        assertEquals(1, cart.items().size());
        assertEquals(3, cart.items().get(0).quantity());
        assertEquals(449850L, cart.totalMinor());
    }

    @Test
    void addMoreThanStockIsRejected() {
        ProductResponse keyboard = product("KB-001", 149950L, 2, true);
        assertThrows(StoreException.class,
                () -> carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 3)));
    }

    @Test
    void mergedQuantityCannotExceedStock() {
        ProductResponse keyboard = product("KB-001", 149950L, 3, true);
        carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 2));
        assertThrows(StoreException.class,
                () -> carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 2)));
    }

    @Test
    void addInactiveProductIsRejected() {
        ProductResponse keyboard = product("KB-001", 149950L, 10, false);
        assertThrows(StoreException.class,
                () -> carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1)));
    }

    @Test
    void updateQuantity() {
        ProductResponse keyboard = product("KB-001", 10000L, 10, true);
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        long itemId = cart.items().get(0).id();
        CartResponse updated = carts.updateQuantity(itemId, 4);
        assertEquals(4, updated.items().get(0).quantity());
        assertEquals(40000L, updated.totalMinor());
    }

    @Test
    void updateQuantityBeyondStockIsRejected() {
        ProductResponse keyboard = product("KB-001", 10000L, 2, true);
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        long itemId = cart.items().get(0).id();
        assertThrows(StoreException.class, () -> carts.updateQuantity(itemId, 5));
    }

    @Test
    void updateQuantityToZeroIsRejected() {
        ProductResponse keyboard = product("KB-001", 10000L, 10, true);
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        long itemId = cart.items().get(0).id();
        assertThrows(StoreException.class, () -> carts.updateQuantity(itemId, 0));
    }

    @Test
    void removeItemEmptiesCart() {
        ProductResponse keyboard = product("KB-001", 10000L, 10, true);
        CartResponse cart = carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        CartResponse after = carts.removeItem(cart.items().get(0).id());
        assertTrue(after.items().isEmpty());
        assertEquals(0L, after.totalMinor());
    }

    @Test
    void clearCartRemovesAllItems() {
        ProductResponse keyboard = product("KB-001", 10000L, 10, true);
        ProductResponse mouse = product("MS-001", 5000L, 10, true);
        carts.addItem(new CartItemRequest("customer-1", keyboard.id(), 1));
        carts.addItem(new CartItemRequest("customer-1", mouse.id(), 2));
        carts.clearCart("customer-1");
        assertTrue(carts.getCart("customer-1").items().isEmpty());
    }
}
