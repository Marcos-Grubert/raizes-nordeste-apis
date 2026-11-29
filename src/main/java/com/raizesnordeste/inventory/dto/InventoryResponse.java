package com.raizesnordeste.inventory.dto;

import java.time.Instant;

public record InventoryResponse(
        Long id,
        Long unitId,
        String unitCode,
        String unitName,
        Long productId,
        String productSku,
        String productName,
        Integer quantity,
        Integer minimumQuantity,
        boolean lowStock,
        Instant createdAt,
        Instant updatedAt
) {
}