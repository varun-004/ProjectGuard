package com.projectguard.repository;

import com.projectguard.entity.VivaPracticeAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VivaPracticeAttemptRepository extends JpaRepository<VivaPracticeAttempt, Long> {
    List<VivaPracticeAttempt> findByVivaQuestionIdOrderByAttemptedAtDesc(Long vivaQuestionId);
    List<VivaPracticeAttempt> findByStudentProfileIdOrderByAttemptedAtDesc(Long studentProfileId);
}

