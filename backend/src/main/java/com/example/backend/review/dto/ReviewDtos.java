package com.example.backend.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ReviewDtos {
    private ReviewDtos() {}

    public record ReviewRequest(
            @Min(value = 1, message = "Rating must be between 1 and 5.")
            @Max(value = 5, message = "Rating must be between 1 and 5.")
            int rating,
            @NotBlank(message = "Review text is required.")
            @Size(min = 3, max = 2000, message = "Review text must be between 3 and 2000 characters.")
            String reviewText
    ) {}

    public record ProductReviewResponse(
            Long id,
            Long productId,
            String reviewerName,
            int rating,
            String reviewText,
            boolean verifiedPurchase,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ReviewSummaryResponse(double averageRating, long reviewCount) {}

    public record ReviewEligibilityResponse(boolean eligible, boolean hasReview, String message) {}

    public record BuyerReviewMineResponse(boolean exists, ProductReviewResponse review) {}
}
