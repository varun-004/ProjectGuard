package com.projectguard.dto.roadmap;

import java.time.LocalDate;

public class RoadmapRecalculationResponse {
    private Long projectId;
    private Integer scheduleVarianceDays;
    private LocalDate originalCompletionDate;
    private LocalDate newProjectedCompletionDate;
    private Integer recalculatedMilestonesCount;
    private Integer overdueTasksCount;
    private Integer blockedTasksCount;
    private String recalculationNotes;

    public RoadmapRecalculationResponse() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public Integer getScheduleVarianceDays() { return scheduleVarianceDays; }
    public void setScheduleVarianceDays(Integer scheduleVarianceDays) { this.scheduleVarianceDays = scheduleVarianceDays; }

    public LocalDate getOriginalCompletionDate() { return originalCompletionDate; }
    public void setOriginalCompletionDate(LocalDate originalCompletionDate) { this.originalCompletionDate = originalCompletionDate; }

    public LocalDate getNewProjectedCompletionDate() { return newProjectedCompletionDate; }
    public void setNewProjectedCompletionDate(LocalDate newProjectedCompletionDate) { this.newProjectedCompletionDate = newProjectedCompletionDate; }

    public Integer getRecalculatedMilestonesCount() { return recalculatedMilestonesCount; }
    public void setRecalculatedMilestonesCount(Integer recalculatedMilestonesCount) { this.recalculatedMilestonesCount = recalculatedMilestonesCount; }

    public Integer getOverdueTasksCount() { return overdueTasksCount; }
    public void setOverdueTasksCount(Integer overdueTasksCount) { this.overdueTasksCount = overdueTasksCount; }

    public Integer getBlockedTasksCount() { return blockedTasksCount; }
    public void setBlockedTasksCount(Integer blockedTasksCount) { this.blockedTasksCount = blockedTasksCount; }

    public String getRecalculationNotes() { return recalculationNotes; }
    public void setRecalculationNotes(String recalculationNotes) { this.recalculationNotes = recalculationNotes; }
}

