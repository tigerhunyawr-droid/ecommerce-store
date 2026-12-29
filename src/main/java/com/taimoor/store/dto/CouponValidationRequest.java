package com.taimoor.store.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CouponValidationRequest(
        @NotBlank String code,
        @Min(0) long orderTotalMinor) {}
