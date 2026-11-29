package com.raizesnordeste.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record AdjustInventoryRequest(
        @NotNull Integer delta
) {
}