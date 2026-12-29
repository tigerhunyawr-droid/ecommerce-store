package com.taimoor.store.service;

import com.taimoor.store.dto.CouponRequest;
import com.taimoor.store.dto.CouponValidationResponse;
import com.taimoor.store.model.DiscountType;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class CouponServiceTest {
    @Autowired CouponService coupons;

    private CouponRequest request(String code, DiscountType type, long value,
                                  LocalDate from, LocalDate to, Integer limit, long minOrder) {
        return new CouponRequest(code, type, value, from, to, limit, minOrder);
    }

    private CouponRequest validPercent(String code) {
        return request(code, DiscountType.PERCENTAGE, 10,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), null, 0L);
    }

    @Test
    void createAndGetCoupon() {
        var created = coupons.create(validPercent("WELCOME10"));
        assertEquals("WELCOME10", created.code());
        assertEquals(10L, created.discountValue());
        assertEquals(0, created.usedCount());
    }

    @Test
    void duplicateCodeIsRejected() {
        coupons.create(validPercent("WELCOME10"));
        assertThrows(StoreException.class, () -> coupons.create(validPercent("welcome10")));
    }

    @Test
    void percentageOver100IsRejected() {
        assertThrows(StoreException.class, () -> coupons.create(
                request("BIG150", DiscountType.PERCENTAGE, 150,
                        LocalDate.now(), LocalDate.now().plusDays(7), null, 0L)));
    }

    @Test
    void validToBeforeValidFromIsRejected() {
        assertThrows(StoreException.class, () -> coupons.create(
                request("BACKWARDS", DiscountType.FIXED, 5000L,
                        LocalDate.now().plusDays(7), LocalDate.now(), null, 0L)));
    }

    @Test
    void expiredCouponDiscountThrows() {
        coupons.create(request("OLD10", DiscountType.PERCENTAGE, 10,
                LocalDate.now().minusDays(30), LocalDate.now().minusDays(1), null, 0L));
        assertThrows(StoreException.class, () -> coupons.discountFor("OLD10", 100000L));
    }

    @Test
    void usageLimitReachedThrows() {
        coupons.create(request("ONCE", DiscountType.FIXED, 5000L,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), 1, 0L));
        // Simulate the one use, then the coupon is spent.
        var coupon = coupons.findByCode("ONCE");
        coupons.recordUse(coupon);
        assertThrows(StoreException.class, () -> coupons.discountFor("ONCE", 100000L));
    }

    @Test
    void minOrderNotMetThrows() {
        coupons.create(request("BIGSPEND", DiscountType.PERCENTAGE, 20,
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), null, 500000L));
        assertThrows(StoreException.class, () -> coupons.discountFor("BIGSPEND", 100000L));
    }

    @Test
    void validateEndpointReturnsDiscountForValidCoupon() {
        coupons.create(validPercent("WELCOME10"));
        CouponValidationResponse result = coupons.validate("WELCOME10", 100000L);
        assertTrue(result.valid());
        assertEquals(10000L, result.discountMinor());
        assertEquals(90000L, result.totalAfterDiscountMinor());
    }

    @Test
    void validateEndpointReportsUnknownCouponAsInvalid() {
        CouponValidationResponse result = coupons.validate("NOPE", 100000L);
        assertFalse(result.valid());
        assertEquals(0L, result.discountMinor());
        assertEquals(100000L, result.totalAfterDiscountMinor());
    }
}
