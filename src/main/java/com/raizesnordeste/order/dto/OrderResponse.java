package com.raizesnordeste.order.dto;

import com.raizesnordeste.order.model.OrderChannel;
import com.raizesnordeste.order.model.OrderStatus;
import com.raizesnordeste.order.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerUserId,
        String customerEmail,
        Long unitId,
        String unitCode,
        OrderChannel channel,
        OrderStatus status,
        PaymentStatus paymentStatus,
        String paymentReference,
        BigDecimal totalAmount,
        String notes,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
}