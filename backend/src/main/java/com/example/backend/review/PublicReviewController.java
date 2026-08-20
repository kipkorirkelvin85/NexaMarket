package com.example.backend.review;

import com.example.backend.review.dto.ReviewDtos.ProductReviewResponse;
import com.example.backend.review.dto.ReviewDtos.ReviewSummaryResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog/products/{productId}/reviews")
public class PublicReviewController {
    private final ReviewService service;
    public PublicReviewController(ReviewService service) { this.service = service; }

    @GetMapping
    public List<ProductReviewResponse> list(@PathVariable Long productId) { return service.publicReviews(productId); }

    @GetMapping("/summary")
    public ReviewSummaryResponse summary(@PathVariable Long productId) { return service.summary(productId); }
}
