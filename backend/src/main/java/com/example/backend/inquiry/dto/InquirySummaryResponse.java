package com.example.backend.inquiry.dto;

import com.example.backend.inquiry.InquiryStatus;

import java.time.Instant;

public record InquirySummaryResponse(
        Long id,
        Long productId,
        String productName,
        String productSlug,
        String productImageUrl,
        Long sellerId,
        String sellerName,
        String buyerName,
        InquiryStatus status,
        String lastMessage,
        Instant createdAt,
        Instant updatedAt
) {}
