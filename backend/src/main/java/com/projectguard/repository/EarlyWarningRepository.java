package com.projectguard.repository;

import com.projectguard.entity.EarlyWarning;
import com.projectguard.entity.enums.RiskSeverity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EarlyWarningRepository extends JpaRepository<EarlyWarning, Long> {

    List<EarlyWarning> findByProjectIdOrderByDetectedAtDesc(Long projectId);

    List<EarlyWarning> findByProjectIdAndStudentProfileIdOrderByDetectedAtDesc(Long projectId, Long studentProfileId);

    List<EarlyWarning> findByProjectIdAndIsResolvedFalseOrderByDetectedAtDesc(Long projectId);

    List<EarlyWarning> findByProjectIdAndStudentProfileIdAndIsResolvedFalseOrderByDetectedAtDesc(Long projectId, Long studentProfileId);

    Optional<EarlyWarning> findByProjectIdAndDedupKeyAndIsResolvedFalse(Long projectId, String dedupKey);

    Optional<EarlyWarning> findByProjectIdAndStudentProfileIdAndDedupKeyAndIsResolvedFalse(Long projectId, Long studentProfileId, String dedupKey);

    long countByProjectIdAndIsResolvedFalse(Long projectId);

    long countByIsResolvedFalseAndSeverity(RiskSeverity severity);

    @Query("SELECT w FROM EarlyWarning w WHERE w.isResolved = false ORDER BY w.detectedAt DESC")
    List<EarlyWarning> findAllActiveWarnings();
}

