package com.projectguard.dto.learning;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LearningPathResponse {
    private Long id;
    private Long studentProfileId;
    private Long projectId;
    private String projectTitle;
    private String title;
    private String summary;
    private String generationSource;
    private Boolean aiProviderUsed;
    private Double totalEstimatedHours;
    private Double completedHours;
    private Double completionPercentage;
    private String status;
    private LocalDateTime generatedAt;
    private List<LearningPathItemDto> items = new ArrayList<>();

    public LearningPathResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getGenerationSource() { return generationSource; }
    public void setGenerationSource(String generationSource) { this.generationSource = generationSource; }
    public Boolean getAiProviderUsed() { return aiProviderUsed; }
    public void setAiProviderUsed(Boolean aiProviderUsed) { this.aiProviderUsed = aiProviderUsed; }
    public Double getTotalEstimatedHours() { return totalEstimatedHours; }
    public void setTotalEstimatedHours(Double totalEstimatedHours) { this.totalEstimatedHours = totalEstimatedHours; }
    public Double getCompletedHours() { return completedHours; }
    public void setCompletedHours(Double completedHours) { this.completedHours = completedHours; }
    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public List<LearningPathItemDto> getItems() { return items; }
    public void setItems(List<LearningPathItemDto> items) { this.items = items; }
}

