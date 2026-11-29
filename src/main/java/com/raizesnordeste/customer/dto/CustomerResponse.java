package com.raizesnordeste.customer.dto;

import java.time.Instant;

public record CustomerResponse(
        Long id,
        String fullName,
        String emailAddress,
        String phoneNumber,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}