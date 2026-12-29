package com.taimoor.store.service;

import com.taimoor.store.dto.CartItemRequest;
import com.taimoor.store.dto.CheckoutRequest;
import com.taimoor.store.dto.CouponRequest;
import com.taimoor.store.dto.OrderResponse;
import com.taimoor.store.dto.ProductRequest;
import com.taimoor.store.dto.ProductResponse;
import com.taimoor.store.model.Category;
import com.taimoor.store.model.DiscountType;
import com.taimoor.store.model.OrderStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class OrderServiceTest {
    @Autowired OrderService orders;
    @Autowired CartService carts;
    @Autowired ProductService products;
    @Autowired CouponService coupons;

    private ProductResponse product(String sku, long priceMinor, int stock) {
        return products.create(new ProductRequest(sku, "Product " + sku, "desc",
                Category.ELECTRONICS, priceMinor, stock, true, null));
    }

    private void addToCart(String customer, long productId, int quantity) {
        carts.addItem(new CartItemRequest(customer, productId, quantity));
    }

    private CheckoutRequest checkout(String customer, String couponCode) {
        return new CheckoutRequest(customer, "Taimoor", "Street 1", "Lahore", "54000", couponCode);
    }

    private void coupon(String code, DiscountType type, long value, Integer limit, long minOrder) {
        coupons.create(new CouponRequest(code, type, value,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), limit, minOrder));
    }

    @Test
    void checkoutCreatesOrderDecrementsStockAndClearsCart() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        ProductResponse mouse = product("MS-001", 50000L, 10);
        addToCart("customer-1", keyboard.id(), 2);
        addToCart("customer-1", mouse.id(), 1);

        OrderResponse order = orders.checkout(checkout("customer-1", null));

        assertTrue(order.orderNumber().matches("ORD-\\d{8}-\\d{4}"));
        assertEquals(OrderStatus.PLACED, order.status());
        assertEquals(250000L, order.subtotalMinor());
        assertEquals(0L, order.discountMinor());
        assertEquals(250000L, order.totalMinor());
        assertNull(order.couponCode());
        assertEquals(2, order.items().size());
        // Stock decremented atomically at checkout.
        assertEquals(3, products.get(keyboard.id()).stockQuantity());
        assertEquals(9, products.get(mouse.id()).stockQuantity());
        // Cart is empty after a successful checkout.
        assertTrue(carts.getCart("customer-1").items().isEmpty());
    }

    @Test
    void checkoutWithEmptyCartIsRejected() {
        assertThrows(StoreException.class, () -> orders.checkout(checkout("nobody", null)));
    }

    @Test
    void checkoutAppliesPercentageCoupon() {
        coupon("SAVE10", DiscountType.PERCENTAGE, 10, null, 0L);
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);

        OrderResponse order = orders.checkout(checkout("customer-1", "save10"));

        assertEquals(100000L, order.subtotalMinor());
        assertEquals(10000L, order.discountMinor());
        assertEquals(90000L, order.totalMinor());
        assertEquals("SAVE10", order.couponCode());
        assertEquals(1, coupons.get("SAVE10").usedCount());
    }

    @Test
    void checkoutAppliesFixedCouponCappedAtSubtotal() {
        coupon("FLAT500", DiscountType.FIXED, 50000L, null, 0L);
        ProductResponse mouse = product("MS-001", 20000L, 5);
        addToCart("customer-1", mouse.id(), 1);

        OrderResponse order = orders.checkout(checkout("customer-1", "FLAT500"));

        // Rs 500 off a Rs 200 order discounts 200; the total never goes below zero.
        assertEquals(20000L, order.discountMinor());
        assertEquals(0L, order.totalMinor());
    }

    @Test
    void checkoutWithExpiredCouponIsRejected() {
        coupons.create(new CouponRequest("OLD10", DiscountType.PERCENTAGE, 10,
                LocalDate.now().minusDays(30), LocalDate.now().minusDays(1), null, 0L));
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        assertThrows(StoreException.class, () -> orders.checkout(checkout("customer-1", "OLD10")));
        // Failed checkout leaves stock and cart untouched.
        assertEquals(5, products.get(keyboard.id()).stockQuantity());
        assertEquals(1, carts.getCart("customer-1").items().size());
    }

    @Test
    void checkoutWithMinOrderCouponBelowMinimumIsRejected() {
        coupon("BIG20", DiscountType.PERCENTAGE, 20, null, 500000L);
        ProductResponse mouse = product("MS-001", 100000L, 5);
        addToCart("customer-1", mouse.id(), 1);
        assertThrows(StoreException.class, () -> orders.checkout(checkout("customer-1", "BIG20")));
    }

    @Test
    void checkoutWithSpentCouponIsRejected() {
        coupon("ONCE", DiscountType.FIXED, 5000L, 1, 0L);
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        orders.checkout(checkout("customer-1", "ONCE"));
        addToCart("customer-1", keyboard.id(), 1);
        assertThrows(StoreException.class, () -> orders.checkout(checkout("customer-1", "ONCE")));
    }

    @Test
    void orderStatusFlowsForward() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        String number = order.orderNumber();

        assertEquals(OrderStatus.PAID, orders.updateStatus(number, OrderStatus.PAID).status());
        assertEquals(OrderStatus.SHIPPED, orders.updateStatus(number, OrderStatus.SHIPPED).status());
        assertEquals(OrderStatus.DELIVERED,
                orders.updateStatus(number, OrderStatus.DELIVERED).status());
    }

    @Test
    void illegalStatusJumpIsRejected() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        // PLACED cannot jump straight to SHIPPED; it must be PAID first.
        assertThrows(StoreException.class,
                () -> orders.updateStatus(order.orderNumber(), OrderStatus.SHIPPED));
    }

    @Test
    void deliveredOrderCannotChangeStatus() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        String number = order.orderNumber();
        orders.updateStatus(number, OrderStatus.PAID);
        orders.updateStatus(number, OrderStatus.SHIPPED);
        orders.updateStatus(number, OrderStatus.DELIVERED);
        assertThrows(StoreException.class,
                () -> orders.updateStatus(number, OrderStatus.CANCELLED));
    }

    @Test
    void cancelFromPlacedRestoresStock() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 2);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        assertEquals(3, products.get(keyboard.id()).stockQuantity());

        OrderResponse cancelled = orders.cancel(order.orderNumber());
        assertEquals(OrderStatus.CANCELLED, cancelled.status());
        assertEquals(5, products.get(keyboard.id()).stockQuantity());
    }

    @Test
    void cancelFromPaidRestoresStock() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        orders.updateStatus(order.orderNumber(), OrderStatus.PAID);
        orders.cancel(order.orderNumber());
        assertEquals(5, products.get(keyboard.id()).stockQuantity());
    }

    @Test
    void cancelFromShippedIsRejected() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 1);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        String number = order.orderNumber();
        orders.updateStatus(number, OrderStatus.PAID);
        orders.updateStatus(number, OrderStatus.SHIPPED);
        assertThrows(StoreException.class, () -> orders.cancel(number));
        // Stock stays decremented: the parcel is already on its way.
        assertEquals(4, products.get(keyboard.id()).stockQuantity());
    }

    @Test
    void orderSnapshotsPricesAtCheckout() {
        ProductResponse keyboard = product("KB-001", 100000L, 5);
        addToCart("customer-1", keyboard.id(), 2);
        OrderResponse order = orders.checkout(checkout("customer-1", null));
        // The shop raises the price after checkout; the order must not change.
        products.update(keyboard.id(), new ProductRequest("KB-001", "Product KB-001", "desc",
                Category.ELECTRONICS, 150000L, 3, true, null));
        OrderResponse fetched = orders.getByOrderNumber(order.orderNumber());
        assertEquals(200000L, fetched.totalMinor());
        assertEquals(100000L, fetched.items().get(0).unitPriceMinor());
    }

    @Test
    void unknownOrderNumberThrowsNotFound() {
        assertThrows(ResourceNotFoundException.class,
                () -> orders.getByOrderNumber("ORD-20261229-0000"));
    }
}
