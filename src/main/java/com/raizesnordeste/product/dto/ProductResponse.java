package com.raizesnordeste.product.dto;

import com.raizesnordeste.product.model.ProductCategory;
import com.raizesnordeste.product.model.SeasonalTag;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        ProductCategory category,
        SeasonalTag seasonalTag,
        boolean available,
        Long unitId,
        String unitCode,
        Instant createdAt,
        Instant updatedAt
) {
}