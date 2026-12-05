package com.projectguard.dto.readiness;

import java.time.LocalDateTime;

public class ReadinessReportConfigDto {
    private Long id;
    private String configName;
    private Double feasibilityWeight = 10.0;
    private Double skillReadinessWeight = 12.0;
    private Double techFitWeight = 12.0;
    private Double timelineReadinessWeight = 12.0;
    private Double riskStatusWeight = 12.0;
    private Double reqCoverageWeight = 10.0;
    private Double traceabilityWeight = 12.0;
    private Double qualityWeight = 12.0;
    private Double defenseWeight = 8.0;
    private Double readyThreshold = 80.0;
    private Double improvementsThreshold = 55.0;
    private Integer minimumRequiredDimensions = 5;
    private String updatedByUsername;
    private LocalDateTime updatedAt;

    public ReadinessReportConfigDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }
    public Double getFeasibilityWeight() { return feasibilityWeight; }
    public void setFeasibilityWeight(Double feasibilityWeight) { this.feasibilityWeight = feasibilityWeight; }
    public Double getSkillReadinessWeight() { return skillReadinessWeight; }
    public void setSkillReadinessWeight(Double skillReadinessWeight) { this.skillReadinessWeight = skillReadinessWeight; }
    public Double getTechFitWeight() { return techFitWeight; }
    public void setTechFitWeight(Double techFitWeight) { this.techFitWeight = techFitWeight; }
    public Double getTimelineReadinessWeight() { return timelineReadinessWeight; }
    public void setTimelineReadinessWeight(Double timelineReadinessWeight) { this.timelineReadinessWeight = timelineReadinessWeight; }
    public Double getRiskStatusWeight() { return riskStatusWeight; }
    public void setRiskStatusWeight(Double riskStatusWeight) { this.riskStatusWeight = riskStatusWeight; }
    public Double getReqCoverageWeight() { return reqCoverageWeight; }
    public void setReqCoverageWeight(Double reqCoverageWeight) { this.reqCoverageWeight = reqCoverageWeight; }
    public Double getTraceabilityWeight() { return traceabilityWeight; }
    public void setTraceabilityWeight(Double traceabilityWeight) { this.traceabilityWeight = traceabilityWeight; }
    public Double getQualityWeight() { return qualityWeight; }
    public void setQualityWeight(Double qualityWeight) { this.qualityWeight = qualityWeight; }
    public Double getDefenseWeight() { return defenseWeight; }
    public void setDefenseWeight(Double defenseWeight) { this.defenseWeight = defenseWeight; }
    public Double getReadyThreshold() { return readyThreshold; }
    public void setReadyThreshold(Double readyThreshold) { this.readyThreshold = readyThreshold; }
    public Double getImprovementsThreshold() { return improvementsThreshold; }
    public void setImprovementsThreshold(Double improvementsThreshold) { this.improvementsThreshold = improvementsThreshold; }
    public Integer getMinimumRequiredDimensions() { return minimumRequiredDimensions; }
    public void setMinimumRequiredDimensions(Integer minimumRequiredDimensions) { this.minimumRequiredDimensions = minimumRequiredDimensions; }
    public String getUpdatedByUsername() { return updatedByUsername; }
    public void setUpdatedByUsername(String updatedByUsername) { this.updatedByUsername = updatedByUsername; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

