package com.example.backend.agent.promotion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentPromotionRepository extends JpaRepository<AgentPromotion, Long> {
    Optional<AgentPromotion> findByAgentIdAndProductId(Long agentId, Long productId);
    List<AgentPromotion> findAllByAgentIdAndStatusOrderByUpdatedAtDesc(Long agentId, AgentPromotionStatus status);
    boolean existsByAgentIdAndProductIdAndStatus(Long agentId, Long productId, AgentPromotionStatus status);
    List<AgentPromotion> findByProductIdAndStatus(Long productId, AgentPromotionStatus status);
}
