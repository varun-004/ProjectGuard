package com.projectguard.repository;

import com.projectguard.entity.TraceabilityDesignItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TraceabilityDesignItemRepository extends JpaRepository<TraceabilityDesignItem, Long> {
    List<TraceabilityDesignItem> findByProjectIdAndStudentProfileIdOrderByIdAsc(Long projectId, Long studentProfileId);
}

