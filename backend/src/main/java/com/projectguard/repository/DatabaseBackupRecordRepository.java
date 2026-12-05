package com.projectguard.repository;

import com.projectguard.entity.DatabaseBackupRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DatabaseBackupRecordRepository extends JpaRepository<DatabaseBackupRecord, Long> {
    List<DatabaseBackupRecord> findTop20ByOrderByCreatedAtDesc();
}

