package com.raizesnordeste.user.dto;

import com.raizesnordeste.user.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        Long customerId,
        Long storeUnitId,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 180) String emailAddress,
        @NotBlank @Size(min = 6, max = 100) String rawPassword,
        @NotNull UserRole roleName,
        Boolean activeAccount
) {
}