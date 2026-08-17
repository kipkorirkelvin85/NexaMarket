package com.example.backend.catalog.media.dto;

public record ProductMediaResponse(
        Long id,
        String imageUrl,
        String originalFilename,
        String contentType,
        Long fileSize,
        int displayOrder,
        boolean primaryImage,
        boolean uploaded
) {}
