package com.example.backend.refund;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundSellerAllocationRepository extends JpaRepository<RefundSellerAllocation, Long> {
    List<RefundSellerAllocation> findByRefundRequestIdOrderByIdAsc(Long refundRequestId);
    List<RefundSellerAllocation> findBySellerOrderSellerIdOrderByCreatedAtDesc(Long sellerId);
}
