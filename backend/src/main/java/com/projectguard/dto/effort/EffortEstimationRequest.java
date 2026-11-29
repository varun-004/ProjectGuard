package com.projectguard.dto.effort;

import java.time.LocalDate;

public class EffortEstimationRequest {
    private LocalDate startDate;
    private Double weeklyHoursOverride;
    private Integer teamSizeOverride;
    private String complexityOverride;

    public EffortEstimationRequest() {}

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public Double getWeeklyHoursOverride() { return weeklyHoursOverride; }
    public void setWeeklyHoursOverride(Double weeklyHoursOverride) { this.weeklyHoursOverride = weeklyHoursOverride; }

    public Integer getTeamSizeOverride() { return teamSizeOverride; }
    public void setTeamSizeOverride(Integer teamSizeOverride) { this.teamSizeOverride = teamSizeOverride; }

    public String getComplexityOverride() { return complexityOverride; }
    public void setComplexityOverride(String complexityOverride) { this.complexityOverride = complexityOverride; }
}

