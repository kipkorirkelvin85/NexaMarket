package com.example.backend.finance.wallet;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentWalletRepository extends JpaRepository<AgentWalletEntry, Long> {
    List<AgentWalletEntry> findByAgentIdOrderByOccurredAtDescIdDesc(Long agentId);
    boolean existsByCommissionIdAndEntryType(Long commissionId, AgentWalletEntryType entryType);
    boolean existsByPayoutIdAndEntryType(Long payoutId, AgentWalletEntryType entryType);
}
