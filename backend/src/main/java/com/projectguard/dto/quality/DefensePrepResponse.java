package com.projectguard.dto.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DefensePrepResponse {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private List<Map<String, String>> reportSections = new ArrayList<>();
    private List<Map<String, String>> slideDeckOutline = new ArrayList<>();
    private List<String> completedSections = new ArrayList<>();
    private Double preparationProgressPercentage;
    private Integer masteredQuestionsCount;
    private Integer totalQuestionsCount;
    private List<VivaQuestionDto> vivaQuestions = new ArrayList<>();
    private LocalDateTime generatedAt;

    public DefensePrepResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public List<Map<String, String>> getReportSections() { return reportSections; }
    public void setReportSections(List<Map<String, String>> reportSections) { this.reportSections = reportSections; }
    public List<Map<String, String>> getSlideDeckOutline() { return slideDeckOutline; }
    public void setSlideDeckOutline(List<Map<String, String>> slideDeckOutline) { this.slideDeckOutline = slideDeckOutline; }
    public List<String> getCompletedSections() { return completedSections; }
    public void setCompletedSections(List<String> completedSections) { this.completedSections = completedSections; }
    public Double getPreparationProgressPercentage() { return preparationProgressPercentage; }
    public void setPreparationProgressPercentage(Double preparationProgressPercentage) { this.preparationProgressPercentage = preparationProgressPercentage; }
    public Integer getMasteredQuestionsCount() { return masteredQuestionsCount; }
    public void setMasteredQuestionsCount(Integer masteredQuestionsCount) { this.masteredQuestionsCount = masteredQuestionsCount; }
    public Integer getTotalQuestionsCount() { return totalQuestionsCount; }
    public void setTotalQuestionsCount(Integer totalQuestionsCount) { this.totalQuestionsCount = totalQuestionsCount; }
    public List<VivaQuestionDto> getVivaQuestions() { return vivaQuestions; }
    public void setVivaQuestions(List<VivaQuestionDto> vivaQuestions) { this.vivaQuestions = vivaQuestions; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}

