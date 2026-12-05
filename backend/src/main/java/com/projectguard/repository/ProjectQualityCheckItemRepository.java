package com.projectguard.repository;

import com.projectguard.entity.ProjectQualityCheckItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectQualityCheckItemRepository extends JpaRepository<ProjectQualityCheckItem, Long> {
    List<ProjectQualityCheckItem> findByAuditIdOrderByIdAsc(Long auditId);
}

