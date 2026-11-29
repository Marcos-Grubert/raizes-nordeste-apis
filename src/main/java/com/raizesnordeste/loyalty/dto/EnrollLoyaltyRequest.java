package com.raizesnordeste.loyalty.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record EnrollLoyaltyRequest(
        @NotNull Long userId,
        @AssertTrue(message = "O consentimento LGPD é obrigatório para participar do programa de fidelidade.")
        Boolean lgpdConsent
) {
}