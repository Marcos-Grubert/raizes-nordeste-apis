package com.raizesnordeste.loyalty.dto;

import jakarta.validation.constraints.NotNull;

public record ConsentUpdateRequest(
        @NotNull Boolean lgpdConsent
) {
}