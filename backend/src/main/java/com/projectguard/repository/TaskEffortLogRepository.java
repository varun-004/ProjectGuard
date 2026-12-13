package com.projectguard.repository;

import com.projectguard.entity.TaskEffortLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskEffortLogRepository extends JpaRepository<TaskEffortLog, Long> {

    List<TaskEffortLog> findByTaskIdOrderByLogDateDesc(Long taskId);

    List<TaskEffortLog> findByStudentProfileIdOrderByLogDateDesc(Long studentProfileId);

    @Query("SELECT COALESCE(SUM(l.hoursSpent), 0.0) FROM TaskEffortLog l WHERE l.task.id = :taskId")
    Double sumHoursSpentByTaskId(@Param("taskId") Long taskId);

    @Query("SELECT COALESCE(SUM(l.hoursSpent), 0.0) FROM TaskEffortLog l WHERE l.studentProfile.id = :studentProfileId")
    Double sumHoursSpentByStudentProfileId(@Param("studentProfileId") Long studentProfileId);

    @Query("SELECT COALESCE(SUM(l.hoursSpent), 0.0) FROM TaskEffortLog l WHERE l.task.project.id = :projectId AND l.studentProfile.id = :studentProfileId")
    Double sumHoursSpentByProjectIdAndStudentProfileId(@Param("projectId") Long projectId, @Param("studentProfileId") Long studentProfileId);

    @Query("SELECT COALESCE(SUM(l.hoursSpent), 0.0) FROM TaskEffortLog l WHERE l.task.id IN :taskIds AND l.studentProfile.id = :studentProfileId")
    Double sumHoursSpentByTaskIdsAndStudentProfileId(@Param("taskIds") List<Long> taskIds, @Param("studentProfileId") Long studentProfileId);
}
