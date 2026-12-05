package com.projectguard.repository;

import com.projectguard.entity.RequirementChangeRequest;
import com.projectguard.entity.enums.ChangeRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RequirementChangeRequestRepository extends JpaRepository<RequirementChangeRequest, Long> {
    List<RequirementChangeRequest> findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(Long projectId, Long studentProfileId);
    List<RequirementChangeRequest> findByProjectIdOrderByCreatedAtDesc(Long projectId);
    long countByProjectIdAndStudentProfileIdAndStatus(Long projectId, Long studentProfileId, ChangeRequestStatus status);
}

