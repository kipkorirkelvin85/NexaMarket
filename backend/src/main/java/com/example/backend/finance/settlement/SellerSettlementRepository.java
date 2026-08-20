package com.example.backend.finance.settlement;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SellerSettlementRepository extends JpaRepository<SellerSettlement, Long> {
    List<SellerSettlement> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<SellerSettlement> findAllByOrderByCreatedAtDesc();
    boolean existsBySellerOrderIdAndStatusIn(Long sellerOrderId, List<SellerSettlementStatus> statuses);
    long countBySellerIdAndStatus(Long sellerId, SellerSettlementStatus status);
}
