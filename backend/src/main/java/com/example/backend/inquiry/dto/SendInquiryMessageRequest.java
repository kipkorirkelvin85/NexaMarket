package com.example.backend.inquiry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendInquiryMessageRequest(
        @NotBlank @Size(min = 1, max = 2000) String message
) {}
