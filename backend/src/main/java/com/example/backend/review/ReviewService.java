package com.example.backend.review;

import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductRepository;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.order.OrderItemRepository;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import com.example.backend.review.dto.ReviewDtos.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewService {
    private final ProductReviewRepository reviews;
    private final ProductRepository products;
    private final UserRepository users;
    private final OrderItemRepository orderItems;

    public ReviewService(ProductReviewRepository reviews, ProductRepository products, UserRepository users, OrderItemRepository orderItems) {
        this.reviews = reviews;
        this.products = products;
        this.users = users;
        this.orderItems = orderItems;
    }

    @Transactional(readOnly = true)
    public List<ProductReviewResponse> publicReviews(Long productId) {
        requireProduct(productId);
        return reviews.findByProductIdOrderByCreatedAtDescIdDesc(productId).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public ReviewSummaryResponse summary(Long productId) {
        requireProduct(productId);
        long count = reviews.countByProductId(productId);
        Double average = reviews.averageRatingByProductId(productId);
        double rounded = average == null ? 0.0 : BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP).doubleValue();
        return new ReviewSummaryResponse(rounded, count);
    }

    @Transactional(readOnly = true)
    public ReviewEligibilityResponse eligibility(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        requireProduct(productId);
        boolean eligible = orderItems.existsDeliveredPurchase(buyer.getId(), productId);
        boolean hasReview = reviews.existsByBuyerIdAndProductId(buyer.getId(), productId);
        String message = eligible ? null : "You can review this product after a delivered NexaMarket purchase.";
        return new ReviewEligibilityResponse(eligible, hasReview, message);
    }

    @Transactional(readOnly = true)
    public BuyerReviewMineResponse mine(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        requireProduct(productId);
        return reviews.findByBuyerIdAndProductId(buyer.getId(), productId)
                .map(review -> new BuyerReviewMineResponse(true, response(review)))
                .orElseGet(() -> new BuyerReviewMineResponse(false, null));
    }

    @Transactional
    public ProductReviewResponse create(Jwt jwt, Long productId, ReviewRequest request) {
        User buyer = currentBuyer(jwt);
        Product product = requireProduct(productId);
        if (!orderItems.existsDeliveredPurchase(buyer.getId(), productId)) {
            throw new IllegalStateException("A delivered NexaMarket purchase is required before reviewing this product.");
        }
        if (reviews.existsByBuyerIdAndProductId(buyer.getId(), productId)) {
            throw new IllegalStateException("You have already reviewed this product. Update your existing review instead.");
        }
        ProductReview review = new ProductReview();
        review.setBuyer(buyer);
        review.setProduct(product);
        review.setRating((byte) request.rating());
        review.setReviewText(request.reviewText().trim());
        return response(reviews.saveAndFlush(review));
    }

    @Transactional
    public ProductReviewResponse update(Jwt jwt, Long productId, ReviewRequest request) {
        User buyer = currentBuyer(jwt);
        ProductReview review = reviews.findByBuyerIdAndProductId(buyer.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Your review for this product was not found."));
        review.setRating((byte) request.rating());
        review.setReviewText(request.reviewText().trim());
        return response(reviews.saveAndFlush(review));
    }

    @Transactional
    public void delete(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        ProductReview review = reviews.findByBuyerIdAndProductId(buyer.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Your review for this product was not found."));
        reviews.delete(review);
    }

    private Product requireProduct(Long productId) {
        return products.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found."));
    }

    private User currentBuyer(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Buyer account not found."));
        if (user.getStatus() != UserStatus.ACTIVE) throw new IllegalStateException("Buyer account is not active.");
        return user;
    }

    private ProductReviewResponse response(ProductReview review) {
        User buyer = review.getBuyer();
        String first = buyer.getFirstName() == null || buyer.getFirstName().isBlank() ? "Buyer" : buyer.getFirstName().trim();
        String lastInitial = buyer.getLastName() == null || buyer.getLastName().isBlank() ? "" : " " + Character.toUpperCase(buyer.getLastName().trim().charAt(0)) + ".";
        return new ProductReviewResponse(review.getId(), review.getProduct().getId(), first + lastInitial,
                review.getRating(), review.getReviewText(), true, review.getCreatedAt(), review.getUpdatedAt());
    }
}
