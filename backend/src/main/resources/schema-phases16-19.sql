-- ============================================================================
-- PROJECTGUARD — PHASES 16–19 DATABASE SCHEMA
-- PHASE 16: TEAM COLLABORATION
-- PHASE 17: INTELLIGENT LEARNING ASSISTANT
-- PHASE 18: PROJECT QUALITY & DEFENSE PREPARATION
-- PHASE 19: PRODUCTION DEPLOYMENT & PLATFORM ADMINISTRATION
-- ============================================================================

-- ── PHASE 16: TEAM COLLABORATION ────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS project_teams (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    project_id BIGINT NULL,
    created_by_user_id BIGINT NOT NULL,
    invite_code VARCHAR(32) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_team_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_team_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_team_project (project_id),
    INDEX idx_team_creator (created_by_user_id),
    INDEX idx_team_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS team_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    student_profile_id BIGINT NULL,
    team_role VARCHAR(30) NOT NULL DEFAULT 'DEVELOPER',
    invitation_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    invited_by_user_id BIGINT NULL,
    joined_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_team_member UNIQUE (team_id, user_id),
    CONSTRAINT fk_tm_team FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE CASCADE,
    CONSTRAINT fk_tm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_tm_profile FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE SET NULL,
    CONSTRAINT fk_tm_invited_by FOREIGN KEY (invited_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_tm_team (team_id),
    INDEX idx_tm_user (user_id),
    INDEX idx_tm_status (invitation_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS team_discussions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    project_id BIGINT NULL,
    task_id BIGINT NULL,
    author_user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_td_team FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE CASCADE,
    CONSTRAINT fk_td_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_td_task FOREIGN KEY (task_id) REFERENCES project_tasks(id) ON DELETE SET NULL,
    CONSTRAINT fk_td_author FOREIGN KEY (author_user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_td_team (team_id),
    INDEX idx_td_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS team_activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    team_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NULL,
    entity_id BIGINT NULL,
    summary TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tal_team FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE CASCADE,
    CONSTRAINT fk_tal_actor FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_tal_team (team_id),
    INDEX idx_tal_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── PHASE 17: INTELLIGENT LEARNING ASSISTANT ────────────────────────────────

CREATE TABLE IF NOT EXISTS learning_paths (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    project_id BIGINT NULL,
    title VARCHAR(200) NOT NULL,
    summary TEXT NULL,
    generation_source VARCHAR(40) NOT NULL DEFAULT 'RULE_BASED_ENGINE',
    ai_provider_used BOOLEAN NOT NULL DEFAULT FALSE,
    total_estimated_hours DOUBLE NOT NULL DEFAULT 0.0,
    completed_hours DOUBLE NOT NULL DEFAULT 0.0,
    completion_percentage DOUBLE NOT NULL DEFAULT 0.0,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    generated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lp_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_lp_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    INDEX idx_lp_student (student_profile_id),
    INDEX idx_lp_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS learning_path_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    learning_path_id BIGINT NOT NULL,
    skill_id BIGINT NULL,
    skill_name VARCHAR(120) NULL,
    topic_title VARCHAR(200) NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'SKILL_GAP',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    reason TEXT NULL,
    recommended_resources_json LONGTEXT NULL,
    milestone_objective TEXT NULL,
    estimated_hours DOUBLE NOT NULL DEFAULT 4.0,
    scheduled_start_date DATE NULL,
    scheduled_due_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    completed_at DATETIME NULL,
    post_learning_assessment_score DOUBLE NULL,
    order_index INT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_lpi_path FOREIGN KEY (learning_path_id) REFERENCES learning_paths(id) ON DELETE CASCADE,
    CONSTRAINT fk_lpi_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE SET NULL,
    INDEX idx_lpi_path (learning_path_id),
    INDEX idx_lpi_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── PHASE 18: PROJECT QUALITY & DEFENSE PREPARATION ─────────────────────────

CREATE TABLE IF NOT EXISTS project_quality_audits (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    overall_readiness_score DOUBLE NOT NULL DEFAULT 0.0,
    automated_score DOUBLE NOT NULL DEFAULT 0.0,
    manual_score DOUBLE NOT NULL DEFAULT 0.0,
    readiness_grade VARCHAR(30) NOT NULL DEFAULT 'NOT_READY',
    requirements_verified_count INT NOT NULL DEFAULT 0,
    requirements_total_count INT NOT NULL DEFAULT 0,
    summary TEXT NULL,
    last_evaluated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pqa_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pqa_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_pqa_project (project_id),
    INDEX idx_pqa_student (student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_quality_check_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    audit_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    verification_mode VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    evidence_notes TEXT NULL,
    artifact_reference VARCHAR(500) NULL,
    verified_by_user_id BIGINT NULL,
    verified_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pqci_audit FOREIGN KEY (audit_id) REFERENCES project_quality_audits(id) ON DELETE CASCADE,
    CONSTRAINT fk_pqci_verifier FOREIGN KEY (verified_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_pqci_audit (audit_id),
    INDEX idx_pqci_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_defense_preps (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    report_sections_json LONGTEXT NULL,
    slide_deck_outline_json LONGTEXT NULL,
    completed_sections_json TEXT NULL,
    preparation_progress_percentage DOUBLE NOT NULL DEFAULT 0.0,
    generated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pdp_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_pdp_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_pdp_project (project_id),
    INDEX idx_pdp_student (student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS project_viva_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    defense_prep_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    difficulty VARCHAR(20) NOT NULL DEFAULT 'INTERMEDIATE',
    question TEXT NOT NULL,
    suggested_answer TEXT NOT NULL,
    student_practice_notes TEXT NULL,
    is_mastered BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pvq_prep FOREIGN KEY (defense_prep_id) REFERENCES project_defense_preps(id) ON DELETE CASCADE,
    INDEX idx_pvq_prep (defense_prep_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── PHASE 19: PRODUCTION DEPLOYMENT & PLATFORM ADMINISTRATION ───────────────

CREATE TABLE IF NOT EXISTS deployment_readiness_checks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    check_key VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    is_automated BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    details TEXT NULL,
    last_checked_at DATETIME NULL,
    updated_by_user_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_drc_user FOREIGN KEY (updated_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_drc_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS platform_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_username VARCHAR(100) NOT NULL,
    actor_role VARCHAR(30) NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NULL,
    resource_id VARCHAR(60) NULL,
    http_method VARCHAR(15) NULL,
    endpoint_path VARCHAR(255) NULL,
    status_code INT NULL,
    duration_ms BIGINT NULL,
    outcome VARCHAR(30) NOT NULL DEFAULT 'SUCCESS',
    details TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_pal_created (created_at),
    INDEX idx_pal_outcome (outcome),
    INDEX idx_pal_actor (actor_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS database_backup_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    backup_name VARCHAR(150) NOT NULL,
    file_path VARCHAR(500) NULL,
    backup_type VARCHAR(40) NOT NULL DEFAULT 'SNAPSHOT_MANIFEST',
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    record_counts_json LONGTEXT NULL,
    size_bytes BIGINT NOT NULL DEFAULT 0,
    notes TEXT NULL,
    created_by_user_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dbr_user FOREIGN KEY (created_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_dbr_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── SAFE ALTERS TO EXISTING TABLES (PHASE 16 + PHASE 19) ────────────────────

DELIMITER //

DROP PROCEDURE IF EXISTS upgrade_phases16_19_schema //
CREATE PROCEDURE upgrade_phases16_19_schema()
BEGIN
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'is_active') THEN
        ALTER TABLE users ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_milestones' AND COLUMN_NAME = 'team_id') THEN
        ALTER TABLE project_milestones ADD COLUMN team_id BIGINT NULL;
        ALTER TABLE project_milestones ADD CONSTRAINT fk_ms_team FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_milestones' AND COLUMN_NAME = 'assigned_to_user_id') THEN
        ALTER TABLE project_milestones ADD COLUMN assigned_to_user_id BIGINT NULL;
        ALTER TABLE project_milestones ADD CONSTRAINT fk_ms_assignee FOREIGN KEY (assigned_to_user_id) REFERENCES users(id) ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_tasks' AND COLUMN_NAME = 'team_id') THEN
        ALTER TABLE project_tasks ADD COLUMN team_id BIGINT NULL;
        ALTER TABLE project_tasks ADD CONSTRAINT fk_task_team FOREIGN KEY (team_id) REFERENCES project_teams(id) ON DELETE SET NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_tasks' AND COLUMN_NAME = 'assigned_to_user_id') THEN
        ALTER TABLE project_tasks ADD COLUMN assigned_to_user_id BIGINT NULL;
        ALTER TABLE project_tasks ADD CONSTRAINT fk_task_assignee FOREIGN KEY (assigned_to_user_id) REFERENCES users(id) ON DELETE SET NULL;
    END IF;
END //

DELIMITER ;

CALL upgrade_phases16_19_schema();
DROP PROCEDURE IF EXISTS upgrade_phases16_19_schema;

