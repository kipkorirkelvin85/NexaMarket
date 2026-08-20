package com.example.backend.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    List<ProductReview> findByProductIdOrderByCreatedAtDescIdDesc(Long productId);
    Optional<ProductReview> findByBuyerIdAndProductId(Long buyerId, Long productId);
    boolean existsByBuyerIdAndProductId(Long buyerId, Long productId);
    long countByProductId(Long productId);

    @Query("select avg(r.rating) from ProductReview r where r.product.id = :productId")
    Double averageRatingByProductId(@Param("productId") Long productId);
}
