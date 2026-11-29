package com.raizesnordeste.address.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAddressRequest(
        @NotBlank @Size(max = 15) String zipCode,
        @NotBlank @Size(max = 180) String street,
        @NotBlank @Size(max = 30) String number,
        @Size(max = 120) String complement,
        @NotBlank @Size(max = 120) String neighborhood,
        @NotBlank @Size(max = 120) String city,
        @NotBlank @Size(min = 2, max = 2) String state,
        @NotNull Boolean defaultAddress
) {
}