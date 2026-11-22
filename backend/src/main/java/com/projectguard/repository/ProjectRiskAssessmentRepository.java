package com.projectguard.repository;

import com.projectguard.entity.ProjectRiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRiskAssessmentRepository extends JpaRepository<ProjectRiskAssessment, Long> {

    List<ProjectRiskAssessment> findByProjectIdOrderByAssessedAtDesc(Long projectId);

    Optional<ProjectRiskAssessment> findFirstByProjectIdOrderByAssessedAtDesc(Long projectId);

    Optional<ProjectRiskAssessment> findFirstByProjectIdAndStudentProfileIdOrderByAssessedAtDesc(Long projectId, Long studentProfileId);

    List<ProjectRiskAssessment> findByStudentProfileIdOrderByAssessedAtDesc(Long studentProfileId);
}

