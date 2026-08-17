package com.example.backend.finance.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record UpdatePlatformFeeRequest(@NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal feePercent){}
