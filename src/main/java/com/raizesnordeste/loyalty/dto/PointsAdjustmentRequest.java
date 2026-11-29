package com.raizesnordeste.loyalty.dto;

import jakarta.validation.constraints.NotNull;

public record PointsAdjustmentRequest(
        @NotNull Integer pointsDelta
) {
}