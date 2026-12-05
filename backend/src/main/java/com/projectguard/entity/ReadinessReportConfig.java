package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "readiness_report_configs")
public class ReadinessReportConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_name", nullable = false, unique = true, length = 100)
    private String configName;

    @Column(name = "feasibility_weight", nullable = false)
    private Double feasibilityWeight = 10.0;

    @Column(name = "skill_readiness_weight", nullable = false)
    private Double skillReadinessWeight = 12.0;

    @Column(name = "tech_fit_weight", nullable = false)
    private Double techFitWeight = 12.0;

    @Column(name = "timeline_readiness_weight", nullable = false)
    private Double timelineReadinessWeight = 12.0;

    @Column(name = "risk_status_weight", nullable = false)
    private Double riskStatusWeight = 12.0;

    @Column(name = "req_coverage_weight", nullable = false)
    private Double reqCoverageWeight = 10.0;

    @Column(name = "traceability_weight", nullable = false)
    private Double traceabilityWeight = 12.0;

    @Column(name = "quality_weight", nullable = false)
    private Double qualityWeight = 12.0;

    @Column(name = "defense_weight", nullable = false)
    private Double defenseWeight = 8.0;

    @Column(name = "ready_threshold", nullable = false)
    private Double readyThreshold = 80.0;

    @Column(name = "improvements_threshold", nullable = false)
    private Double improvementsThreshold = 55.0;

    @Column(name = "minimum_required_dimensions", nullable = false)
    private Integer minimumRequiredDimensions = 5;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "updated_by_username", length = 100)
    private String updatedByUsername;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ReadinessReportConfig() {}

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
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public String getUpdatedByUsername() { return updatedByUsername; }
    public void setUpdatedByUsername(String updatedByUsername) { this.updatedByUsername = updatedByUsername; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

