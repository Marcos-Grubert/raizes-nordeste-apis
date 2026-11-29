package com.raizesnordeste.order.dto;

import com.raizesnordeste.order.model.OrderChannel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotNull Long unitId,
        @NotNull OrderChannel channel,
        @Size(max = 400) String notes,
        @NotEmpty @Valid List<OrderItemRequest> items
) {
}