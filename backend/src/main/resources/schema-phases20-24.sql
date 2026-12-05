-- ============================================================================
-- PROJECTGUARD — PHASES 20–24 DATABASE SCHEMA
-- Change Impact Analysis, Traceability, Quality Evaluation, Technical Defense,
-- and Unified Project Readiness Report
-- ============================================================================

-- ── 1. ENHANCE EXISTING project_requirements TABLE (PHASES 20 & 21) ──────────
DELIMITER //

DROP PROCEDURE IF EXISTS upgrade_phases20_24_schema //
CREATE PROCEDURE upgrade_phases20_24_schema()
BEGIN
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'req_code') THEN
        ALTER TABLE project_requirements ADD COLUMN req_code VARCHAR(40) NULL;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'title') THEN
        ALTER TABLE project_requirements ADD COLUMN title VARCHAR(200) NULL;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'category') THEN
        ALTER TABLE project_requirements ADD COLUMN category VARCHAR(40) NULL DEFAULT 'FUNCTIONAL';
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'priority') THEN
        ALTER TABLE project_requirements ADD COLUMN priority VARCHAR(20) NULL DEFAULT 'MEDIUM';
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'complexity_level') THEN
        ALTER TABLE project_requirements ADD COLUMN complexity_level VARCHAR(20) NULL DEFAULT 'MEDIUM';
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'version_number') THEN
        ALTER TABLE project_requirements ADD COLUMN version_number INT NOT NULL DEFAULT 1;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'status') THEN
        ALTER TABLE project_requirements ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'student_profile_id') THEN
        ALTER TABLE project_requirements ADD COLUMN student_profile_id BIGINT NULL;
        ALTER TABLE project_requirements ADD CONSTRAINT fk_preq_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'created_at') THEN
        ALTER TABLE project_requirements ADD COLUMN created_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_requirements' AND COLUMN_NAME = 'updated_at') THEN
        ALTER TABLE project_requirements ADD COLUMN updated_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;
    END IF;

    -- Enhance existing Phase 18 project_viva_questions table (Phase 23)
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_viva_questions' AND COLUMN_NAME = 'key_points_json') THEN
        ALTER TABLE project_viva_questions ADD COLUMN key_points_json TEXT NULL;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_viva_questions' AND COLUMN_NAME = 'related_component') THEN
        ALTER TABLE project_viva_questions ADD COLUMN related_component VARCHAR(150) NULL;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_viva_questions' AND COLUMN_NAME = 'source_of_information') THEN
        ALTER TABLE project_viva_questions ADD COLUMN source_of_information VARCHAR(255) NULL;
    END IF;
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_viva_questions' AND COLUMN_NAME = 'generation_source') THEN
        ALTER TABLE project_viva_questions ADD COLUMN generation_source VARCHAR(40) NULL DEFAULT 'RULE_BASED';
    END IF;
END //

DELIMITER ;

CALL upgrade_phases20_24_schema();
DROP PROCEDURE IF EXISTS upgrade_phases20_24_schema;

-- ── 2. PHASE 20: PROJECT CHANGE & IMPACT ANALYSIS ────────────────────────────

