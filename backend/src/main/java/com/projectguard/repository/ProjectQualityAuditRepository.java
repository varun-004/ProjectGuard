package com.projectguard.repository;

import com.projectguard.entity.ProjectQualityAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectQualityAuditRepository extends JpaRepository<ProjectQualityAudit, Long> {
    Optional<ProjectQualityAudit> findTopByProjectIdAndStudentProfileIdOrderByLastEvaluatedAtDesc(Long projectId, Long studentProfileId);
}

