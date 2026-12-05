package com.projectguard.repository;

import com.projectguard.entity.TraceabilityTestItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TraceabilityTestItemRepository extends JpaRepository<TraceabilityTestItem, Long> {
    List<TraceabilityTestItem> findByProjectIdAndStudentProfileIdOrderByIdAsc(Long projectId, Long studentProfileId);
}

