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
}

