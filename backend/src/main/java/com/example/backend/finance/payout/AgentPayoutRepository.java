package com.example.backend.finance.payout;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentPayoutRepository extends JpaRepository<AgentPayout, Long> {
    List<AgentPayout> findByAgentIdOrderByCreatedAtDesc(Long agentId);
    List<AgentPayout> findByStatusOrderByRequestedAtAsc(AgentPayoutStatus status);
    List<AgentPayout> findAllByOrderByCreatedAtDesc();
    long countByAgentIdAndStatus(Long agentId, AgentPayoutStatus status);
}
