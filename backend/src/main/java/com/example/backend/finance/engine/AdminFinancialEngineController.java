package com.example.backend.finance.engine;
import com.example.backend.finance.engine.dto.FinancialSnapshotResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/finance/snapshots")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFinancialEngineController {
 private final FinancialEngineService service;
 public AdminFinancialEngineController(FinancialEngineService service){this.service=service;}
 @GetMapping public List<FinancialSnapshotResponse> list(){return service.adminSnapshots();}
 @GetMapping("/{sellerOrderId}") public FinancialSnapshotResponse get(@PathVariable Long sellerOrderId){return service.adminSnapshot(sellerOrderId);}
}
