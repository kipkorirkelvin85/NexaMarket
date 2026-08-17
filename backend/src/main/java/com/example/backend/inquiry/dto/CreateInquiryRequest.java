package com.example.backend.inquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInquiryRequest(
        @NotNull Long productId,
        @NotBlank @Size(min = 5, max = 2000) String message
) {}
