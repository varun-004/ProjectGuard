package com.projectguard.repository;

import com.projectguard.entity.ProjectTask;
import com.projectguard.entity.enums.TaskPriority;
import com.projectguard.entity.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {

    List<ProjectTask> findByMilestoneIdOrderByDueDateAsc(Long milestoneId);

    List<ProjectTask> findByProjectIdOrderByDueDateAsc(Long projectId);

    List<ProjectTask> findByProjectIdAndStudentProfileId(Long projectId, Long studentProfileId);

    List<ProjectTask> findByStudentProfileId(Long studentProfileId);

    List<ProjectTask> findByProjectIdAndStudentProfileIdOrderByDueDateAsc(Long projectId, Long studentProfileId);

    Optional<ProjectTask> findByIdAndStudentProfileId(Long id, Long studentProfileId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, TaskStatus status);

    long countByProjectIdAndIsBlockedTrue(Long projectId);

    @Query("SELECT t FROM ProjectTask t WHERE t.project.id = :projectId AND t.dueDate < :date AND t.status <> 'COMPLETED'")
    List<ProjectTask> findOverdueTasks(@Param("projectId") Long projectId, @Param("date") LocalDate date);

    @Query("SELECT t FROM ProjectTask t WHERE t.project.id = :projectId AND t.isBlocked = true AND t.status <> 'COMPLETED'")
    List<ProjectTask> findBlockedTasks(@Param("projectId") Long projectId);

    @Query("SELECT COALESCE(SUM(t.estimatedHours), 0.0) FROM ProjectTask t WHERE t.project.id = :projectId")
    Double sumEstimatedHoursByProjectId(@Param("projectId") Long projectId);

    @Query("SELECT COALESCE(SUM(t.actualHours), 0.0) FROM ProjectTask t WHERE t.project.id = :projectId")
    Double sumActualHoursByProjectId(@Param("projectId") Long projectId);
}

