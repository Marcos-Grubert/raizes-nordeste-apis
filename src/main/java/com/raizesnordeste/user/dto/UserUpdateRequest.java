package com.raizesnordeste.user.dto;

import com.raizesnordeste.user.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(max = 150) String fullName,
        @Email @Size(max = 180) String emailAddress,
        @Size(min = 6, max = 100) String rawPassword,
        UserRole roleName,
        Boolean activeAccount
) {
}