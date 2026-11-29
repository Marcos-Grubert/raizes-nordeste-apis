package com.raizesnordeste.order.dto;

import com.raizesnordeste.order.model.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentCallbackRequest(
        @NotNull PaymentStatus paymentStatus,
        @Size(max = 120) String paymentReference
) {
}