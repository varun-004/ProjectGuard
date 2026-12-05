package com.projectguard.dto.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class QualityAuditResponse {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private Double overallReadinessScore;
    private Double automatedScore;
    private Double manualScore;
    private String readinessGrade;
    private Integer requirementsVerifiedCount;
    private Integer requirementsTotalCount;
    private String summary;
    private LocalDateTime lastEvaluatedAt;
    private List<QualityCheckItemDto> items = new ArrayList<>();

    public QualityAuditResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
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
    public List<QualityCheckItemDto> getItems() { return items; }
    public void setItems(List<QualityCheckItemDto> items) { this.items = items; }
}

