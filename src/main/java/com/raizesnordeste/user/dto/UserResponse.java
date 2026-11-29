package com.raizesnordeste.user.dto;

import com.raizesnordeste.user.model.UserRole;
import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        Long customerId,
        Long storeUnitId,
        String fullName,
        String emailAddress,
        boolean emailConfirmed,
        UserRole roleName,
        boolean activeAccount,
        OffsetDateTime lastLoginAt,
        String lastLoginIpAddress,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}