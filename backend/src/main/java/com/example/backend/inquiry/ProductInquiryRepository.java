package com.example.backend.inquiry;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductInquiryRepository extends JpaRepository<ProductInquiry, Long> {
    List<ProductInquiry> findByBuyerIdOrderByUpdatedAtDesc(Long buyerId);
    Optional<ProductInquiry> findByIdAndBuyerId(Long id, Long buyerId);
    List<ProductInquiry> findBySellerIdOrderByUpdatedAtDesc(Long sellerId);
    List<ProductInquiry> findBySellerIdAndStatusOrderByUpdatedAtDesc(Long sellerId, InquiryStatus status);
    Optional<ProductInquiry> findByIdAndSellerId(Long id, Long sellerId);
}
