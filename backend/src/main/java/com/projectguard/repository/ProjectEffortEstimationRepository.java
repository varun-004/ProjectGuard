package com.projectguard.repository;

import com.projectguard.entity.ProjectEffortEstimation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectEffortEstimationRepository extends JpaRepository<ProjectEffortEstimation, Long> {
    Optional<ProjectEffortEstimation> findTopByProjectIdAndStudentProfileIdOrderByEstimatedAtDesc(Long projectId, Long studentProfileId);
    List<ProjectEffortEstimation> findByProjectIdOrderByEstimatedAtDesc(Long projectId);
    List<ProjectEffortEstimation> findByStudentProfileIdOrderByEstimatedAtDesc(Long studentProfileId);
}

