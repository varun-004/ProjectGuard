package com.projectguard.entity;

import com.projectguard.entity.enums.RiskSeverity;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "project_risk_assessments",
        indexes = {
                @Index(name = "idx_assessment_project", columnList = "project_id"),
                @Index(name = "idx_assessment_student", columnList = "student_profile_id"),
                @Index(name = "idx_assessment_date", columnList = "assessed_at")
        }
)
public class ProjectRiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "overall_risk_score", nullable = false)
    private Double overallRiskScore; // 0 - 100

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskSeverity riskLevel;

    @Column(name = "schedule_risk_score", nullable = false)
    private Double scheduleRiskScore;

    @Column(name = "technical_risk_score", nullable = false)
    private Double technicalRiskScore;

    @Column(name = "resource_risk_score", nullable = false)
    private Double resourceRiskScore;

    @Column(name = "requirement_risk_score", nullable = false)
    private Double requirementRiskScore;

    @Column(name = "quality_risk_score", nullable = false)
    private Double qualityRiskScore;

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "assessment_type", length = 50)
    private String assessmentType = "RULE_BASED";

    @Column(name = "ml_model_version", length = 50)
    private String mlModelVersion;

    @OneToMany(mappedBy = "assessment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectRisk> identifiedRisks = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "assessed_at", nullable = false, updatable = false)
    private LocalDateTime assessedAt;

    public ProjectRiskAssessment() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }

    public Double getOverallRiskScore() { return overallRiskScore; }
    public void setOverallRiskScore(Double overallRiskScore) { this.overallRiskScore = overallRiskScore; }

    public RiskSeverity getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskSeverity riskLevel) { this.riskLevel = riskLevel; }

    public Double getScheduleRiskScore() { return scheduleRiskScore; }
    public void setScheduleRiskScore(Double scheduleRiskScore) { this.scheduleRiskScore = scheduleRiskScore; }

    public Double getTechnicalRiskScore() { return technicalRiskScore; }
    public void setTechnicalRiskScore(Double technicalRiskScore) { this.technicalRiskScore = technicalRiskScore; }

    public Double getResourceRiskScore() { return resourceRiskScore; }
    public void setResourceRiskScore(Double resourceRiskScore) { this.resourceRiskScore = resourceRiskScore; }

    public Double getRequirementRiskScore() { return requirementRiskScore; }
    public void setRequirementRiskScore(Double requirementRiskScore) { this.requirementRiskScore = requirementRiskScore; }

    public Double getQualityRiskScore() { return qualityRiskScore; }
    public void setQualityRiskScore(Double qualityRiskScore) { this.qualityRiskScore = qualityRiskScore; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getAssessmentType() { return assessmentType; }
    public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }

    public String getMlModelVersion() { return mlModelVersion; }
    public void setMlModelVersion(String mlModelVersion) { this.mlModelVersion = mlModelVersion; }

    public List<ProjectRisk> getIdentifiedRisks() { return identifiedRisks; }
    public void setIdentifiedRisks(List<ProjectRisk> identifiedRisks) { this.identifiedRisks = identifiedRisks; }

    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }
}

