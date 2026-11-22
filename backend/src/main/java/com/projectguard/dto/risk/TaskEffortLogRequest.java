package com.projectguard.dto.risk;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class TaskEffortLogRequest {

    @NotNull(message = "Hours spent is required")
    @DecimalMin(value = "0.1", message = "Hours spent must be at least 0.1")
    private Double hoursSpent;

    @NotNull(message = "Log date is required")
    private LocalDate logDate;

    private String description;

    public TaskEffortLogRequest() {}

    public Double getHoursSpent() { return hoursSpent; }
    public void setHoursSpent(Double hoursSpent) { this.hoursSpent = hoursSpent; }

    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

