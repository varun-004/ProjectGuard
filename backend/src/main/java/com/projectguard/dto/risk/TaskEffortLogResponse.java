package com.projectguard.dto.risk;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TaskEffortLogResponse {

    private Long id;
    private Long taskId;
    private String taskTitle;
    private Double hoursSpent;
    private LocalDate logDate;
    private String description;
    private Long loggedByUserId;
    private String loggedByUsername;
    private String loggedByName;
    private LocalDateTime createdAt;

    public TaskEffortLogResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }

    public Double getHoursSpent() { return hoursSpent; }
    public void setHoursSpent(Double hoursSpent) { this.hoursSpent = hoursSpent; }

    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getLoggedByUserId() { return loggedByUserId; }
    public void setLoggedByUserId(Long loggedByUserId) { this.loggedByUserId = loggedByUserId; }

    public String getLoggedByUsername() { return loggedByUsername; }
    public void setLoggedByUsername(String loggedByUsername) { this.loggedByUsername = loggedByUsername; }

    public String getLoggedByName() { return loggedByName; }
    public void setLoggedByName(String loggedByName) { this.loggedByName = loggedByName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
