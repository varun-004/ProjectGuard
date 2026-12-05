package com.projectguard.dto.change;

import com.projectguard.entity.enums.ChangeRequestStatus;
import com.projectguard.entity.enums.ImpactLevel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ChangeImpactResponseDto {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private Long requirementId;
    private String changeCode;
    private String requirementTitleBefore;
    private String requirementTextBefore;
    private String complexityBefore;
    private String priorityBefore;
    private String requirementTitleAfter;
    private String requirementTextAfter;
    private String complexityAfter;
    private String priorityAfter;
    private String changeReason;
    private ChangeRequestStatus status;
    private ImpactLevel impactLevel;
    private Double additionalEffortHours;
    private Integer timelineImpactDays;
    private Double timelineImpactWeeks;
    private Double complexityDeltaScore;
    private String techCompatibilityImpact;
    private String architectureImpactSummary;
    private String implementationImpactSummary;
    private List<String> additionalSkills = new ArrayList<>();
    private List<String> affectedComponents = new ArrayList<>();
    private List<String> affectedMilestones = new ArrayList<>();
    private List<String> affectedTasks = new ArrayList<>();
    private List<String> newTechnicalRisks = new ArrayList<>();
    private List<String> recommendedMitigations = new ArrayList<>();
    private String assumptionsExplanation;
    private String requestedByUsername;
    private String reviewedByUsername;
    private String reviewComments;
    private LocalDateTime reviewedAt;
    private Boolean appliedToPlanning;
    private LocalDateTime appliedAt;
    private LocalDateTime createdAt;
    private List<RequirementVersionHistoryDto> history = new ArrayList<>();

    public ChangeImpactResponseDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }
    public String getChangeCode() { return changeCode; }
    public void setChangeCode(String changeCode) { this.changeCode = changeCode; }
    public String getRequirementTitleBefore() { return requirementTitleBefore; }
    public void setRequirementTitleBefore(String requirementTitleBefore) { this.requirementTitleBefore = requirementTitleBefore; }
    public String getRequirementTextBefore() { return requirementTextBefore; }
    public void setRequirementTextBefore(String requirementTextBefore) { this.requirementTextBefore = requirementTextBefore; }
    public String getComplexityBefore() { return complexityBefore; }
    public void setComplexityBefore(String complexityBefore) { this.complexityBefore = complexityBefore; }
    public String getPriorityBefore() { return priorityBefore; }
    public void setPriorityBefore(String priorityBefore) { this.priorityBefore = priorityBefore; }
    public String getRequirementTitleAfter() { return requirementTitleAfter; }
    public void setRequirementTitleAfter(String requirementTitleAfter) { this.requirementTitleAfter = requirementTitleAfter; }
    public String getRequirementTextAfter() { return requirementTextAfter; }
    public void setRequirementTextAfter(String requirementTextAfter) { this.requirementTextAfter = requirementTextAfter; }
    public String getComplexityAfter() { return complexityAfter; }
    public void setComplexityAfter(String complexityAfter) { this.complexityAfter = complexityAfter; }
    public String getPriorityAfter() { return priorityAfter; }
    public void setPriorityAfter(String priorityAfter) { this.priorityAfter = priorityAfter; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
    public ChangeRequestStatus getStatus() { return status; }
    public void setStatus(ChangeRequestStatus status) { this.status = status; }
    public ImpactLevel getImpactLevel() { return impactLevel; }
    public void setImpactLevel(ImpactLevel impactLevel) { this.impactLevel = impactLevel; }
    public Double getAdditionalEffortHours() { return additionalEffortHours; }
    public void setAdditionalEffortHours(Double additionalEffortHours) { this.additionalEffortHours = additionalEffortHours; }
    public Integer getTimelineImpactDays() { return timelineImpactDays; }
    public void setTimelineImpactDays(Integer timelineImpactDays) { this.timelineImpactDays = timelineImpactDays; }
    public Double getTimelineImpactWeeks() { return timelineImpactWeeks; }
    public void setTimelineImpactWeeks(Double timelineImpactWeeks) { this.timelineImpactWeeks = timelineImpactWeeks; }
    public Double getComplexityDeltaScore() { return complexityDeltaScore; }
    public void setComplexityDeltaScore(Double complexityDeltaScore) { this.complexityDeltaScore = complexityDeltaScore; }
    public String getTechCompatibilityImpact() { return techCompatibilityImpact; }
    public void setTechCompatibilityImpact(String techCompatibilityImpact) { this.techCompatibilityImpact = techCompatibilityImpact; }
    public String getArchitectureImpactSummary() { return architectureImpactSummary; }
    public void setArchitectureImpactSummary(String architectureImpactSummary) { this.architectureImpactSummary = architectureImpactSummary; }
    public String getImplementationImpactSummary() { return implementationImpactSummary; }
    public void setImplementationImpactSummary(String implementationImpactSummary) { this.implementationImpactSummary = implementationImpactSummary; }
    public List<String> getAdditionalSkills() { return additionalSkills; }
    public void setAdditionalSkills(List<String> additionalSkills) { this.additionalSkills = additionalSkills; }
    public List<String> getAffectedComponents() { return affectedComponents; }
    public void setAffectedComponents(List<String> affectedComponents) { this.affectedComponents = affectedComponents; }
    public List<String> getAffectedMilestones() { return affectedMilestones; }
    public void setAffectedMilestones(List<String> affectedMilestones) { this.affectedMilestones = affectedMilestones; }
    public List<String> getAffectedTasks() { return affectedTasks; }
    public void setAffectedTasks(List<String> affectedTasks) { this.affectedTasks = affectedTasks; }
    public List<String> getNewTechnicalRisks() { return newTechnicalRisks; }
    public void setNewTechnicalRisks(List<String> newTechnicalRisks) { this.newTechnicalRisks = newTechnicalRisks; }
    public List<String> getRecommendedMitigations() { return recommendedMitigations; }
    public void setRecommendedMitigations(List<String> recommendedMitigations) { this.recommendedMitigations = recommendedMitigations; }
    public String getAssumptionsExplanation() { return assumptionsExplanation; }
    public void setAssumptionsExplanation(String assumptionsExplanation) { this.assumptionsExplanation = assumptionsExplanation; }
    public String getRequestedByUsername() { return requestedByUsername; }
    public void setRequestedByUsername(String requestedByUsername) { this.requestedByUsername = requestedByUsername; }
    public String getReviewedByUsername() { return reviewedByUsername; }
    public void setReviewedByUsername(String reviewedByUsername) { this.reviewedByUsername = reviewedByUsername; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public Boolean getAppliedToPlanning() { return appliedToPlanning; }
    public void setAppliedToPlanning(Boolean appliedToPlanning) { this.appliedToPlanning = appliedToPlanning; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<RequirementVersionHistoryDto> getHistory() { return history; }
    public void setHistory(List<RequirementVersionHistoryDto> history) { this.history = history; }
}

