package com.raizesnordeste.unit.dto;

import com.raizesnordeste.unit.model.KitchenType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUnitRequest(
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 120) String city,
        @NotBlank @Size(min = 2, max = 2) String state,
        @NotNull KitchenType kitchenType,
        @NotNull Boolean active,
        @Size(max = 255) String seasonalNotes
) {
}