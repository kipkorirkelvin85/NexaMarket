package com.example.backend.inquiry;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductInquiryMessageRepository extends JpaRepository<ProductInquiryMessage, Long> {
    List<ProductInquiryMessage> findByInquiryIdOrderByCreatedAtAsc(Long inquiryId);
}
