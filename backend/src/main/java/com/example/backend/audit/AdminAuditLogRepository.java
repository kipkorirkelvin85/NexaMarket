package com.example.backend.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {
    List<AdminAuditLog> findTop500ByOrderByOccurredAtDescIdDesc();
    List<AdminAuditLog> findTop500ByEntityTypeOrderByOccurredAtDescIdDesc(String entityType);
    List<AdminAuditLog> findTop500ByActionOrderByOccurredAtDescIdDesc(String action);
}
