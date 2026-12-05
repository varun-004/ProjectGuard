package com.projectguard.repository;

import com.projectguard.entity.QualityScoringConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface QualityScoringConfigRepository extends JpaRepository<QualityScoringConfig, Long> {
    Optional<QualityScoringConfig> findTopByIsActiveTrueOrderByUpdatedAtDesc();
    Optional<QualityScoringConfig> findByConfigName(String configName);
}

