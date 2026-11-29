package com.raizesnordeste.address.dto;

import java.time.Instant;

public record AddressResponse(
        Long id,
        Long customerId,
        String zipCode,
        String street,
        String number,
        String complement,
        String neighborhood,
        String city,
        String state,
        boolean defaultAddress,
        Instant createdAt,
        Instant updatedAt
) {
}