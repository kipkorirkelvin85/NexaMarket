CREATE TABLE risk_cases (
 id BIGINT NOT NULL AUTO_INCREMENT, case_number VARCHAR(40) NOT NULL, status VARCHAR(30) NOT NULL,
 severity VARCHAR(20) NOT NULL, primary_domain VARCHAR(30) NOT NULL, subject_user_id BIGINT NOT NULL,
 subject_role VARCHAR(30) NULL, subject_entity_type VARCHAR(60) NULL, subject_entity_id VARCHAR(100) NULL,
 summary VARCHAR(1000) NOT NULL, assigned_admin_user_id BIGINT NULL, resolution_code VARCHAR(60) NULL,
 resolution_note TEXT NULL, opened_at TIMESTAMP(6) NOT NULL, reviewed_at TIMESTAMP(6) NULL,
 resolved_at TIMESTAMP(6) NULL, dismissed_at TIMESTAMP(6) NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 PRIMARY KEY (id), CONSTRAINT uk_risk_cases_number UNIQUE (case_number),
 CONSTRAINT fk_risk_cases_subject FOREIGN KEY (subject_user_id) REFERENCES users(id) ON DELETE RESTRICT,
 CONSTRAINT fk_risk_cases_assignee FOREIGN KEY (assigned_admin_user_id) REFERENCES users(id) ON DELETE SET NULL,
 INDEX idx_risk_cases_status_severity (status, severity), INDEX idx_risk_cases_subject (subject_user_id),
 INDEX idx_risk_cases_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE risk_signals (
 id BIGINT NOT NULL AUTO_INCREMENT, risk_case_id BIGINT NULL, signal_type VARCHAR(100) NOT NULL,
 severity VARCHAR(20) NOT NULL, subject_user_id BIGINT NOT NULL, subject_entity_type VARCHAR(60) NULL,
 subject_entity_id VARCHAR(100) NULL, source_entity_type VARCHAR(60) NULL, source_entity_id VARCHAR(100) NULL,
 summary VARCHAR(1000) NOT NULL, details TEXT NULL, metadata TEXT NULL, deduplication_key VARCHAR(255) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), PRIMARY KEY (id),
 CONSTRAINT uk_risk_signals_dedup UNIQUE (deduplication_key),
 CONSTRAINT fk_risk_signals_case FOREIGN KEY (risk_case_id) REFERENCES risk_cases(id) ON DELETE SET NULL,
 CONSTRAINT fk_risk_signals_subject FOREIGN KEY (subject_user_id) REFERENCES users(id) ON DELETE RESTRICT,
 INDEX idx_risk_signals_subject_created (subject_user_id, created_at), INDEX idx_risk_signals_case (risk_case_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_safety_reports (
 id BIGINT NOT NULL AUTO_INCREMENT, report_number VARCHAR(40) NOT NULL, reporter_user_id BIGINT NOT NULL,
 reported_user_id BIGINT NOT NULL, reported_entity_type VARCHAR(60) NOT NULL, reported_entity_id VARCHAR(100) NOT NULL,
 reason_code VARCHAR(80) NOT NULL, description TEXT NOT NULL, related_order_id BIGINT NULL,
 related_seller_order_id BIGINT NULL, related_product_id BIGINT NULL, related_inquiry_id BIGINT NULL,
 related_referral_id BIGINT NULL, status VARCHAR(30) NOT NULL, risk_case_id BIGINT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), reviewed_at TIMESTAMP(6) NULL, resolved_at TIMESTAMP(6) NULL,
 PRIMARY KEY (id), CONSTRAINT uk_safety_reports_number UNIQUE (report_number),
 CONSTRAINT fk_safety_reports_reporter FOREIGN KEY (reporter_user_id) REFERENCES users(id) ON DELETE RESTRICT,
 CONSTRAINT fk_safety_reports_subject FOREIGN KEY (reported_user_id) REFERENCES users(id) ON DELETE RESTRICT,
 CONSTRAINT fk_safety_reports_case FOREIGN KEY (risk_case_id) REFERENCES risk_cases(id) ON DELETE SET NULL,
 INDEX idx_safety_reports_reporter_created (reporter_user_id, created_at),
 INDEX idx_safety_reports_subject_created (reported_user_id, created_at), INDEX idx_safety_reports_case (risk_case_id),
 INDEX idx_safety_reports_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE risk_case_events (
 id BIGINT NOT NULL AUTO_INCREMENT, risk_case_id BIGINT NOT NULL, event_type VARCHAR(60) NOT NULL,
 actor_user_id BIGINT NULL, note TEXT NULL, old_status VARCHAR(30) NULL, new_status VARCHAR(30) NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), PRIMARY KEY (id),
 CONSTRAINT fk_risk_case_events_case FOREIGN KEY (risk_case_id) REFERENCES risk_cases(id) ON DELETE CASCADE,
 CONSTRAINT fk_risk_case_events_actor FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE SET NULL,
 INDEX idx_risk_case_events_case_created (risk_case_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE risk_case_links (
 id BIGINT NOT NULL AUTO_INCREMENT, risk_case_id BIGINT NOT NULL, entity_type VARCHAR(60) NOT NULL,
 entity_id VARCHAR(100) NOT NULL, created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), PRIMARY KEY (id),
 CONSTRAINT fk_risk_case_links_case FOREIGN KEY (risk_case_id) REFERENCES risk_cases(id) ON DELETE CASCADE,
 CONSTRAINT uk_risk_case_links_entity UNIQUE (risk_case_id, entity_type, entity_id), INDEX idx_risk_case_links_case (risk_case_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
