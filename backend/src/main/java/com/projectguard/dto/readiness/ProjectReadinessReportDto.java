package com.projectguard.dto.readiness;

import com.projectguard.entity.enums.ReadinessVerdict;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ProjectReadinessReportDto {
    private Long id;
    private Long projectId;
    private String reportCode;
    private String projectTitle;
    private String studentName;
    private String studentUsername;
    private String engineeringBranch;
    private String projectDomain;
    private List<String> technologies = new ArrayList<>();
    private ReadinessVerdict finalVerdict;
    private Double overallWeightedScore;
    private Integer availableDimensionsCount;
    private Integer totalDimensionsCount;
    private Integer staleDimensionsCount;
    private List<ReadinessDimensionDto> dimensions = new ArrayList<>();
    private List<String> criticalBlockers = new ArrayList<>();
    private List<String> missingEvidence = new ArrayList<>();
    private List<String> recommendedActions = new ArrayList<>();
    private List<String> strengths = new ArrayList<>();
    private List<String> weaknesses = new ArrayList<>();
    private String finalExplanation;
    private String methodologyNotes;
    private Double scoreDeltaFromPrevious;
    private LocalDateTime generatedAt;

    public ProjectReadinessReportDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getStudentUsername() { return studentUsername; }
    public void setStudentUsername(String studentUsername) { this.studentUsername = studentUsername; }
    public String getEngineeringBranch() { return engineeringBranch; }
    public void setEngineeringBranch(String engineeringBranch) { this.engineeringBranch = engineeringBranch; }
    public String getProjectDomain() { return projectDomain; }
    public void setProjectDomain(String projectDomain) { this.projectDomain = projectDomain; }
    public List<String> getTechnologies() { return technologies; }
    public void setTechnologies(List<String> technologies) { this.technologies = technologies; }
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
    public List<ReadinessDimensionDto> getDimensions() { return dimensions; }
    public void setDimensions(List<ReadinessDimensionDto> dimensions) { this.dimensions = dimensions; }
    public List<String> getCriticalBlockers() { return criticalBlockers; }
    public void setCriticalBlockers(List<String> criticalBlockers) { this.criticalBlockers = criticalBlockers; }
    public List<String> getMissingEvidence() { return missingEvidence; }
    public void setMissingEvidence(List<String> missingEvidence) { this.missingEvidence = missingEvidence; }
    public List<String> getRecommendedActions() { return recommendedActions; }
    public void setRecommendedActions(List<String> recommendedActions) { this.recommendedActions = recommendedActions; }
    public List<String> getStrengths() { return strengths; }
    public void setStrengths(List<String> strengths) { this.strengths = strengths; }
    public List<String> getWeaknesses() { return weaknesses; }
    public void setWeaknesses(List<String> weaknesses) { this.weaknesses = weaknesses; }
    public String getFinalExplanation() { return finalExplanation; }
    public void setFinalExplanation(String finalExplanation) { this.finalExplanation = finalExplanation; }
    public String getMethodologyNotes() { return methodologyNotes; }
    public void setMethodologyNotes(String methodologyNotes) { this.methodologyNotes = methodologyNotes; }
    public Double getScoreDeltaFromPrevious() { return scoreDeltaFromPrevious; }
    public void setScoreDeltaFromPrevious(Double scoreDeltaFromPrevious) { this.scoreDeltaFromPrevious = scoreDeltaFromPrevious; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}

