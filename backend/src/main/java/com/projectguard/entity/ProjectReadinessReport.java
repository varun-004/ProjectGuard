package com.projectguard.entity;

import com.projectguard.entity.enums.ReadinessVerdict;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_readiness_reports",
        indexes = {
                @Index(name = "idx_prr_proj_stu", columnList = "project_id,student_profile_id,generated_at")
        }
)
public class ProjectReadinessReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "report_code", nullable = false, unique = true, length = 50)
    private String reportCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "final_verdict", nullable = false, length = 40)
    private ReadinessVerdict finalVerdict;

    @Column(name = "overall_weighted_score")
    private Double overallWeightedScore;

    @Column(name = "available_dimensions_count", nullable = false)
    private Integer availableDimensionsCount = 0;

    @Column(name = "total_dimensions_count", nullable = false)
    private Integer totalDimensionsCount = 9;

    @Column(name = "stale_dimensions_count", nullable = false)
    private Integer staleDimensionsCount = 0;

    @Column(name = "dimension_breakdown_json", nullable = false, columnDefinition = "LONGTEXT")
    private String dimensionBreakdownJson;

    @Column(name = "critical_blockers_json", columnDefinition = "TEXT")
    private String criticalBlockersJson;

    @Column(name = "missing_evidence_json", columnDefinition = "TEXT")
    private String missingEvidenceJson;

    @Column(name = "recommended_actions_json", columnDefinition = "TEXT")
    private String recommendedActionsJson;

    @Column(name = "strengths_json", columnDefinition = "TEXT")
    private String strengthsJson;

    @Column(name = "weaknesses_json", columnDefinition = "TEXT")
    private String weaknessesJson;

    @Column(name = "final_explanation", columnDefinition = "TEXT")
    private String finalExplanation;

    @Column(name = "methodology_notes", columnDefinition = "TEXT")
    private String methodologyNotes;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public ProjectReadinessReport() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public ReadinessVerdict getFinalVerdict() { return finalVerdict; }
    public void setFinalVerdict(ReadinessVerdict finalVerdict) { this.finalVerdict = finalVerdict; }
    public Double getOverallWeightedScore() { return overallWeightedScore; }
    public void setOverallWeightedScore(Double overallWeightedScore) { this.overallWeightedScore = overallWeightedScore; }
    public Integer getAvailableDimensionsCount() { return availableDimensionsCount; }
    public void setAvailableDimensionsCount(Integer availableDimensionsCount) { this.availableDimensionsCount = availableDimensionsCount; }
    public Integer getTotalDimensionsCount() { return totalDimensionsCount; }
    public void setTotalDimensionsCount(Integer totalDimensionsCount) { this.totalDimensionsCount = totalDimensionsCount; }
    public Integer getStaleDimensionsCount() { return staleDimensionsCount; }
    public void setStaleDimensionsCount(Integer staleDimensionsCount) { this.staleDimensionsCount = staleDimensionsCount; }
    public String getDimensionBreakdownJson() { return dimensionBreakdownJson; }
    public void setDimensionBreakdownJson(String dimensionBreakdownJson) { this.dimensionBreakdownJson = dimensionBreakdownJson; }
    public String getCriticalBlockersJson() { return criticalBlockersJson; }
    public void setCriticalBlockersJson(String criticalBlockersJson) { this.criticalBlockersJson = criticalBlockersJson; }
    public String getMissingEvidenceJson() { return missingEvidenceJson; }
    public void setMissingEvidenceJson(String missingEvidenceJson) { this.missingEvidenceJson = missingEvidenceJson; }
    public String getRecommendedActionsJson() { return recommendedActionsJson; }
    public void setRecommendedActionsJson(String recommendedActionsJson) { this.recommendedActionsJson = recommendedActionsJson; }
    public String getStrengthsJson() { return strengthsJson; }
    public void setStrengthsJson(String strengthsJson) { this.strengthsJson = strengthsJson; }
    public String getWeaknessesJson() { return weaknessesJson; }
    public void setWeaknessesJson(String weaknessesJson) { this.weaknessesJson = weaknessesJson; }
    public String getFinalExplanation() { return finalExplanation; }
    public void setFinalExplanation(String finalExplanation) { this.finalExplanation = finalExplanation; }
    public String getMethodologyNotes() { return methodologyNotes; }
    public void setMethodologyNotes(String methodologyNotes) { this.methodologyNotes = methodologyNotes; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

