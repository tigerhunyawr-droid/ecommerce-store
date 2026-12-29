package com.taimoor.store.service;

import com.taimoor.store.model.DiscountType;
import com.taimoor.store.model.Money;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Pure money arithmetic: every price is minor units in a long, never a float. */
class MoneyTest {

    @Test
    void lineTotalMultipliesPriceByQuantity() {
        assertEquals(299900L, Money.lineTotal(149950L, 2));
    }

    @Test
    void lineTotalWithZeroQuantityIsZero() {
        assertEquals(0L, Money.lineTotal(149950L, 0));
    }

    @Test
    void lineTotalRejectsNegativePrice() {
        assertThrows(IllegalArgumentException.class, () -> Money.lineTotal(-100L, 2));
    }

    @Test
    void lineTotalRejectsNegativeQuantity() {
        assertThrows(IllegalArgumentException.class, () -> Money.lineTotal(100L, -1));
    }

    @Test
    void percentageDiscountExact() {
        assertEquals(100L, Money.percentageDiscount(1000L, 10));
    }

    @Test
    void percentageDiscountRoundsHalfUp() {
        // 10% of 105 is 10.5 -> 11, not 10. Banker's/floor rounding would undercharge.
        assertEquals(11L, Money.percentageDiscount(105L, 10));
    }

    @Test
    void percentageDiscountOfZeroPercentIsZero() {
        assertEquals(0L, Money.percentageDiscount(99999L, 0));
    }

    @Test
    void percentageDiscountOfHundredPercentIsWholeAmount() {
        assertEquals(5000L, Money.percentageDiscount(5000L, 100));
    }

    @Test
    void percentageDiscountRejectsPercentOver100() {
        assertThrows(IllegalArgumentException.class, () -> Money.percentageDiscount(1000L, 101));
    }

    @Test
    void fixedDiscountCappedAtAmount() {
        // A Rs 500 coupon on a Rs 200 order discounts 200, never more.
        assertEquals(200L, Money.fixedDiscount(200L, 50000L));
    }

    @Test
    void fixedDiscountBelowAmountAppliesInFull() {
        assertEquals(50000L, Money.fixedDiscount(200000L, 50000L));
    }

    @Test
    void discountForDispatchesByType() {
        assertEquals(250L, Money.discountFor(1000L, DiscountType.PERCENTAGE, 25));
        assertEquals(400L, Money.discountFor(1000L, DiscountType.FIXED, 400));
    }

    @Test
    void subtractRejectsNegativeResult() {
        assertThrows(IllegalArgumentException.class, () -> Money.subtract(100L, 200L));
    }

    @Test
    void formatShowsRupeesWithTwoDecimals() {
        assertEquals("Rs 1,250.50", Money.format(125050L));
        assertEquals("Rs 0.00", Money.format(0L));
    }
}
