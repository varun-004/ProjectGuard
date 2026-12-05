package com.projectguard.repository;

import com.projectguard.entity.LearningPath;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LearningPathRepository extends JpaRepository<LearningPath, Long> {
    List<LearningPath> findByStudentProfileIdOrderByGeneratedAtDesc(Long studentProfileId);
    List<LearningPath> findByStudentProfileIdAndProjectIdOrderByGeneratedAtDesc(Long studentProfileId, Long projectId);
}

