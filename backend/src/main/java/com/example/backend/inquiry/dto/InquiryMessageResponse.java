package com.example.backend.inquiry.dto;

import com.example.backend.inquiry.InquirySenderType;

import java.time.Instant;

public record InquiryMessageResponse(
        Long id,
        InquirySenderType senderType,
        String authorName,
        String message,
        Instant createdAt
) {}
