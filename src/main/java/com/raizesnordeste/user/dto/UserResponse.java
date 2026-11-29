package com.raizesnordeste.user.dto;

import com.raizesnordeste.user.model.UserRole;

import java.time.Instant;

public record UserResponse(
        Long id,
        Long customerId,
        Long storeUnitId,
        String fullName,
        String emailAddress,
        boolean emailConfirmed,
        UserRole roleName,
        boolean activeAccount,
        Instant lastLoginAt,
        String lastLoginIpAddress,
        Instant createdAt,
        Instant updatedAt
) {
}