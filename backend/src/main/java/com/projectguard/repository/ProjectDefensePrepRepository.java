package com.projectguard.repository;

import com.projectguard.entity.ProjectDefensePrep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectDefensePrepRepository extends JpaRepository<ProjectDefensePrep, Long> {
    Optional<ProjectDefensePrep> findTopByProjectIdAndStudentProfileIdOrderByGeneratedAtDesc(Long projectId, Long studentProfileId);
}

