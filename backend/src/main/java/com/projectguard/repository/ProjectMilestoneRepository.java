package com.projectguard.repository;

import com.projectguard.entity.ProjectMilestone;
import com.projectguard.entity.enums.MilestoneStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {

    List<ProjectMilestone> findByProjectIdOrderByOrderIndexAsc(Long projectId);

    List<ProjectMilestone> findByProjectIdAndStudentProfileIdOrderByOrderIndexAsc(Long projectId, Long studentProfileId);

    Optional<ProjectMilestone> findByIdAndStudentProfileId(Long id, Long studentProfileId);

    long countByProjectId(Long projectId);

    @Query("SELECT COUNT(m) FROM ProjectMilestone m WHERE (:projectId IS NULL OR m.project.id = :projectId) AND m.status = :status")
    long countByProjectIdAndStatus(@Param("projectId") Long projectId, @Param("status") MilestoneStatus status);

    @Query("SELECT m FROM ProjectMilestone m WHERE m.project.id = :projectId AND m.dueDate < :date AND m.status <> 'COMPLETED'")
    List<ProjectMilestone> findOverdueMilestones(@Param("projectId") Long projectId, @Param("date") LocalDate date);

    @Query("SELECT m FROM ProjectMilestone m WHERE m.dueDate BETWEEN :startDate AND :endDate AND m.status <> 'COMPLETED'")
    List<ProjectMilestone> findUpcomingDueMilestones(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

