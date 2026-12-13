package com.projectguard.dto.roadmap;

import com.projectguard.dto.risk.MilestoneResponse;
import com.projectguard.dto.risk.TaskResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RoadmapResponse {
    private Long projectId;
    private String projectTitle;
    private Integer totalMilestones;
    private Integer totalTasks;
    private Double totalEstimatedHours;
    private Double totalLoggedHours;
    private Double completionPercentage;
    private String overallStatus; // ON_TRACK, AT_RISK, DELAYED, COMPLETED
    private LocalDate startDate;
    private LocalDate projectedCompletionDate;
    private String summary;
    private Double effortTotalHours;
    private Double estimatedDurationWeeks;
    private String effortAssumptions;
    private Boolean noRequirements;
    private Boolean requirementCountFallbackUsed;
    private Integer assumedRequirementCount;
    private Integer actualRequirementCount;
    private String domainTemplateApplied;
    private Boolean genericFallbackUsed;
    private TaskResponse nextActionableTask;
    private List<MilestoneResponse> milestones = new ArrayList<>();
    private LocalDateTime generatedAt;

    public RoadmapResponse() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Integer getTotalMilestones() { return totalMilestones; }
    public void setTotalMilestones(Integer totalMilestones) { this.totalMilestones = totalMilestones; }

    public Integer getTotalTasks() { return totalTasks; }
    public void setTotalTasks(Integer totalTasks) { this.totalTasks = totalTasks; }

    public Double getTotalEstimatedHours() { return totalEstimatedHours; }
    public void setTotalEstimatedHours(Double totalEstimatedHours) { this.totalEstimatedHours = totalEstimatedHours; }

    public Double getTotalLoggedHours() { return totalLoggedHours; }
    public void setTotalLoggedHours(Double totalLoggedHours) { this.totalLoggedHours = totalLoggedHours; }

    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

    public String getOverallStatus() { return overallStatus; }
    public void setOverallStatus(String overallStatus) { this.overallStatus = overallStatus; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getProjectedCompletionDate() { return projectedCompletionDate; }
    public void setProjectedCompletionDate(LocalDate projectedCompletionDate) { this.projectedCompletionDate = projectedCompletionDate; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public Double getEffortTotalHours() { return effortTotalHours; }
    public void setEffortTotalHours(Double effortTotalHours) { this.effortTotalHours = effortTotalHours; }

    public Double getEstimatedDurationWeeks() { return estimatedDurationWeeks; }
    public void setEstimatedDurationWeeks(Double estimatedDurationWeeks) { this.estimatedDurationWeeks = estimatedDurationWeeks; }

    public String getEffortAssumptions() { return effortAssumptions; }
    public void setEffortAssumptions(String effortAssumptions) { this.effortAssumptions = effortAssumptions; }

    public Boolean getNoRequirements() { return noRequirements; }
    public void setNoRequirements(Boolean noRequirements) { this.noRequirements = noRequirements; }

    public Boolean getRequirementCountFallbackUsed() { return requirementCountFallbackUsed; }
    public void setRequirementCountFallbackUsed(Boolean requirementCountFallbackUsed) { this.requirementCountFallbackUsed = requirementCountFallbackUsed; }

    public Integer getAssumedRequirementCount() { return assumedRequirementCount; }
    public void setAssumedRequirementCount(Integer assumedRequirementCount) { this.assumedRequirementCount = assumedRequirementCount; }

    public Integer getActualRequirementCount() { return actualRequirementCount; }
    public void setActualRequirementCount(Integer actualRequirementCount) { this.actualRequirementCount = actualRequirementCount; }

    public String getDomainTemplateApplied() { return domainTemplateApplied; }
    public void setDomainTemplateApplied(String domainTemplateApplied) { this.domainTemplateApplied = domainTemplateApplied; }

    public Boolean getGenericFallbackUsed() { return genericFallbackUsed; }
    public void setGenericFallbackUsed(Boolean genericFallbackUsed) { this.genericFallbackUsed = genericFallbackUsed; }

    public TaskResponse getNextActionableTask() { return nextActionableTask; }
    public void setNextActionableTask(TaskResponse nextActionableTask) { this.nextActionableTask = nextActionableTask; }

    public List<MilestoneResponse> getMilestones() { return milestones; }
    public void setMilestones(List<MilestoneResponse> milestones) { this.milestones = milestones; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}
