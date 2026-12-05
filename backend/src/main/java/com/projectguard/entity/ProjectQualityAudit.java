package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "project_quality_audits",
        indexes = {
                @Index(name = "idx_pqa_project", columnList = "project_id"),
                @Index(name = "idx_pqa_student", columnList = "student_profile_id")
        }
)
public class ProjectQualityAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "overall_readiness_score", nullable = false)
    private Double overallReadinessScore = 0.0;

    @Column(name = "automated_score", nullable = false)
    private Double automatedScore = 0.0;

    @Column(name = "manual_score", nullable = false)
    private Double manualScore = 0.0;

    @Column(name = "readiness_grade", nullable = false, length = 30)
    private String readinessGrade = "NOT_READY";

    @Column(name = "requirements_verified_count", nullable = false)
    private Integer requirementsVerifiedCount = 0;

    @Column(name = "requirements_total_count", nullable = false)
    private Integer requirementsTotalCount = 0;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Column(name = "last_evaluated_at", nullable = false)
    private LocalDateTime lastEvaluatedAt;

    @OneToMany(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectQualityCheckItem> checkItems = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectQualityAudit() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public Double getOverallReadinessScore() { return overallReadinessScore; }
    public void setOverallReadinessScore(Double overallReadinessScore) { this.overallReadinessScore = overallReadinessScore; }
    public Double getAutomatedScore() { return automatedScore; }
    public void setAutomatedScore(Double automatedScore) { this.automatedScore = automatedScore; }
    public Double getManualScore() { return manualScore; }
    public void setManualScore(Double manualScore) { this.manualScore = manualScore; }
    public String getReadinessGrade() { return readinessGrade; }
    public void setReadinessGrade(String readinessGrade) { this.readinessGrade = readinessGrade; }
    public Integer getRequirementsVerifiedCount() { return requirementsVerifiedCount; }
    public void setRequirementsVerifiedCount(Integer requirementsVerifiedCount) { this.requirementsVerifiedCount = requirementsVerifiedCount; }
    public Integer getRequirementsTotalCount() { return requirementsTotalCount; }
    public void setRequirementsTotalCount(Integer requirementsTotalCount) { this.requirementsTotalCount = requirementsTotalCount; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public LocalDateTime getLastEvaluatedAt() { return lastEvaluatedAt; }
    public void setLastEvaluatedAt(LocalDateTime lastEvaluatedAt) { this.lastEvaluatedAt = lastEvaluatedAt; }
    public List<ProjectQualityCheckItem> getCheckItems() { return checkItems; }
    public void setCheckItems(List<ProjectQualityCheckItem> checkItems) { this.checkItems = checkItems; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}