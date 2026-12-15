package com.projectguard.dto.effort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EffortEstimationResponse {
    private Long id;
    private Long projectId;
    private String projectTitle;
    private Long studentProfileId;
    private Double totalEstimatedHours;
    private Double optimisticHours;
    private Double pessimisticHours;
    private Double estimatedDurationWeeks;
    private LocalDate estimatedCompletionDate;
    private Double baselineDevelopmentHours;
    private Double learningBufferHours;
    private Double complexityMultiplier;
    private Double teamCapacityFactor;
    private String assumptions;
    private Boolean noRequirements;
    private Boolean requirementCountFallbackUsed;
    private Integer assumedRequirementCount;
    private Integer actualRequirementCount; private Integer teamSize; private Double weeklyAvailabilityHours;
    private List<PhaseEffortItemDto> phases = new ArrayList<>();
    private List<DelayFactorDto> delayFactors = new ArrayList<>();
    private LocalDateTime estimatedAt;

    public EffortEstimationResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Long getStudentProfileId() { return studentProfileId; }
    public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

    public Double getTotalEstimatedHours() { return totalEstimatedHours; }
    public void setTotalEstimatedHours(Double totalEstimatedHours) { this.totalEstimatedHours = totalEstimatedHours; }

    public Double getOptimisticHours() { return optimisticHours; }
    public void setOptimisticHours(Double optimisticHours) { this.optimisticHours = optimisticHours; }

    public Double getPessimisticHours() { return pessimisticHours; }
    public void setPessimisticHours(Double pessimisticHours) { this.pessimisticHours = pessimisticHours; }

    public Double getEstimatedDurationWeeks() { return estimatedDurationWeeks; }
    public void setEstimatedDurationWeeks(Double estimatedDurationWeeks) { this.estimatedDurationWeeks = estimatedDurationWeeks; }

    public LocalDate getEstimatedCompletionDate() { return estimatedCompletionDate; }
    public void setEstimatedCompletionDate(LocalDate estimatedCompletionDate) { this.estimatedCompletionDate = estimatedCompletionDate; }

    public Double getBaselineDevelopmentHours() { return baselineDevelopmentHours; }
    public void setBaselineDevelopmentHours(Double baselineDevelopmentHours) { this.baselineDevelopmentHours = baselineDevelopmentHours; }

    public Double getLearningBufferHours() { return learningBufferHours; }
    public void setLearningBufferHours(Double learningBufferHours) { this.learningBufferHours = learningBufferHours; }

    public Double getComplexityMultiplier() { return complexityMultiplier; }
    public void setComplexityMultiplier(Double complexityMultiplier) { this.complexityMultiplier = complexityMultiplier; }

    public Double getTeamCapacityFactor() { return teamCapacityFactor; }
    public void setTeamCapacityFactor(Double teamCapacityFactor) { this.teamCapacityFactor = teamCapacityFactor; }

    public String getAssumptions() { return assumptions; }
    public void setAssumptions(String assumptions) { this.assumptions = assumptions; }

    public Boolean getNoRequirements() { return noRequirements; }
    public void setNoRequirements(Boolean noRequirements) { this.noRequirements = noRequirements; }

    public Boolean getRequirementCountFallbackUsed() { return requirementCountFallbackUsed; }
    public void setRequirementCountFallbackUsed(Boolean requirementCountFallbackUsed) { this.requirementCountFallbackUsed = requirementCountFallbackUsed; }

    public Integer getAssumedRequirementCount() { return assumedRequirementCount; }
    public void setAssumedRequirementCount(Integer assumedRequirementCount) { this.assumedRequirementCount = assumedRequirementCount; }

    public Integer getActualRequirementCount() { return actualRequirementCount; }
    public void setActualRequirementCount(Integer actualRequirementCount) { this.actualRequirementCount = actualRequirementCount; }

    public List<PhaseEffortItemDto> getPhases() { return phases; }
    public void setPhases(List<PhaseEffortItemDto> phases) { this.phases = phases; }

    public List<DelayFactorDto> getDelayFactors() { return delayFactors; }
    public void setDelayFactors(List<DelayFactorDto> delayFactors) { this.delayFactors = delayFactors; }

    public LocalDateTime getEstimatedAt() { return estimatedAt; }
    public void setEstimatedAt(LocalDateTime estimatedAt) { this.estimatedAt = estimatedAt; } public Integer getTeamSize() { return teamSize; } public void setTeamSize(Integer teamSize) { this.teamSize = teamSize; } public Double getWeeklyAvailabilityHours() { return weeklyAvailabilityHours; } public void setWeeklyAvailabilityHours(Double weeklyAvailabilityHours) { this.weeklyAvailabilityHours = weeklyAvailabilityHours; }
}
