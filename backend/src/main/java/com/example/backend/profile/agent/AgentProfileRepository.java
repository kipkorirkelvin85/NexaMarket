package com.example.backend.profile.agent;

import com.example.backend.profile.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentProfileRepository extends JpaRepository<AgentProfile, Long> {
    Optional<AgentProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    boolean existsByAgentCode(String agentCode);
    List<AgentProfile> findAllByVerificationStatus(VerificationStatus verificationStatus);
}
