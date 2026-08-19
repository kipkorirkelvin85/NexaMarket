package com.example.backend.finance.payout;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentPayoutEventRepository extends JpaRepository<AgentPayoutEvent, Long> {
    List<AgentPayoutEvent> findByPayoutIdOrderByOccurredAtAscIdAsc(Long payoutId);
}
