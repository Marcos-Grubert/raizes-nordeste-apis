package com.raizesnordeste.auth.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInMs,
        String emailAddress,
        String roleName
) {
}