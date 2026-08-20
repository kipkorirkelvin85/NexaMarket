package com.example.backend.refund;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, Long> {
    List<RefundRequest> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);
    Optional<RefundRequest> findByIdAndBuyerId(Long id, Long buyerId);
    List<RefundRequest> findAllByOrderByCreatedAtDesc();
    List<RefundRequest> findByOrderIdAndStatusOrderByCreatedAtAsc(Long orderId, RefundRequestStatus status);
    boolean existsByOrderIdAndStatusIn(Long orderId, Collection<RefundRequestStatus> statuses);
    long countByBuyerId(Long buyerId);
}
