package com.example.backend.audit;

import com.example.backend.audit.dto.AdminAuditDtos.AuditLogResponse;
import com.example.backend.common.exception.ResourceNotFoundException;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminAuditService {
    private final AdminAuditLogRepository logs;
    private final ObjectMapper objectMapper;

    public AdminAuditService(AdminAuditLogRepository logs, ObjectMapper objectMapper) {
        this.logs = logs;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(
            Jwt jwt,
            HttpServletRequest request,
            String action,
            String entityType,
            Object entityId,
            Object oldValue,
            Object newValue,
            Object metadata
    ) {
        AdminAuditLog log = new AdminAuditLog();
        log.setActorUserId(subject(jwt));
        log.setActorEmail(email(jwt));
        log.setActorRole(role(jwt));
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(String.valueOf(entityId));
        log.setOldValue(json(oldValue));
        log.setNewValue(json(newValue));
        log.setMetadata(json(metadata));
        log.setIpAddress(clientIp(request));
        log.setUserAgent(trim(request == null ? null : request.getHeader("User-Agent"), 1000));
        log.setOccurredAt(Instant.now());
        logs.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> list(String entityType, String action) {
        List<AdminAuditLog> rows;
        if (entityType != null && !entityType.isBlank()) {
            rows = logs.findTop500ByEntityTypeOrderByOccurredAtDescIdDesc(entityType.trim());
        } else if (action != null && !action.isBlank()) {
            rows = logs.findTop500ByActionOrderByOccurredAtDescIdDesc(action.trim());
        } else {
            rows = logs.findTop500ByOrderByOccurredAtDescIdDesc();
        }
        return rows.stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public AuditLogResponse get(Long id) {
        return response(logs.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log not found.")));
    }

    private AuditLogResponse response(AdminAuditLog log) {
        return new AuditLogResponse(
                log.getId(), log.getActorUserId(), log.getActorEmail(), log.getActorRole(),
                log.getAction(), log.getEntityType(), log.getEntityId(),
                log.getOldValue(), log.getNewValue(), log.getMetadata(),
                log.getIpAddress(), log.getUserAgent(), log.getOccurredAt()
        );
    }

    private String json(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "{\"serializationError\":true}";
        }
    }

    private Long subject(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) return null;
        try { return Long.valueOf(jwt.getSubject()); }
        catch (NumberFormatException ex) { return null; }
    }

    private String email(Jwt jwt) {
        if (jwt == null) return null;
        String email = jwt.getClaimAsString("email");
        if (email != null && !email.isBlank()) return email.trim();
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred == null || preferred.isBlank() ? null : preferred.trim();
    }

    private String role(Jwt jwt) {
        if (jwt == null) return "ADMIN";
        Object roles = jwt.getClaims().get("roles");
        if (roles == null) roles = jwt.getClaims().get("authorities");
        return trim(roles == null ? "ADMIN" : String.valueOf(roles), 80);
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        String value = forwarded != null && !forwarded.isBlank()
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr();
        return trim(value, 80);
    }

    private String trim(String value, int max) {
        if (value == null) return null;
        String cleaned = value.trim();
        return cleaned.length() <= max ? cleaned : cleaned.substring(0, max);
    }

    public static Map<String, Object> metadata(Object... pairs) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
