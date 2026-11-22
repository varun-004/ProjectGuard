package com.projectguard.dto.risk;

import com.projectguard.entity.enums.*;

import java.time.LocalDateTime;

public class ProjectRiskResponse {

    private Long id;
    private Long projectId;
    private String projectTitle;
    private Long milestoneId;
    private String milestoneTitle;
    private Long taskId;
    private String taskTitle;
    private String title;
    private RiskCategory category;
    private String description;
    private RiskSeverity severity;
    private RiskLikelihood likelihood;
    private RiskImpact impact;
    private String detectionReason;
    private String supportingEvidence;
    private String recommendedMitigation;
    private RiskStatus status;
    private LocalDateTime detectedAt;
    private LocalDateTime resolvedAt;

    public ProjectRiskResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Long getMilestoneId() { return milestoneId; }
    public void setMilestoneId(Long milestoneId) { this.milestoneId = milestoneId; }

    public String getMilestoneTitle() { return milestoneTitle; }
    public void setMilestoneTitle(String milestoneTitle) { this.milestoneTitle = milestoneTitle; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }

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
}

