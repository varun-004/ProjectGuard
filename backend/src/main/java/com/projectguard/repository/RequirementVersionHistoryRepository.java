package com.projectguard.repository;

import com.projectguard.entity.RequirementVersionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RequirementVersionHistoryRepository extends JpaRepository<RequirementVersionHistory, Long> {
    List<RequirementVersionHistory> findByProjectIdAndStudentProfileIdOrderByCreatedAtDesc(Long projectId, Long studentProfileId);
    List<RequirementVersionHistory> findByChangeRequestIdOrderByCreatedAtAsc(Long changeRequestId);
}

