package com.example.backend.order.dto;
import jakarta.validation.constraints.NotNull;
public record CreateOrderRequest(@NotNull Long checkoutSessionId){}
