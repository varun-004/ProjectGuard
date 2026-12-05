package com.projectguard.repository;

import com.projectguard.entity.TraceabilityLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TraceabilityLinkRepository extends JpaRepository<TraceabilityLink, Long> {
    List<TraceabilityLink> findByProjectIdAndStudentProfileIdOrderByIdAsc(Long projectId, Long studentProfileId);

    List<TraceabilityLink> findByProjectIdAndStudentProfileIdAndSourceTypeAndSourceId(
            Long projectId, Long studentProfileId, String sourceType, Long sourceId);

    Optional<TraceabilityLink> findByProjectIdAndStudentProfileIdAndSourceTypeAndSourceIdAndTargetTypeAndTargetId(
            Long projectId, Long studentProfileId, String sourceType, Long sourceId, String targetType, Long targetId);
}

