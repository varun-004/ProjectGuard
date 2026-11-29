-- ============================================================================
-- PROJECTGUARD — PHASES 13–15 DATABASE SCHEMA
-- TECHNOLOGY VALIDATION, EFFORT ESTIMATION & PERSONALIZED ROADMAP
-- ============================================================================

-- 1. Table for Phase 13 Technology Stack Validation
CREATE TABLE IF NOT EXISTS project_tech_validations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    overall_score DOUBLE NOT NULL DEFAULT 0.0,
    status VARCHAR(30) NOT NULL DEFAULT 'VALIDATED',
    summary TEXT NULL,
    architectural_coverage TEXT NULL,
    validation_details_json LONGTEXT NULL,
    recommendations_json LONGTEXT NULL,
    validated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tech_val_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_tech_val_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_tech_val_project (project_id),
    INDEX idx_tech_val_student (student_profile_id),
    INDEX idx_tech_val_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Table for Phase 14 Effort & Duration Estimation
CREATE TABLE IF NOT EXISTS project_effort_estimations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    total_estimated_hours DOUBLE NOT NULL DEFAULT 0.0,
    optimistic_hours DOUBLE NOT NULL DEFAULT 0.0,
    pessimistic_hours DOUBLE NOT NULL DEFAULT 0.0,
    estimated_duration_weeks DOUBLE NOT NULL DEFAULT 0.0,
    estimated_completion_date DATE NULL,
    learning_buffer_hours DOUBLE NOT NULL DEFAULT 0.0,
    baseline_development_hours DOUBLE NOT NULL DEFAULT 0.0,
    complexity_multiplier DOUBLE NOT NULL DEFAULT 1.0,
    team_capacity_factor DOUBLE NOT NULL DEFAULT 1.0,
    phase_breakdown_json LONGTEXT NULL,
    delay_factors_json LONGTEXT NULL,
    assumptions TEXT NULL,
    estimated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_effort_est_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_effort_est_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    INDEX idx_effort_est_project (project_id),
    INDEX idx_effort_est_student (student_profile_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Enhance project_tasks with phase and technology tags for Phase 15 Roadmaps
DELIMITER //

DROP PROCEDURE IF EXISTS upgrade_phases13_15_schema //
CREATE PROCEDURE upgrade_phases13_15_schema()
BEGIN
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_tasks' AND COLUMN_NAME = 'phase_category') THEN
        ALTER TABLE project_tasks ADD COLUMN phase_category VARCHAR(50) NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'project_tasks' AND COLUMN_NAME = 'required_skills') THEN
        ALTER TABLE project_tasks ADD COLUMN required_skills VARCHAR(255) NULL;
    END IF;
END //

DELIMITER ;

CALL upgrade_phases13_15_schema();
DROP PROCEDURE IF EXISTS upgrade_phases13_15_schema;

