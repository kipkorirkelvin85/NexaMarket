package com.example.backend.refund;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundEvidenceRepository extends JpaRepository<RefundEvidence, Long> {
    List<RefundEvidence> findByRefundRequestIdOrderByIdAsc(Long refundRequestId);
}
