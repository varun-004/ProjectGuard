package com.projectguard.repository;

import com.projectguard.entity.ProjectVivaQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectVivaQuestionRepository extends JpaRepository<ProjectVivaQuestion, Long> {
    List<ProjectVivaQuestion> findByDefensePrepIdOrderByIdAsc(Long defensePrepId);
}

