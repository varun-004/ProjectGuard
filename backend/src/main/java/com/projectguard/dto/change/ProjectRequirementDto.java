package com.projectguard.dto.change;

import java.time.LocalDateTime;

public class ProjectRequirementDto {
    private Long id;
    private Long projectId;
    private String reqCode;
    private String title;
    private String requirementText;
    private String category;
    private String priority;
    private String complexityLevel;
    private Integer versionNumber;
    private String status;
    private boolean studentCustomized;
    private LocalDateTime updatedAt;

    public ProjectRequirementDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getReqCode() { return reqCode; }
    public void setReqCode(String reqCode) { this.reqCode = reqCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getRequirementText() { return requirementText; }
    public void setRequirementText(String requirementText) { this.requirementText = requirementText; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getComplexityLevel() { return complexityLevel; }
    public void setComplexityLevel(String complexityLevel) { this.complexityLevel = complexityLevel; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isStudentCustomized() { return studentCustomized; }
    public void setStudentCustomized(boolean studentCustomized) { this.studentCustomized = studentCustomized; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

