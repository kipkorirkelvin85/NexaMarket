package com.example.backend.finance.commission;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgentCommissionRepository extends JpaRepository<AgentCommission, Long> {
    Optional<AgentCommission> findByAgentIdAndSellerOrderId(Long agentId, Long sellerOrderId);
    Optional<AgentCommission> findByFinancialSnapshotId(Long financialSnapshotId);
    List<AgentCommission> findByAgentIdOrderByCreatedAtDesc(Long agentId);
    List<AgentCommission> findByAgentIdAndStatusOrderByAvailableAtAscIdAsc(Long agentId, AgentCommissionStatus status);
    List<AgentCommission> findAllByOrderByCreatedAtDesc();
    long countByAgentIdAndStatus(Long agentId, AgentCommissionStatus status);
}
