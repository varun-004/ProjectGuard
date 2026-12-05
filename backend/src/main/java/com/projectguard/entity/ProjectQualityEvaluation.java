package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_quality_evaluations",
        indexes = {
                @Index(name = "idx_pqe_proj_stu", columnList = "project_id,student_profile_id,evaluated_at")
        }
)
public class ProjectQualityEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quality_audit_id")
    private ProjectQualityAudit qualityAudit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "config_id")
    private QualityScoringConfig config;

    @Column(name = "requirement_coverage_score")
    private Double requirementCoverageScore;

    @Column(name = "req_coverage_evidence_mode", nullable = false, length = 30)
    private String reqCoverageEvidenceMode;

    @Column(name = "testing_completeness_score")
    private Double testingCompletenessScore;

    @Column(name = "testing_evidence_mode", nullable = false, length = 30)
    private String testingEvidenceMode;

    @Column(name = "documentation_completeness_score")
    private Double documentationCompletenessScore;

    @Column(name = "documentation_evidence_mode", nullable = false, length = 30)
    private String documentationEvidenceMode;

    @Column(name = "architecture_quality_score")
    private Double architectureQualityScore;

    @Column(name = "architecture_evidence_mode", nullable = false, length = 30)
    private String architectureEvidenceMode;

    @Column(name = "security_checklist_score")
    private Double securityChecklistScore;

    @Column(name = "security_evidence_mode", nullable = false, length = 30)
    private String securityEvidenceMode;

    @Column(name = "code_quality_score")
    private Double codeQualityScore;

    @Column(name = "code_quality_evidence_mode", nullable = false, length = 30)
    private String codeQualityEvidenceMode = "NOT_AVAILABLE";

    @Column(name = "overall_quality_score", nullable = false)
    private Double overallQualityScore = 0.0;

    @Column(name = "score_delta_from_previous")
    private Double scoreDeltaFromPrevious;

    @Column(name = "weights_snapshot_json", columnDefinition = "TEXT")
    private String weightsSnapshotJson;

    @Column(name = "gaps_json", columnDefinition = "TEXT")
    private String gapsJson;

    @Column(name = "recommendations_json", columnDefinition = "TEXT")
    private String recommendationsJson;

    @Column(name = "methodology_notes", columnDefinition = "TEXT")
    private String methodologyNotes;

    @Column(name = "evaluated_at", nullable = false)
    private LocalDateTime evaluatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public ProjectQualityEvaluation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public ProjectQualityAudit getQualityAudit() { return qualityAudit; }
    public void setQualityAudit(ProjectQualityAudit qualityAudit) { this.qualityAudit = qualityAudit; }
    public QualityScoringConfig getConfig() { return config; }
    public void setConfig(QualityScoringConfig config) { this.config = config; }
    public Double getRequirementCoverageScore() { return requirementCoverageScore; }
    public void setRequirementCoverageScore(Double requirementCoverageScore) { this.requirementCoverageScore = requirementCoverageScore; }
    public String getReqCoverageEvidenceMode() { return reqCoverageEvidenceMode; }
    public void setReqCoverageEvidenceMode(String reqCoverageEvidenceMode) { this.reqCoverageEvidenceMode = reqCoverageEvidenceMode; }
    public Double getTestingCompletenessScore() { return testingCompletenessScore; }
    public void setTestingCompletenessScore(Double testingCompletenessScore) { this.testingCompletenessScore = testingCompletenessScore; }
    public String getTestingEvidenceMode() { return testingEvidenceMode; }
    public void setTestingEvidenceMode(String testingEvidenceMode) { this.testingEvidenceMode = testingEvidenceMode; }
    public Double getDocumentationCompletenessScore() { return documentationCompletenessScore; }
    public void setDocumentationCompletenessScore(Double documentationCompletenessScore) { this.documentationCompletenessScore = documentationCompletenessScore; }
    public String getDocumentationEvidenceMode() { return documentationEvidenceMode; }
    public void setDocumentationEvidenceMode(String documentationEvidenceMode) { this.documentationEvidenceMode = documentationEvidenceMode; }
    public Double getArchitectureQualityScore() { return architectureQualityScore; }
    public void setArchitectureQualityScore(Double architectureQualityScore) { this.architectureQualityScore = architectureQualityScore; }
    public String getArchitectureEvidenceMode() { return architectureEvidenceMode; }
    public void setArchitectureEvidenceMode(String architectureEvidenceMode) { this.architectureEvidenceMode = architectureEvidenceMode; }
    public Double getSecurityChecklistScore() { return securityChecklistScore; }
    public void setSecurityChecklistScore(Double securityChecklistScore) { this.securityChecklistScore = securityChecklistScore; }
    public String getSecurityEvidenceMode() { return securityEvidenceMode; }
    public void setSecurityEvidenceMode(String securityEvidenceMode) { this.securityEvidenceMode = securityEvidenceMode; }
    public Double getCodeQualityScore() { return codeQualityScore; }
    public void setCodeQualityScore(Double codeQualityScore) { this.codeQualityScore = codeQualityScore; }
    public String getCodeQualityEvidenceMode() { return codeQualityEvidenceMode; }
    public void setCodeQualityEvidenceMode(String codeQualityEvidenceMode) { this.codeQualityEvidenceMode = codeQualityEvidenceMode; }
    public Double getOverallQualityScore() { return overallQualityScore; }
    public void setOverallQualityScore(Double overallQualityScore) { this.overallQualityScore = overallQualityScore; }
    public Double getScoreDeltaFromPrevious() { return scoreDeltaFromPrevious; }
    public void setScoreDeltaFromPrevious(Double scoreDeltaFromPrevious) { this.scoreDeltaFromPrevious = scoreDeltaFromPrevious; }
    public String getWeightsSnapshotJson() { return weightsSnapshotJson; }
    public void setWeightsSnapshotJson(String weightsSnapshotJson) { this.weightsSnapshotJson = weightsSnapshotJson; }
    public String getGapsJson() { return gapsJson; }
    public void setGapsJson(String gapsJson) { this.gapsJson = gapsJson; }
    public String getRecommendationsJson() { return recommendationsJson; }
    public void setRecommendationsJson(String recommendationsJson) { this.recommendationsJson = recommendationsJson; }
    public String getMethodologyNotes() { return methodologyNotes; }
    public void setMethodologyNotes(String methodologyNotes) { this.methodologyNotes = methodologyNotes; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

