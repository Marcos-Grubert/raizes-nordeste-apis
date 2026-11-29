package com.raizesnordeste.unit.dto;

import com.raizesnordeste.unit.model.KitchenType;

import java.time.Instant;

public record UnitResponse(
        Long id,
        String code,
        String name,
        String city,
        String state,
        KitchenType kitchenType,
        boolean active,
        String seasonalNotes,
        Instant createdAt,
        Instant updatedAt
) {
}