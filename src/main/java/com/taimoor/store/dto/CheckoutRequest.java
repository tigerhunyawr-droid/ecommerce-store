package com.taimoor.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(
        @NotBlank String customerKey,
        @NotBlank @Size(max = 200) String shippingName,
        @NotBlank @Size(max = 1000) String shippingAddress,
        @NotBlank @Size(max = 100) String shippingCity,
        @NotBlank @Size(max = 20) String shippingPostalCode,
        /** Optional coupon code, e.g. "WELCOME10". Case-insensitive. */
        String couponCode) {}
