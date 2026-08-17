package com.example.backend.inquiry.dto;

import com.example.backend.inquiry.InquiryStatus;

import java.time.Instant;
import java.util.List;

public record InquiryDetailResponse(
        Long id,
        Long productId,
        String productName,
        String productSlug,
        String productImageUrl,
        Long sellerId,
        String sellerName,
        String buyerName,
        String buyerEmail,
        InquiryStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt,
        List<InquiryMessageResponse> messages
) {}
