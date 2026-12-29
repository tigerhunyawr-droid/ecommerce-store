package com.taimoor.store.dto;

public record CouponValidationResponse(
        String code, boolean valid, long discountMinor, long totalAfterDiscountMinor, String message) {}
