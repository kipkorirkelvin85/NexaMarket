package com.example.backend.catalog.media.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReorderProductMediaRequest(@NotEmpty List<Long> imageIds) {}
