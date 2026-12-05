package com.projectguard.dto.learning;

import java.time.LocalDate;

public class GenerateLearningPathRequest {
    private Long projectId;
    private Double dailyStudyHours = 1.5;
    private LocalDate startDate;

    public GenerateLearningPathRequest() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Double getDailyStudyHours() { return dailyStudyHours; }
    public void setDailyStudyHours(Double dailyStudyHours) { this.dailyStudyHours = dailyStudyHours; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
}

