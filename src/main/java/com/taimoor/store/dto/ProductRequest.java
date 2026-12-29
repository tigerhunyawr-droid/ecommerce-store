package com.taimoor.store.dto;

import com.taimoor.store.model.Category;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank @Size(max = 64) String sku,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @NotNull Category category,
        /** Price in minor units (paisa/cents), never a float. */
        @Min(0) long priceMinor,
        @Min(0) int stockQuantity,
        boolean active,
        @Size(max = 500) String imageUrl) {}
