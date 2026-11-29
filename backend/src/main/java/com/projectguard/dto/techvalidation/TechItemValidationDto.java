package com.projectguard.dto.techvalidation;

import com.projectguard.entity.enums.TechSuitability;
import java.util.ArrayList;
import java.util.List;

public class TechItemValidationDto {
    private Long technologyId;
    private String technologyName;
    private String category;
    private TechSuitability suitability;
    private Double compatibilityScore;
    private String fitReason;
    private List<String> missingPrerequisites = new ArrayList<>();
    private List<String> alternatives = new ArrayList<>();
    private List<String> learningRecommendations = new ArrayList<>();
    private Double learningHoursRequired = 0.0;

    public TechItemValidationDto() {}

    public Long getTechnologyId() { return technologyId; }
    public void setTechnologyId(Long technologyId) { this.technologyId = technologyId; }

    public String getTechnologyName() { return technologyName; }
    public void setTechnologyName(String technologyName) { this.technologyName = technologyName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public TechSuitability getSuitability() { return suitability; }
    public void setSuitability(TechSuitability suitability) { this.suitability = suitability; }

    public Double getCompatibilityScore() { return compatibilityScore; }
    public void setCompatibilityScore(Double compatibilityScore) { this.compatibilityScore = compatibilityScore; }

    public String getFitReason() { return fitReason; }
    public void setFitReason(String fitReason) { this.fitReason = fitReason; }

    public List<String> getMissingPrerequisites() { return missingPrerequisites; }
    public void setMissingPrerequisites(List<String> missingPrerequisites) { this.missingPrerequisites = missingPrerequisites; }

    public List<String> getAlternatives() { return alternatives; }
    public void setAlternatives(List<String> alternatives) { this.alternatives = alternatives; }

    public List<String> getLearningRecommendations() { return learningRecommendations; }
    public void setLearningRecommendations(List<String> learningRecommendations) { this.learningRecommendations = learningRecommendations; }

    public Double getLearningHoursRequired() { return learningHoursRequired; }
    public void setLearningHoursRequired(Double learningHoursRequired) { this.learningHoursRequired = learningHoursRequired; }
}

