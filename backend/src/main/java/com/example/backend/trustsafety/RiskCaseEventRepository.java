package com.example.backend.trustsafety; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface RiskCaseEventRepository extends JpaRepository<RiskCaseEvent,Long>{ List<RiskCaseEvent> findByRiskCaseIdOrderByCreatedAtAscIdAsc(Long caseId); }
