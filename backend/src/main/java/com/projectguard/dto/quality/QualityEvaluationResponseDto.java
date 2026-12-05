package com.projectguard.dto.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QualityEvaluationResponseDto {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private Long phase18AuditId;
    private Double overallQualityScore;
    private Double scoreDeltaFromPrevious;
    private List<QualityCategoryResultDto> categories = new ArrayList<>();
    private Map<String, Double> weightsSnapshot = new LinkedHashMap<>();
    private List<String> gaps = new ArrayList<>();
    private List<String> recommendations = new ArrayList<>();
    private String methodologyNotes;
    private LocalDateTime evaluatedAt;

    public QualityEvaluationResponseDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public Long getPhase18AuditId() { return phase18AuditId; }
    public void setPhase18AuditId(Long phase18AuditId) { this.phase18AuditId = phase18AuditId; }
    public Double getOverallQualityScore() { return overallQualityScore; }
    public void setOverallQualityScore(Double overallQualityScore) { this.overallQualityScore = overallQualityScore; }
    public Double getScoreDeltaFromPrevious() { return scoreDeltaFromPrevious; }
    public void setScoreDeltaFromPrevious(Double scoreDeltaFromPrevious) { this.scoreDeltaFromPrevious = scoreDeltaFromPrevious; }
    public List<QualityCategoryResultDto> getCategories() { return categories; }
    public void setCategories(List<QualityCategoryResultDto> categories) { this.categories = categories; }
    public Map<String, Double> getWeightsSnapshot() { return weightsSnapshot; }
    public void setWeightsSnapshot(Map<String, Double> weightsSnapshot) { this.weightsSnapshot = weightsSnapshot; }
    public List<String> getGaps() { return gaps; }
    public void setGaps(List<String> gaps) { this.gaps = gaps; }
    public List<String> getRecommendations() { return recommendations; }
    public void setRecommendations(List<String> recommendations) { this.recommendations = recommendations; }
    public String getMethodologyNotes() { return methodologyNotes; }
    public void setMethodologyNotes(String methodologyNotes) { this.methodologyNotes = methodologyNotes; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}

