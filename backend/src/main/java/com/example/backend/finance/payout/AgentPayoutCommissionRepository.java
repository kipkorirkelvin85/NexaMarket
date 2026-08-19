package com.example.backend.finance.payout;

import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.util.List;

public interface AgentPayoutCommissionRepository extends JpaRepository<AgentPayoutCommission, Long> {
    List<AgentPayoutCommission> findByPayoutIdOrderByIdAsc(Long payoutId);
    List<AgentPayoutCommission> findByCommissionId(Long commissionId);
}
