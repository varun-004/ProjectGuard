package com.projectguard.repository;

import com.projectguard.entity.ProjectTechValidation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectTechValidationRepository extends JpaRepository<ProjectTechValidation, Long> {
    Optional<ProjectTechValidation> findTopByProjectIdAndStudentProfileIdOrderByValidatedAtDesc(Long projectId, Long studentProfileId);
    List<ProjectTechValidation> findByProjectIdOrderByValidatedAtDesc(Long projectId);
    List<ProjectTechValidation> findByStudentProfileIdOrderByValidatedAtDesc(Long studentProfileId);
}

