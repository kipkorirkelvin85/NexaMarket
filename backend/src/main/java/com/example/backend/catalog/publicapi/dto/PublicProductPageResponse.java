package com.example.backend.catalog.publicapi.dto;

import java.util.List;

public record PublicProductPageResponse(
        List<PublicProductResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
