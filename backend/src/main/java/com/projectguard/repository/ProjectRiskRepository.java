package com.projectguard.repository;

import com.projectguard.entity.ProjectRisk;
import com.projectguard.entity.enums.RiskCategory;
import com.projectguard.entity.enums.RiskSeverity;
import com.projectguard.entity.enums.RiskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRiskRepository extends JpaRepository<ProjectRisk, Long> {

    List<ProjectRisk> findByProjectIdOrderByDetectedAtDesc(Long projectId);

    List<ProjectRisk> findByProjectIdOrderBySeverityDesc(Long projectId);

    List<ProjectRisk> findByProjectIdAndStudentProfileIdOrderByDetectedAtDesc(Long projectId, Long studentProfileId);

    List<ProjectRisk> findByProjectIdAndStatus(Long projectId, RiskStatus status);

    List<ProjectRisk> findByProjectIdAndStudentProfileIdAndStatus(Long projectId, Long studentProfileId, RiskStatus status);

    List<ProjectRisk> findByProjectIdAndCategory(Long projectId, RiskCategory category);

    List<ProjectRisk> findByProjectIdAndStudentProfileIdAndCategory(Long projectId, Long studentProfileId, RiskCategory category);

    List<ProjectRisk> findByProjectIdAndSeverity(Long projectId, RiskSeverity severity);

    Optional<ProjectRisk> findByIdAndStudentProfileId(Long id, Long studentProfileId);

    @Query("SELECT COUNT(r) FROM ProjectRisk r WHERE (:projectId IS NULL OR r.project.id = :projectId) AND r.status = :status")
    long countByProjectIdAndStatus(@Param("projectId") Long projectId, @Param("status") RiskStatus status);

    long countByStatusAndSeverity(RiskStatus status, RiskSeverity severity);

    @Query("SELECT r.category, COUNT(r) FROM ProjectRisk r WHERE r.status = 'ACTIVE' GROUP BY r.category")
    List<Object[]> countActiveRisksByCategory();
}

