package com.example.backend.finance.engine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface FinancialEventRepository extends JpaRepository<FinancialEvent,Long>{
 List<FinancialEvent> findByFinancialSnapshotIdOrderByOccurredAtAscIdAsc(Long financialSnapshotId);
}
