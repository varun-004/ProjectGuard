package com.projectguard.dto.techvalidation;

import com.projectguard.entity.enums.TechValidationStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TechValidationResponse {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private Long studentProfileId;
    private String studentName;
    private Double overallScore;
    private TechValidationStatus status;
    private String summary;
    private Map<String, Boolean> architecturalCoverage = new LinkedHashMap<>();
    private List<TechItemValidationDto> technologies = new ArrayList<>();
    private String stackCompatibilityAnalysis;
    private List<String> recommendations = new ArrayList<>();
    private LocalDateTime validatedAt;

    public TechValidationResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public Double getOverallScore() { return overallScore; }
    public void setOverallScore(Double overallScore) { this.overallScore = overallScore; }

    public TechValidationStatus getStatus() { return status; }
    public void setStatus(TechValidationStatus status) { this.status = status; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public Map<String, Boolean> getArchitecturalCoverage() { return architecturalCoverage; }
    public void setArchitecturalCoverage(Map<String, Boolean> architecturalCoverage) { this.architecturalCoverage = architecturalCoverage; }

    public List<TechItemValidationDto> getTechnologies() { return technologies; }
    public void setTechnologies(List<TechItemValidationDto> technologies) { this.technologies = technologies; }

    public String getStackCompatibilityAnalysis() { return stackCompatibilityAnalysis; }
    public void setStackCompatibilityAnalysis(String stackCompatibilityAnalysis) { this.stackCompatibilityAnalysis = stackCompatibilityAnalysis; }

    public List<String> getRecommendations() { return recommendations; }
    public void setRecommendations(List<String> recommendations) { this.recommendations = recommendations; }

    public LocalDateTime getValidatedAt() { return validatedAt; }
    public void setValidatedAt(LocalDateTime validatedAt) { this.validatedAt = validatedAt; }
}

