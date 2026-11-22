package com.projectguard.entity;

import com.projectguard.entity.enums.*;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "project_risks",
        indexes = {
                @Index(name = "idx_risk_project", columnList = "project_id"),
                @Index(name = "idx_risk_student", columnList = "student_profile_id"),
                @Index(name = "idx_risk_category", columnList = "category"),
                @Index(name = "idx_risk_severity", columnList = "severity"),
                @Index(name = "idx_risk_status", columnList = "status"),
                @Index(name = "idx_risk_milestone", columnList = "milestone_id"),
                @Index(name = "idx_risk_task", columnList = "task_id")
        }
)
public class ProjectRisk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id")
    private ProjectRiskAssessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "milestone_id")
    private ProjectMilestone milestone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private ProjectTask task;

    @Column(name = "title", nullable = false, length = 250)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private RiskCategory category;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private RiskSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "likelihood", nullable = false, length = 20)
    private RiskLikelihood likelihood = RiskLikelihood.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "impact", nullable = false, length = 20)
    private RiskImpact impact = RiskImpact.MEDIUM;

    @Column(name = "detection_reason", columnDefinition = "TEXT", nullable = false)
    private String detectionReason;

    @Column(name = "supporting_evidence", columnDefinition = "TEXT")
    private String supportingEvidence;

    @Column(name = "recommended_mitigation", columnDefinition = "TEXT")
    private String recommendedMitigation;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RiskStatus status = RiskStatus.ACTIVE;

    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt = LocalDateTime.now();

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @OneToMany(mappedBy = "risk", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RiskMitigationAction> mitigationActions = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectRisk() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ProjectRiskAssessment getAssessment() { return assessment; }
    public void setAssessment(ProjectRiskAssessment assessment) { this.assessment = assessment; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }

    public ProjectMilestone getMilestone() { return milestone; }
    public void setMilestone(ProjectMilestone milestone) { this.milestone = milestone; }

    public ProjectTask getTask() { return task; }
    public void setTask(ProjectTask task) { this.task = task; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public RiskCategory getCategory() { return category; }
    public void setCategory(RiskCategory category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public RiskSeverity getSeverity() { return severity; }
    public void setSeverity(RiskSeverity severity) { this.severity = severity; }

    public RiskLikelihood getLikelihood() { return likelihood; }
    public void setLikelihood(RiskLikelihood likelihood) { this.likelihood = likelihood; }

    public RiskImpact getImpact() { return impact; }
    public void setImpact(RiskImpact impact) { this.impact = impact; }

    public String getDetectionReason() { return detectionReason; }
    public void setDetectionReason(String detectionReason) { this.detectionReason = detectionReason; }

    public String getSupportingEvidence() { return supportingEvidence; }
    public void setSupportingEvidence(String supportingEvidence) { this.supportingEvidence = supportingEvidence; }

    public String getRecommendedMitigation() { return recommendedMitigation; }
    public void setRecommendedMitigation(String recommendedMitigation) { this.recommendedMitigation = recommendedMitigation; }

    public RiskStatus getStatus() { return status; }
    public void setStatus(RiskStatus status) { this.status = status; }

    public LocalDateTime getDetectedAt() { return detectedAt; }
    public void setDetectedAt(LocalDateTime detectedAt) { this.detectedAt = detectedAt; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public List<RiskMitigationAction> getMitigationActions() { return mitigationActions; }
    public void setMitigationActions(List<RiskMitigationAction> mitigationActions) { this.mitigationActions = mitigationActions; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

