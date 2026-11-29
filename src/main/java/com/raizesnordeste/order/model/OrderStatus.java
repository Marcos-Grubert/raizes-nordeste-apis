package com.raizesnordeste.order.model;

public enum OrderStatus {
    CREATED,
    PENDING_PAYMENT,
    PAID,
    PREPARING,
    READY_FOR_PICKUP,
    COMPLETED,
    CANCELLED,
    PAYMENT_FAILED
}