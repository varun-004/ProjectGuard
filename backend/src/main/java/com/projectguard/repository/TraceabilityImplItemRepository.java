package com.projectguard.repository;

import com.projectguard.entity.TraceabilityImplItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TraceabilityImplItemRepository extends JpaRepository<TraceabilityImplItem, Long> {
    List<TraceabilityImplItem> findByProjectIdAndStudentProfileIdOrderByIdAsc(Long projectId, Long studentProfileId);
}

