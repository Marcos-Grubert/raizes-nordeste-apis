package com.raizesnordeste.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "E-mail inválido.")
        String emailAddress,

        @NotBlank(message = "A senha é obrigatória.")
        String rawPassword
) {
}