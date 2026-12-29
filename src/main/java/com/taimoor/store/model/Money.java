package com.taimoor.store.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure money arithmetic. Every price in the store is an amount in minor
 * units (paisa/cents) held in a {@code long} — never a float or double —
 * so totals are exact and rounding is explicit.
 */
public final class Money {
    private Money() {}

    /** unitPriceMinor * quantity, failing loudly on overflow instead of wrapping. */
    public static long lineTotal(long unitPriceMinor, int quantity) {
        if (unitPriceMinor < 0) {
            throw new IllegalArgumentException("Unit price must not be negative.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity must not be negative.");
        }
        return Math.multiplyExact(unitPriceMinor, quantity);
    }

    public static long add(long a, long b) {
        return Math.addExact(a, b);
    }

    public static long subtract(long a, long b) {
        long result = Math.subtractExact(a, b);
        if (result < 0) {
            throw new IllegalArgumentException("Result must not be negative.");
        }
        return result;
    }

    /**
     * Percentage discount on an amount, rounded half-up to the nearest minor
     * unit (e.g. 10% of 105 minor units is 11, not 10).
     */
    public static long percentageDiscount(long amountMinor, int percent) {
        if (amountMinor < 0) {
            throw new IllegalArgumentException("Amount must not be negative.");
        }
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Percent must be between 0 and 100.");
        }
        return BigDecimal.valueOf(amountMinor)
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    /** Fixed-amount discount, capped at the order amount so a total never goes below zero. */
    public static long fixedDiscount(long amountMinor, long fixedMinor) {
        if (amountMinor < 0 || fixedMinor < 0) {
            throw new IllegalArgumentException("Amounts must not be negative.");
        }
        return Math.min(amountMinor, fixedMinor);
    }

    /** Dispatch on the coupon type: percentage or fixed. */
    public static long discountFor(long amountMinor, DiscountType type, long value) {
        return switch (type) {
            case PERCENTAGE -> percentageDiscount(amountMinor, (int) value);
            case FIXED -> fixedDiscount(amountMinor, value);
        };
    }

    /** Human-readable form, e.g. 125050 -> "Rs 1,250.50". */
    public static String format(long amountMinor) {
        long whole = amountMinor / 100;
        long fraction = Math.abs(amountMinor % 100);
        return "Rs " + String.format("%,d.%02d", whole, fraction);
    }
}
