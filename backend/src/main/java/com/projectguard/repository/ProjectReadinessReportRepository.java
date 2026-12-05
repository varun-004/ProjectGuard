package com.projectguard.repository;

import com.projectguard.entity.ProjectReadinessReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectReadinessReportRepository extends JpaRepository<ProjectReadinessReport, Long> {
    List<ProjectReadinessReport> findByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(Long projectId, Long studentProfileId);
    Optional<ProjectReadinessReport> findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(Long projectId, Long studentProfileId);
}

