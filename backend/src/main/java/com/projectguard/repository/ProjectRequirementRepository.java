package com.projectguard.repository;

import com.projectguard.entity.ProjectRequirement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRequirementRepository
        extends JpaRepository<ProjectRequirement, Long> {

    List<ProjectRequirement> findByProjectId(Long projectId);

    @Query("SELECT r FROM ProjectRequirement r WHERE r.project.id = :projectId AND (r.studentProfile IS NULL OR r.studentProfile.id = :studentProfileId) ORDER BY r.id ASC")
    List<ProjectRequirement> findEffectiveRequirements(@Param("projectId") Long projectId,
                                                       @Param("studentProfileId") Long studentProfileId);

    List<ProjectRequirement> findByProjectIdAndStudentProfileIdOrderByIdAsc(Long projectId, Long studentProfileId);
}
