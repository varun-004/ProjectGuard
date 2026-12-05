package com.projectguard.repository;

import com.projectguard.entity.ProjectQualityEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectQualityEvaluationRepository extends JpaRepository<ProjectQualityEvaluation, Long> {
    List<ProjectQualityEvaluation> findByProjectIdAndStudentProfileIdOrderByEvaluatedAtDesc(Long projectId, Long studentProfileId);
    Optional<ProjectQualityEvaluation> findTopByProjectIdAndStudentProfileIdOrderByEvaluatedAtDesc(Long projectId, Long studentProfileId);
}

