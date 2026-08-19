package com.example.backend.finance.settlement;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SellerSettlementEventRepository extends JpaRepository<SellerSettlementEvent, Long> {
    List<SellerSettlementEvent> findBySettlementIdOrderByOccurredAtAscIdAsc(Long settlementId);
}
