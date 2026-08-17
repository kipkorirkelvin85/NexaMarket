package com.example.backend.catalog.inventory.dto;
import jakarta.validation.constraints.*;
public record AdjustStockRequest(@NotNull Integer quantityDelta,@Size(max=500) String note){}
