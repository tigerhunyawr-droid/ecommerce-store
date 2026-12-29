package com.taimoor.store.service;

import com.taimoor.store.dto.CartItemRequest;
import com.taimoor.store.dto.CartResponse;
import com.taimoor.store.model.Cart;
import com.taimoor.store.model.CartItem;
import com.taimoor.store.model.Money;
import com.taimoor.store.model.Product;
import com.taimoor.store.repository.CartItemRepository;
import com.taimoor.store.repository.CartRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductService products;

    public CartService(CartRepository carts, CartItemRepository cartItems, ProductService products) {
        this.carts = carts;
        this.cartItems = cartItems;
        this.products = products;
    }

    /**
     * The cart with items and products fetched in one query. The DTO is built
     * inside this transaction: with open-in-view=false, mapping the lazy
     * product association after the transaction would throw
     * LazyInitializationException (HTTP 500).
     */
    @Transactional(readOnly = true)
    public CartResponse getCart(String customerKey) {
        return carts.findWithItemsByCustomerKey(customerKey)
                .map(CartResponse::from)
                .orElseGet(() -> CartResponse.empty(customerKey));
    }

    public CartResponse addItem(CartItemRequest request) {
        Product product = products.findById(request.productId());
        checkSaleable(product, request.quantity());
        Cart cart = getOrCreateCart(request.customerKey());
        CartItem existing = cartItems.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElse(null);
        if (existing != null) {
            int newQuantity = existing.getQuantity() + request.quantity();
            checkSaleable(product, newQuantity);
            existing.setQuantity(newQuantity);
            cartItems.save(existing);
        } else {
            CartItem item = new CartItem(cart, product, request.quantity());
            cart.getItems().add(item);
            cartItems.save(item);
        }
        touch(cart);
        return getCart(request.customerKey());
    }

    public CartResponse updateQuantity(long itemId, int quantity) {
        if (quantity < 1) {
            throw new StoreException("Quantity must be at least 1. Remove the item instead.");
        }
        CartItem item = cartItems.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item " + itemId + " not found."));
        checkSaleable(item.getProduct(), quantity);
        item.setQuantity(quantity);
        cartItems.save(item);
        Cart cart = item.getCart();
        touch(cart);
        return getCart(cart.getCustomerKey());
    }

    public CartResponse removeItem(long itemId) {
        CartItem item = cartItems.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item " + itemId + " not found."));
        Cart cart = item.getCart();
        // Remove through the owning collection so orphanRemoval deletes the row
        // AND the managed cart's item list stays in sync; deleting the row
        // directly would leave the stale item in the persistence context.
        cart.getItems().remove(item);
        carts.save(cart);
        return getCart(cart.getCustomerKey());
    }

    public void clearCart(String customerKey) {
        carts.findByCustomerKey(customerKey).ifPresent(cart -> {
            cart.getItems().clear();
            carts.save(cart);
        });
    }

    /** Internal use by checkout: the cart with items, or empty if none exists. */
    Cart findCartWithItems(String customerKey) {
        return carts.findWithItemsByCustomerKey(customerKey).orElse(null);
    }

    void deleteCart(Cart cart) {
        carts.delete(cart);
    }

    private Cart getOrCreateCart(String customerKey) {
        return carts.findByCustomerKey(customerKey)
                .orElseGet(() -> carts.save(new Cart(customerKey)));
    }

    private void checkSaleable(Product product, int quantity) {
        if (!product.isActive()) {
            throw new StoreException("Product " + product.getName() + " is not for sale.");
        }
        if (quantity > product.getStockQuantity()) {
            throw new StoreException("Only " + product.getStockQuantity()
                    + " of " + product.getName() + " in stock; requested " + quantity + ".");
        }
    }

    private void touch(Cart cart) {
        cart.setUpdatedAt(Instant.now());
        carts.save(cart);
    }

    /** Cart total in minor units, computed server-side from stored prices. */
    static long totalMinor(Cart cart) {
        return cart.getItems().stream()
                .mapToLong(item -> Money.lineTotal(
                        item.getProduct().getPriceMinor(), item.getQuantity()))
                .reduce(0L, Money::add);
    }
}
