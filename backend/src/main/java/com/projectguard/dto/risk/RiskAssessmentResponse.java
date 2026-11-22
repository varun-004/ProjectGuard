package com.projectguard.dto.risk;

import com.projectguard.entity.enums.RiskSeverity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class RiskAssessmentResponse {

    private Long id;
    private Long projectId;
    private String projectTitle;
    private Double overallRiskScore;
    private RiskSeverity riskLevel;
    private Double scheduleRiskScore;
    private Double technicalRiskScore;
    private Double resourceRiskScore;
    private Double requirementRiskScore;
    private Double qualityRiskScore;
    private String explanation;
    private String assessmentType;
    private String mlModelVersion;
    private LocalDateTime assessedAt;

    private int activeRisksCount;
    private int criticalWarningsCount;
    private List<ProjectRiskResponse> identifiedRisks;
    private List<EarlyWarningResponse> activeWarnings;
    private List<MitigationActionResponse> recommendedMitigations;
    private Map<String, Object> breakdown;
    private Boolean hasExecutionData;

    public RiskAssessmentResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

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

    public LocalDateTime getAssessedAt() { return assessedAt; }
    public void setAssessedAt(LocalDateTime assessedAt) { this.assessedAt = assessedAt; }

    public int getActiveRisksCount() { return activeRisksCount; }
    public void setActiveRisksCount(int activeRisksCount) { this.activeRisksCount = activeRisksCount; }

    public int getCriticalWarningsCount() { return criticalWarningsCount; }
    public void setCriticalWarningsCount(int criticalWarningsCount) { this.criticalWarningsCount = criticalWarningsCount; }

    public List<ProjectRiskResponse> getIdentifiedRisks() { return identifiedRisks; }
    public void setIdentifiedRisks(List<ProjectRiskResponse> identifiedRisks) { this.identifiedRisks = identifiedRisks; }

    public List<EarlyWarningResponse> getActiveWarnings() { return activeWarnings; }
    public void setActiveWarnings(List<EarlyWarningResponse> activeWarnings) { this.activeWarnings = activeWarnings; }

    public List<MitigationActionResponse> getRecommendedMitigations() { return recommendedMitigations; }
    public void setRecommendedMitigations(List<MitigationActionResponse> recommendedMitigations) { this.recommendedMitigations = recommendedMitigations; }

    public Map<String, Object> getBreakdown() { return breakdown; }
    public void setBreakdown(Map<String, Object> breakdown) { this.breakdown = breakdown; }

    public Boolean getHasExecutionData() { return hasExecutionData; }
    public void setHasExecutionData(Boolean hasExecutionData) { this.hasExecutionData = hasExecutionData; }
}

