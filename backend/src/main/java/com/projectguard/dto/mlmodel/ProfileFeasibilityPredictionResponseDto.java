package com.projectguard.dto.mlmodel;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ProfileFeasibilityPredictionResponseDto {

    private String status;
    private String inputStatus;
    private String prediction;
    private Double probability;
    private String modelVersion;
    private String algorithm;
    private LocalDateTime predictedAt;

    private Long projectId;
    private String projectTitle;
    private String projectComplexity;

    private Long studentProfileId;
    private String studentName;
    private String branchName;

    private boolean isProfileBased;
    private Map<String, Object> featureSnapshot;

    // Explainability and Actionable Guidance
    private List<String> positiveFactors;
    private List<String> riskFactors;
    private List<String> recommendations;
    private List<String> missingFeatures;
    private String disclaimer;
    private String message;

    public ProfileFeasibilityPredictionResponseDto() {}

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getInputStatus() { return inputStatus; }
    public void setInputStatus(String inputStatus) { this.inputStatus = inputStatus; }

    public String getPrediction() { return prediction; }
    public void setPrediction(String prediction) { this.prediction = prediction; }

    public Double getProbability() { return probability; }
    public void setProbability(Double probability) { this.probability = probability; }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

    public String getAlgorithm() { return algorithm; }
    public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }

    public LocalDateTime getPredictedAt() { return predictedAt; }
    public void setPredictedAt(LocalDateTime predictedAt) { this.predictedAt = predictedAt; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public String getProjectComplexity() { return projectComplexity; }
    public void setProjectComplexity(String projectComplexity) { this.projectComplexity = projectComplexity; }

    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }

    public boolean isProfileBased() { return isProfileBased; }
    public void setProfileBased(boolean profileBased) { isProfileBased = profileBased; }

    public Map<String, Object> getFeatureSnapshot() { return featureSnapshot; }
    public void setFeatureSnapshot(Map<String, Object> featureSnapshot) { this.featureSnapshot = featureSnapshot; }

    public List<String> getPositiveFactors() { return positiveFactors; }
    public void setPositiveFactors(List<String> positiveFactors) { this.positiveFactors = positiveFactors; }

    public List<String> getRiskFactors() { return riskFactors; }
    public void setRiskFactors(List<String> riskFactors) { this.riskFactors = riskFactors; }

    public List<String> getRecommendations() { return recommendations; }
    public void setRecommendations(List<String> recommendations) { this.recommendations = recommendations; }

    public List<String> getMissingFeatures() { return missingFeatures; }
    public void setMissingFeatures(List<String> missingFeatures) { this.missingFeatures = missingFeatures; }

    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}

