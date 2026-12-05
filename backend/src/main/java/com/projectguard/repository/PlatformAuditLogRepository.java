package com.projectguard.repository;

import com.projectguard.entity.PlatformAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlatformAuditLogRepository extends JpaRepository<PlatformAuditLog, Long> {
    List<PlatformAuditLog> findTop100ByOrderByCreatedAtDesc();
    List<PlatformAuditLog> findTop50ByOutcomeOrderByCreatedAtDesc(String outcome);
}

