package com.example.backend.trustsafety;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface RiskSignalRepository extends JpaRepository<RiskSignal,Long>{ boolean existsByDeduplicationKey(String key); List<RiskSignal> findByRiskCaseIdOrderByCreatedAtAscIdAsc(Long caseId); long countByRiskCaseId(Long caseId); }
