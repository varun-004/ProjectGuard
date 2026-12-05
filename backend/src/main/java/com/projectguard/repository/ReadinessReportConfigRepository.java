package com.projectguard.repository;

import com.projectguard.entity.ReadinessReportConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReadinessReportConfigRepository extends JpaRepository<ReadinessReportConfig, Long> {
    Optional<ReadinessReportConfig> findTopByIsActiveTrueOrderByUpdatedAtDesc();
}

