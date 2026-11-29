package com.raizesnordeste.product.dto;

import com.raizesnordeste.product.model.ProductCategory;
import com.raizesnordeste.product.model.SeasonalTag;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal price,
        @NotNull ProductCategory category,
        SeasonalTag seasonalTag,
        Boolean available,
        Long unitId
) {
}