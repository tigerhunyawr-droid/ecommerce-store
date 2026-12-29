package com.taimoor.store.dto;

import com.taimoor.store.model.Coupon;
import com.taimoor.store.model.DiscountType;
import java.time.LocalDate;

public record CouponResponse(
        Long id, String code, DiscountType discountType, long discountValue,
        LocalDate validFrom, LocalDate validTo, Integer usageLimit, int usedCount,
        long minOrderMinor, boolean active) {
    public static CouponResponse from(Coupon coupon) {
        return new CouponResponse(coupon.getId(), coupon.getCode(), coupon.getDiscountType(),
                coupon.getDiscountValue(), coupon.getValidFrom(), coupon.getValidTo(),
                coupon.getUsageLimit(), coupon.getUsedCount(), coupon.getMinOrderMinor(),
                coupon.isActive());
    }
}
