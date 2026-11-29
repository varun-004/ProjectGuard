package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_effort_estimations",
        indexes = {
                @Index(name = "idx_effort_est_project", columnList = "project_id"),
                @Index(name = "idx_effort_est_student", columnList = "student_profile_id")
        }
)
public class ProjectEffortEstimation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "total_estimated_hours", nullable = false)
    private Double totalEstimatedHours = 0.0;

    @Column(name = "optimistic_hours", nullable = false)
    private Double optimisticHours = 0.0;

    @Column(name = "pessimistic_hours", nullable = false)
    private Double pessimisticHours = 0.0;

    @Column(name = "estimated_duration_weeks", nullable = false)
    private Double estimatedDurationWeeks = 0.0;

    @Column(name = "estimated_completion_date")
    private LocalDate estimatedCompletionDate;

    @Column(name = "learning_buffer_hours", nullable = false)
    private Double learningBufferHours = 0.0;

    @Column(name = "baseline_development_hours", nullable = false)
    private Double baselineDevelopmentHours = 0.0;

    @Column(name = "complexity_multiplier", nullable = false)
    private Double complexityMultiplier = 1.0;

    @Column(name = "team_capacity_factor", nullable = false)
    private Double teamCapacityFactor = 1.0;

    @Column(name = "phase_breakdown_json", columnDefinition = "LONGTEXT")
    private String phaseBreakdownJson;

    @Column(name = "delay_factors_json", columnDefinition = "LONGTEXT")
    private String delayFactorsJson;

    @Column(name = "assumptions", columnDefinition = "TEXT")
    private String assumptions;

    @Column(name = "estimated_at", nullable = false)
    private LocalDateTime estimatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectEffortEstimation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }

    public Double getTotalEstimatedHours() { return totalEstimatedHours; }
    public void setTotalEstimatedHours(Double totalEstimatedHours) { this.totalEstimatedHours = totalEstimatedHours; }

    public Double getOptimisticHours() { return optimisticHours; }
    public void setOptimisticHours(Double optimisticHours) { this.optimisticHours = optimisticHours; }

    public Double getPessimisticHours() { return pessimisticHours; }
    public void setPessimisticHours(Double pessimisticHours) { this.pessimisticHours = pessimisticHours; }

    public Double getEstimatedDurationWeeks() { return estimatedDurationWeeks; }
    public void setEstimatedDurationWeeks(Double estimatedDurationWeeks) { this.estimatedDurationWeeks = estimatedDurationWeeks; }

    public LocalDate getEstimatedCompletionDate() { return estimatedCompletionDate; }
    public void setEstimatedCompletionDate(LocalDate estimatedCompletionDate) { this.estimatedCompletionDate = estimatedCompletionDate; }

    public Double getLearningBufferHours() { return learningBufferHours; }
    public void setLearningBufferHours(Double learningBufferHours) { this.learningBufferHours = learningBufferHours; }

    public Double getBaselineDevelopmentHours() { return baselineDevelopmentHours; }
    public void setBaselineDevelopmentHours(Double baselineDevelopmentHours) { this.baselineDevelopmentHours = baselineDevelopmentHours; }

    public Double getComplexityMultiplier() { return complexityMultiplier; }
    public void setComplexityMultiplier(Double complexityMultiplier) { this.complexityMultiplier = complexityMultiplier; }

    public Double getTeamCapacityFactor() { return teamCapacityFactor; }
    public void setTeamCapacityFactor(Double teamCapacityFactor) { this.teamCapacityFactor = teamCapacityFactor; }

    public String getPhaseBreakdownJson() { return phaseBreakdownJson; }
    public void setPhaseBreakdownJson(String phaseBreakdownJson) { this.phaseBreakdownJson = phaseBreakdownJson; }

    public String getDelayFactorsJson() { return delayFactorsJson; }
    public void setDelayFactorsJson(String delayFactorsJson) { this.delayFactorsJson = delayFactorsJson; }

    public String getAssumptions() { return assumptions; }
    public void setAssumptions(String assumptions) { this.assumptions = assumptions; }

    public LocalDateTime getEstimatedAt() { return estimatedAt; }
    public void setEstimatedAt(LocalDateTime estimatedAt) { this.estimatedAt = estimatedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

