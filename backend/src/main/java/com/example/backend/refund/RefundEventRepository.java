package com.example.backend.refund;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundEventRepository extends JpaRepository<RefundEvent, Long> {
    List<RefundEvent> findByRefundRequestIdOrderByOccurredAtAscIdAsc(Long refundRequestId);
}
