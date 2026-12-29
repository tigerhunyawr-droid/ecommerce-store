package com.taimoor.store.dto;

import com.taimoor.store.model.Coupon;
import com.taimoor.store.model.DiscountType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CouponRequest(
        @NotBlank @Size(max = 32) String code,
        @NotNull DiscountType discountType,
        /** Percentage (1-100) or fixed amount in minor units, by discountType. */
        @Min(1) long discountValue,
        @NotNull LocalDate validFrom,
        @NotNull LocalDate validTo,
        /** Null means no usage limit. */
        @Min(1) Integer usageLimit,
        @Min(0) long minOrderMinor) {

    public Coupon toCoupon() {
        return new Coupon(code.trim().toUpperCase(), discountType, discountValue,
                validFrom, validTo, usageLimit, minOrderMinor);
    }
}
