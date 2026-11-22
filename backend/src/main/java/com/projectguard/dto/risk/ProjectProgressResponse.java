package com.projectguard.dto.risk;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class ProjectProgressResponse {

    private Long projectId;
    private String projectTitle;
    private Double completionPercentage;
    private int totalMilestones;
    private int completedMilestones;
    private int delayedMilestones;
    private int upcomingMilestones;
    private int totalTasks;
    private int completedTasks;
    private int inProgressTasks;
    private int blockedTasks;
    private int overdueTasks;
    private Double plannedEffortHours;
    private Double actualEffortHours;
    private Double effortVarianceHours;
    private Double effortVariancePercentage;
    private Double remainingDurationWeeks;
    private Double currentRiskScore;
    private String riskLevel;
    private List<MilestoneResponse> milestones;
    private List<TimelineItemResponse> timeline;
    private Map<String, Object> metrics;

    public ProjectProgressResponse() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

    public int getTotalMilestones() { return totalMilestones; }
    public void setTotalMilestones(int totalMilestones) { this.totalMilestones = totalMilestones; }

    public int getCompletedMilestones() { return completedMilestones; }
    public void setCompletedMilestones(int completedMilestones) { this.completedMilestones = completedMilestones; }

    public int getDelayedMilestones() { return delayedMilestones; }
    public void setDelayedMilestones(int delayedMilestones) { this.delayedMilestones = delayedMilestones; }

    public int getUpcomingMilestones() { return upcomingMilestones; }
    public void setUpcomingMilestones(int upcomingMilestones) { this.upcomingMilestones = upcomingMilestones; }

    public int getTotalTasks() { return totalTasks; }
    public void setTotalTasks(int totalTasks) { this.totalTasks = totalTasks; }

    public int getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(int completedTasks) { this.completedTasks = completedTasks; }

    public int getInProgressTasks() { return inProgressTasks; }
    public void setInProgressTasks(int inProgressTasks) { this.inProgressTasks = inProgressTasks; }

    public int getBlockedTasks() { return blockedTasks; }
    public void setBlockedTasks(int blockedTasks) { this.blockedTasks = blockedTasks; }

    public int getOverdueTasks() { return overdueTasks; }
    public void setOverdueTasks(int overdueTasks) { this.overdueTasks = overdueTasks; }

    public Double getPlannedEffortHours() { return plannedEffortHours; }
    public void setPlannedEffortHours(Double plannedEffortHours) { this.plannedEffortHours = plannedEffortHours; }

    public Double getActualEffortHours() { return actualEffortHours; }
    public void setActualEffortHours(Double actualEffortHours) { this.actualEffortHours = actualEffortHours; }

    public Double getEffortVarianceHours() { return effortVarianceHours; }
    public void setEffortVarianceHours(Double effortVarianceHours) { this.effortVarianceHours = effortVarianceHours; }

    public Double getEffortVariancePercentage() { return effortVariancePercentage; }
    public void setEffortVariancePercentage(Double effortVariancePercentage) { this.effortVariancePercentage = effortVariancePercentage; }

    public Double getRemainingDurationWeeks() { return remainingDurationWeeks; }
    public void setRemainingDurationWeeks(Double remainingDurationWeeks) { this.remainingDurationWeeks = remainingDurationWeeks; }

    public Double getCurrentRiskScore() { return currentRiskScore; }
    public void setCurrentRiskScore(Double currentRiskScore) { this.currentRiskScore = currentRiskScore; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public List<MilestoneResponse> getMilestones() { return milestones; }
    public void setMilestones(List<MilestoneResponse> milestones) { this.milestones = milestones; }

    public List<TimelineItemResponse> getTimeline() { return timeline; }
    public void setTimeline(List<TimelineItemResponse> timeline) { this.timeline = timeline; }

    public Map<String, Object> getMetrics() { return metrics; }
    public void setMetrics(Map<String, Object> metrics) { this.metrics = metrics; }
}

