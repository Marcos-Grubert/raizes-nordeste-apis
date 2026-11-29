package com.raizesnordeste.loyalty.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record LoyaltyAccountResponse(
        Long id,
        Long userId,
        String customerIdentifier,
        Integer pointsBalance,
        BigDecimal discountPercentage,
        boolean lgpdConsent,
        Instant lgpdConsentAt,
        boolean anonymized,
        Instant createdAt,
        Instant updatedAt
) {
}