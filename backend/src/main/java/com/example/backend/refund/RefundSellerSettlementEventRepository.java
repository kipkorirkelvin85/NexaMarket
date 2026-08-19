package com.example.backend.refund;

import com.example.backend.finance.settlement.SellerSettlementEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundSellerSettlementEventRepository extends JpaRepository<SellerSettlementEvent, Long> {}
