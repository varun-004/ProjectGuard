package com.projectguard.dto.mldataset;

import java.util.List;
import java.util.Map;

public class OutcomeEvaluationCriteriaDto {

    private Long datasetId;
    private Long projectId;
    private String projectTitle;
    private Long studentProfileId;
    private String studentName;

    // Initial snapshot features
    private Integer initialRequirements;
    private Integer initialFeatures;
    private Double initialEstimatedEffort;

    // Actual execution results
    private Integer actualRequirementsAchieved;
    private Integer actualFeaturesCompleted;
    private Double actualEffortHours;
    private Integer timelineVarianceDays;
    private String finalCompletionStatus;
    private String evidence;

    // Objective policy evaluations
    private Double requirementsCompletionRate;
    private Double featuresCompletionRate;
    private Double effortVarianceRatio;
    private String suggestedOutcome;
    private String policyRationale;
    private List<Map<String, Object>> criteriaChecklist;

    public OutcomeEvaluationCriteriaDto() {}

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public Integer getInitialRequirements() { return initialRequirements; }
    public void setInitialRequirements(Integer initialRequirements) { this.initialRequirements = initialRequirements; }

    public Integer getInitialFeatures() { return initialFeatures; }
    public void setInitialFeatures(Integer initialFeatures) { this.initialFeatures = initialFeatures; }

    public Double getInitialEstimatedEffort() { return initialEstimatedEffort; }
    public void setInitialEstimatedEffort(Double initialEstimatedEffort) { this.initialEstimatedEffort = initialEstimatedEffort; }

    public Integer getActualRequirementsAchieved() { return actualRequirementsAchieved; }
    public void setActualRequirementsAchieved(Integer actualRequirementsAchieved) { this.actualRequirementsAchieved = actualRequirementsAchieved; }

    public Integer getActualFeaturesCompleted() { return actualFeaturesCompleted; }
    public void setActualFeaturesCompleted(Integer actualFeaturesCompleted) { this.actualFeaturesCompleted = actualFeaturesCompleted; }

    public Double getActualEffortHours() { return actualEffortHours; }
    public void setActualEffortHours(Double actualEffortHours) { this.actualEffortHours = actualEffortHours; }

    public Integer getTimelineVarianceDays() { return timelineVarianceDays; }
    public void setTimelineVarianceDays(Integer timelineVarianceDays) { this.timelineVarianceDays = timelineVarianceDays; }

    public String getFinalCompletionStatus() { return finalCompletionStatus; }
    public void setFinalCompletionStatus(String finalCompletionStatus) { this.finalCompletionStatus = finalCompletionStatus; }

    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }

    public Double getRequirementsCompletionRate() { return requirementsCompletionRate; }
    public void setRequirementsCompletionRate(Double requirementsCompletionRate) { this.requirementsCompletionRate = requirementsCompletionRate; }

    public Double getFeaturesCompletionRate() { return featuresCompletionRate; }
    public void setFeaturesCompletionRate(Double featuresCompletionRate) { this.featuresCompletionRate = featuresCompletionRate; }

    public Double getEffortVarianceRatio() { return effortVarianceRatio; }
    public void setEffortVarianceRatio(Double effortVarianceRatio) { this.effortVarianceRatio = effortVarianceRatio; }

    public String getSuggestedOutcome() { return suggestedOutcome; }
    public void setSuggestedOutcome(String suggestedOutcome) { this.suggestedOutcome = suggestedOutcome; }

    public String getPolicyRationale() { return policyRationale; }
    public void setPolicyRationale(String policyRationale) { this.policyRationale = policyRationale; }

    public List<Map<String, Object>> getCriteriaChecklist() { return criteriaChecklist; }
    public void setCriteriaChecklist(List<Map<String, Object>> criteriaChecklist) { this.criteriaChecklist = criteriaChecklist; }
}

