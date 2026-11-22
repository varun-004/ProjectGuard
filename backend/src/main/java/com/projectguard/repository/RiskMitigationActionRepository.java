package com.projectguard.repository;

import com.projectguard.entity.RiskMitigationAction;
import com.projectguard.entity.enums.MitigationPriority;
import com.projectguard.entity.enums.MitigationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RiskMitigationActionRepository extends JpaRepository<RiskMitigationAction, Long> {

    List<RiskMitigationAction> findByProjectIdOrderByPriorityDescCreatedAtDesc(Long projectId);

    List<RiskMitigationAction> findByProjectIdAndStudentProfileIdOrderByPriorityDescCreatedAtDesc(Long projectId, Long studentProfileId);

    List<RiskMitigationAction> findByProjectIdAndStatus(Long projectId, MitigationStatus status);

    List<RiskMitigationAction> findByProjectIdAndStudentProfileIdAndStatus(Long projectId, Long studentProfileId, MitigationStatus status);

    List<RiskMitigationAction> findByRiskId(Long riskId);

    Optional<RiskMitigationAction> findByIdAndStudentProfileId(Long id, Long studentProfileId);

    long countByProjectIdAndStatus(Long projectId, MitigationStatus status);
}

