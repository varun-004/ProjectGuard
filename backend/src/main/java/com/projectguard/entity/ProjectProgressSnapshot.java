package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_progress_snapshots",
        indexes = {
                @Index(name = "idx_snapshot_project", columnList = "project_id"),
                @Index(name = "idx_snapshot_student", columnList = "student_profile_id"),
                @Index(name = "idx_snapshot_date", columnList = "snapshot_date")
        }
)
public class ProjectProgressSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "completion_percentage", nullable = false)
    private Double completionPercentage = 0.0;

    @Column(name = "total_tasks", nullable = false)
    private Integer totalTasks = 0;

    @Column(name = "completed_tasks", nullable = false)
    private Integer completedTasks = 0;

    @Column(name = "pending_tasks", nullable = false)
    private Integer pendingTasks = 0;

    @Column(name = "overdue_tasks", nullable = false)
    private Integer overdueTasks = 0;

    @Column(name = "blocked_tasks", nullable = false)
    private Integer blockedTasks = 0;

    @Column(name = "delayed_milestones", nullable = false)
    private Integer delayedMilestones = 0;

    @Column(name = "planned_effort_hours", nullable = false)
    private Double plannedEffortHours = 0.0;

    @Column(name = "actual_effort_hours", nullable = false)
    private Double actualEffortHours = 0.0;

    @Column(name = "current_risk_score")
    private Double currentRiskScore;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public ProjectProgressSnapshot() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }

    public LocalDate getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }

    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

    public Integer getTotalTasks() { return totalTasks; }
    public void setTotalTasks(Integer totalTasks) { this.totalTasks = totalTasks; }

    public Integer getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(Integer completedTasks) { this.completedTasks = completedTasks; }

    public Integer getPendingTasks() { return pendingTasks; }
    public void setPendingTasks(Integer pendingTasks) { this.pendingTasks = pendingTasks; }

    public Integer getOverdueTasks() { return overdueTasks; }
    public void setOverdueTasks(Integer overdueTasks) { this.overdueTasks = overdueTasks; }

    public Integer getBlockedTasks() { return blockedTasks; }
    public void setBlockedTasks(Integer blockedTasks) { this.blockedTasks = blockedTasks; }

    public Integer getDelayedMilestones() { return delayedMilestones; }
    public void setDelayedMilestones(Integer delayedMilestones) { this.delayedMilestones = delayedMilestones; }

    public Double getPlannedEffortHours() { return plannedEffortHours; }
    public void setPlannedEffortHours(Double plannedEffortHours) { this.plannedEffortHours = plannedEffortHours; }

    public Double getActualEffortHours() { return actualEffortHours; }
    public void setActualEffortHours(Double actualEffortHours) { this.actualEffortHours = actualEffortHours; }

    public Double getCurrentRiskScore() { return currentRiskScore; }
    public void setCurrentRiskScore(Double currentRiskScore) { this.currentRiskScore = currentRiskScore; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

