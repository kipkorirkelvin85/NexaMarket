package com.example.backend.audit;

import com.example.backend.audit.dto.AdminAuditDtos.AuditLogResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {
    private final AdminAuditService service;

    public AdminAuditController(AdminAuditService service) {
        this.service = service;
    }

    @GetMapping
    public List<AuditLogResponse> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action
    ) {
        return service.list(entityType, action);
    }

    @GetMapping("/{id}")
    public AuditLogResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
