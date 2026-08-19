package com.example.backend.finance.commission;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentCommissionEventRepository extends JpaRepository<AgentCommissionEvent, Long> {
    List<AgentCommissionEvent> findByCommissionIdOrderByOccurredAtAscIdAsc(Long commissionId);
}
