package com.example.backend.shipping.dto;

import com.example.backend.shipping.ShipmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ShipmentTransitionRequest(
        @NotNull ShipmentStatus status,
        @Size(max = 500) String note
) {}
