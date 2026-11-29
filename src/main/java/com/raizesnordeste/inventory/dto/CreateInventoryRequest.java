package com.raizesnordeste.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateInventoryRequest(
        @NotNull Long unitId,
        @NotNull Long productId,
        @NotNull @Min(0) Integer quantity,
        @NotNull @Min(0) Integer minimumQuantity
) {
}