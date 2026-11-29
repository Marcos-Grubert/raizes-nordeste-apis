package com.raizesnordeste.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateCustomerRequest(
        @NotBlank(message = "O nome completo é obrigatório.")
        String fullName,

        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "E-mail inválido.")
        String emailAddress,

        @NotBlank(message = "O telefone é obrigatório.")
        String phoneNumber,

        boolean active
) {
}