CREATE TABLE IF NOT EXISTS requirement_change_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    requirement_id BIGINT NULL,
    change_code VARCHAR(40) NOT NULL UNIQUE,
    requirement_title_before VARCHAR(200) NULL,
    requirement_text_before TEXT NULL,
    complexity_before VARCHAR(30) NULL,
    priority_before VARCHAR(20) NULL,
    requirement_title_after VARCHAR(200) NOT NULL,
    requirement_text_after TEXT NOT NULL,
    complexity_after VARCHAR(30) NOT NULL,
    priority_after VARCHAR(20) NOT NULL,
    change_reason TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    impact_level VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    additional_effort_hours DOUBLE NOT NULL DEFAULT 0.0,
    timeline_impact_days INT NOT NULL DEFAULT 0,
    timeline_impact_weeks DOUBLE NOT NULL DEFAULT 0.0,
    complexity_delta_score DOUBLE NOT NULL DEFAULT 0.0,
    tech_compatibility_impact TEXT NULL,
    architecture_impact_summary TEXT NULL,
    implementation_impact_summary TEXT NULL,
    additional_skills_json TEXT NULL,
    affected_components_json TEXT NULL,
    affected_milestones_json TEXT NULL,
    affected_tasks_json TEXT NULL,
    new_technical_risks_json TEXT NULL,
    recommended_mitigations_json TEXT NULL,
    assumptions_explanation TEXT NULL,
    requested_by_user_id BIGINT NULL,
    reviewed_by_user_id BIGINT NULL,
    review_comments TEXT NULL,
    reviewed_at DATETIME NULL,
    applied_to_planning BOOLEAN NOT NULL DEFAULT FALSE,
    applied_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_rcr_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_rcr_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_rcr_req FOREIGN KEY (requirement_id) REFERENCES project_requirements(id) ON DELETE SET NULL,
    CONSTRAINT fk_rcr_req_user FOREIGN KEY (requested_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_rcr_rev_user FOREIGN KEY (reviewed_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_rcr_project (project_id),
    INDEX idx_rcr_student (student_profile_id),
    INDEX idx_rcr_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS requirement_version_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    change_request_id BIGINT NULL,
    requirement_id BIGINT NULL,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    requirement_title VARCHAR(200) NULL,
    requirement_text TEXT NOT NULL,
    action_type VARCHAR(40) NOT NULL,
    actor_username VARCHAR(100) NOT NULL,
    actor_role VARCHAR(30) NULL,
    notes TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rvh_chg FOREIGN KEY (change_request_id) REFERENCES requirement_change_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_rvh_req FOREIGN KEY (requirement_id) REFERENCES project_requirements(id) ON DELETE SET NULL,
    CONSTRAINT fk_rvh_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_rvh_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_rvh_project (project_id),
    INDEX idx_rvh_chg (change_request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 3. PHASE 21: REQUIREMENT-DESIGN-IMPLEMENTATION TRACEABILITY ──────────────

CREATE TABLE IF NOT EXISTS traceability_design_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    design_code VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    component_type VARCHAR(50) NOT NULL DEFAULT 'ARCHITECTURE',
    reference_path VARCHAR(255) NULL,
    description TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tdi_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tdi_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_tdi_proj_stu (project_id, student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS traceability_impl_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    impl_code VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    artifact_type VARCHAR(50) NOT NULL DEFAULT 'CLASS',
    file_or_class_ref VARCHAR(255) NOT NULL,
    module_name VARCHAR(100) NULL,
    description TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tii_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tii_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_tii_proj_stu (project_id, student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS traceability_test_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    test_code VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    test_type VARCHAR(40) NOT NULL DEFAULT 'INTEGRATION',
    test_reference VARCHAR(255) NOT NULL,
    execution_status VARCHAR(30) NOT NULL DEFAULT 'NOT_RUN',
    last_verified_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tti_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tti_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_tti_proj_stu (project_id, student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS traceability_links (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    source_id BIGINT NOT NULL,
    target_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by_username VARCHAR(100) NULL,
    verified_at DATETIME NULL,
    notes TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tl_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tl_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    UNIQUE KEY uk_tl_unique_edge (project_id, student_profile_id, source_type, source_id, target_type, target_id),
    INDEX idx_tl_proj_stu (project_id, student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 4. PHASE 22: PROJECT QUALITY EVALUATION ──────────────────────────────────

CREATE TABLE IF NOT EXISTS quality_scoring_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_name VARCHAR(100) NOT NULL UNIQUE,
    req_coverage_weight DOUBLE NOT NULL DEFAULT 20.0,
    testing_weight DOUBLE NOT NULL DEFAULT 20.0,
    documentation_weight DOUBLE NOT NULL DEFAULT 15.0,
    architecture_weight DOUBLE NOT NULL DEFAULT 20.0,
    security_weight DOUBLE NOT NULL DEFAULT 15.0,
    code_quality_weight DOUBLE NOT NULL DEFAULT 10.0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by_username VARCHAR(100) NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_quality_evaluations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    quality_audit_id BIGINT NULL,
    config_id BIGINT NULL,
    requirement_coverage_score DOUBLE NULL,
    req_coverage_evidence_mode VARCHAR(30) NOT NULL,
    testing_completeness_score DOUBLE NULL,
    testing_evidence_mode VARCHAR(30) NOT NULL,
    documentation_completeness_score DOUBLE NULL,
    documentation_evidence_mode VARCHAR(30) NOT NULL,
    architecture_quality_score DOUBLE NULL,
    architecture_evidence_mode VARCHAR(30) NOT NULL,
    security_checklist_score DOUBLE NULL,
    security_evidence_mode VARCHAR(30) NOT NULL,
    code_quality_score DOUBLE NULL,
    code_quality_evidence_mode VARCHAR(30) NOT NULL DEFAULT 'NOT_AVAILABLE',
    overall_quality_score DOUBLE NOT NULL DEFAULT 0.0,
    score_delta_from_previous DOUBLE NULL,
    weights_snapshot_json TEXT NULL,
    gaps_json TEXT NULL,
    recommendations_json TEXT NULL,
    methodology_notes TEXT NULL,
    evaluated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pqe_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pqe_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_pqe_audit FOREIGN KEY (quality_audit_id) REFERENCES project_quality_audits(id) ON DELETE SET NULL,
    CONSTRAINT fk_pqe_cfg FOREIGN KEY (config_id) REFERENCES quality_scoring_configs(id) ON DELETE SET NULL,
    INDEX idx_pqe_proj_stu (project_id, student_profile_id, evaluated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 5. PHASE 23: VIVA PRACTICE HISTORY ───────────────────────────────────────

CREATE TABLE IF NOT EXISTS viva_practice_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    viva_question_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    submitted_answer TEXT NOT NULL,
    matched_key_points_json TEXT NULL,
    missing_key_points_json TEXT NULL,
    feedback_summary TEXT NULL,
    score_percentage DOUBLE NOT NULL DEFAULT 0.0,
    attempted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vpa_q FOREIGN KEY (viva_question_id) REFERENCES project_viva_questions(id) ON DELETE CASCADE,
    CONSTRAINT fk_vpa_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_vpa_q (viva_question_id),
    INDEX idx_vpa_stu (student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 6. PHASE 24: UNIFIED PROJECT READINESS REPORT ────────────────────────────

CREATE TABLE IF NOT EXISTS readiness_report_configs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_name VARCHAR(100) NOT NULL UNIQUE,
    feasibility_weight DOUBLE NOT NULL DEFAULT 10.0,
    skill_readiness_weight DOUBLE NOT NULL DEFAULT 12.0,
    tech_fit_weight DOUBLE NOT NULL DEFAULT 12.0,
    timeline_readiness_weight DOUBLE NOT NULL DEFAULT 12.0,
    risk_status_weight DOUBLE NOT NULL DEFAULT 12.0,
    req_coverage_weight DOUBLE NOT NULL DEFAULT 10.0,
    traceability_weight DOUBLE NOT NULL DEFAULT 12.0,
    quality_weight DOUBLE NOT NULL DEFAULT 12.0,
    defense_weight DOUBLE NOT NULL DEFAULT 8.0,
    ready_threshold DOUBLE NOT NULL DEFAULT 80.0,
    improvements_threshold DOUBLE NOT NULL DEFAULT 55.0,
    minimum_required_dimensions INT NOT NULL DEFAULT 5,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by_username VARCHAR(100) NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_readiness_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    report_code VARCHAR(50) NOT NULL UNIQUE,
    final_verdict VARCHAR(40) NOT NULL,
    overall_weighted_score DOUBLE NULL,
    available_dimensions_count INT NOT NULL DEFAULT 0,
    total_dimensions_count INT NOT NULL DEFAULT 9,
    stale_dimensions_count INT NOT NULL DEFAULT 0,
    dimension_breakdown_json LONGTEXT NOT NULL,
    critical_blockers_json TEXT NULL,
    missing_evidence_json TEXT NULL,
    recommended_actions_json TEXT NULL,
    strengths_json TEXT NULL,
    weaknesses_json TEXT NULL,
    final_explanation TEXT NULL,
    methodology_notes TEXT NULL,
    generated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_prr_proj FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_prr_stu FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_prr_proj_stu (project_id, student_profile_id, generated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed default configs idempotently
INSERT INTO quality_scoring_configs (config_name, req_coverage_weight, testing_weight, documentation_weight, architecture_weight, security_weight, code_quality_weight, is_active, updated_by_username)
SELECT 'DEFAULT_QUALITY_WEIGHTS', 20.0, 20.0, 15.0, 20.0, 15.0, 10.0, TRUE, 'SYSTEM'
WHERE NOT EXISTS (SELECT 1 FROM quality_scoring_configs WHERE config_name = 'DEFAULT_QUALITY_WEIGHTS');

INSERT INTO readiness_report_configs (config_name, feasibility_weight, skill_readiness_weight, tech_fit_weight, timeline_readiness_weight, risk_status_weight, req_coverage_weight, traceability_weight, quality_weight, defense_weight, ready_threshold, improvements_threshold, minimum_required_dimensions, is_active, updated_by_username)
SELECT 'DEFAULT_READINESS_CONFIG', 10.0, 12.0, 12.0, 12.0, 12.0, 10.0, 12.0, 12.0, 8.0, 80.0, 55.0, 5, TRUE, 'SYSTEM'
WHERE NOT EXISTS (SELECT 1 FROM readiness_report_configs WHERE config_name = 'DEFAULT_READINESS_CONFIG');

