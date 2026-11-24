-- ============================================================================
-- PROJECTGUARD — PHASE 12 DATABASE SCHEMA
-- REAL-WORLD PROJECT OUTCOME INTELLIGENCE & ML FEASIBILITY AUTOMATION
-- ============================================================================

-- 1. Modify validation_status ENUM to include SUBMITTED_FOR_VERIFICATION
ALTER TABLE ml_dataset
    MODIFY COLUMN validation_status ENUM('INCOMPLETE', 'PENDING', 'SUBMITTED_FOR_VERIFICATION', 'VALIDATED', 'REJECTED') NOT NULL DEFAULT 'PENDING';

-- 2. Add Outcome Collection & Verification fields to ml_dataset
-- Note: Original 10 feasibility snapshot features remain completely untouched.
DELIMITER //

DROP PROCEDURE IF EXISTS upgrade_phase12_schema //
CREATE PROCEDURE upgrade_phase12_schema()
BEGIN
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'actual_completion_date') THEN
        ALTER TABLE ml_dataset ADD COLUMN actual_completion_date DATE NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'actual_effort_hours') THEN
        ALTER TABLE ml_dataset ADD COLUMN actual_effort_hours DOUBLE NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'requirements_achieved') THEN
        ALTER TABLE ml_dataset ADD COLUMN requirements_achieved INT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'features_completed') THEN
        ALTER TABLE ml_dataset ADD COLUMN features_completed INT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'timeline_variance_days') THEN
        ALTER TABLE ml_dataset ADD COLUMN timeline_variance_days INT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'technical_difficulties') THEN
        ALTER TABLE ml_dataset ADD COLUMN technical_difficulties TEXT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'resource_limitations') THEN
        ALTER TABLE ml_dataset ADD COLUMN resource_limitations TEXT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'delay_reasons') THEN
        ALTER TABLE ml_dataset ADD COLUMN delay_reasons TEXT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'final_completion_status') THEN
        ALTER TABLE ml_dataset ADD COLUMN final_completion_status VARCHAR(50) NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'submitted_at') THEN
        ALTER TABLE ml_dataset ADD COLUMN submitted_at DATETIME(6) NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'verified_at') THEN
        ALTER TABLE ml_dataset ADD COLUMN verified_at DATETIME(6) NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'verified_by_id') THEN
        ALTER TABLE ml_dataset ADD COLUMN verified_by_id BIGINT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'rejection_reason') THEN
        ALTER TABLE ml_dataset ADD COLUMN rejection_reason TEXT NULL;
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND COLUMN_NAME = 'verification_notes') THEN
        ALTER TABLE ml_dataset ADD COLUMN verification_notes TEXT NULL;
    END IF;

    -- Add Foreign Key for Verifier
    IF NOT EXISTS (SELECT * FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND CONSTRAINT_NAME = 'fk_ml_dataset_verified_by') THEN
        ALTER TABLE ml_dataset ADD CONSTRAINT fk_ml_dataset_verified_by FOREIGN KEY (verified_by_id) REFERENCES users(id) ON DELETE SET NULL;
    END IF;

    -- Indexes for governance queries
    IF NOT EXISTS (SELECT * FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND INDEX_NAME = 'idx_ml_dataset_submitted_at') THEN
        ALTER TABLE ml_dataset ADD INDEX idx_ml_dataset_submitted_at (submitted_at);
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND INDEX_NAME = 'idx_ml_dataset_verified_at') THEN
        ALTER TABLE ml_dataset ADD INDEX idx_ml_dataset_verified_at (verified_at);
    END IF;

    IF NOT EXISTS (SELECT * FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ml_dataset' AND INDEX_NAME = 'idx_ml_dataset_completion_status') THEN
        ALTER TABLE ml_dataset ADD INDEX idx_ml_dataset_completion_status (final_completion_status);
    END IF;
END //

DELIMITER ;

CALL upgrade_phase12_schema();
DROP PROCEDURE IF EXISTS upgrade_phase12_schema;
