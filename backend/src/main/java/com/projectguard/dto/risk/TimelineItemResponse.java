package com.projectguard.dto.risk;

import java.time.LocalDate;

public class TimelineItemResponse {

    private String type; // "MILESTONE" or "TASK"
    private Long id;
    private String title;
    private String status;
    private LocalDate startDate;
    private LocalDate dueDate;
    private Double completionPercentage;
    private boolean isOverdue;
    private boolean isBlocked;

    public TimelineItemResponse() {}

    public TimelineItemResponse(String type, Long id, String title, String status, LocalDate startDate, LocalDate dueDate, Double completionPercentage, boolean isOverdue, boolean isBlocked) {
        this.type = type;
        this.id = id;
        this.title = title;
        this.status = status;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.completionPercentage = completionPercentage;
        this.isOverdue = isOverdue;
        this.isBlocked = isBlocked;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

    public boolean isOverdue() { return isOverdue; }
    public void setOverdue(boolean overdue) { isOverdue = overdue; }

    public boolean isBlocked() { return isBlocked; }
    public void setBlocked(boolean blocked) { isBlocked = blocked; }
}

