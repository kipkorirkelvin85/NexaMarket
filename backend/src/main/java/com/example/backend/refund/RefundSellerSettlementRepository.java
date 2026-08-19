package com.example.backend.refund;

import com.example.backend.finance.settlement.SellerSettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundSellerSettlementRepository extends JpaRepository<SellerSettlement, Long> {
    List<SellerSettlement> findBySellerOrderIdOrderByCreatedAtDesc(Long sellerOrderId);
}
