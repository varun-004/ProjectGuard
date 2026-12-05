package com.projectguard.dto.change;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class SubmitChangeRequestDto {
    @NotNull(message = "Project ID is required")
    private Long projectId;
    private Long requirementId;
    @NotBlank(message = "Updated requirement title is required")
    private String requirementTitleAfter;
    @NotBlank(message = "Updated requirement description is required")
    private String requirementTextAfter;
    private String complexityAfter = "MEDIUM";
    private String priorityAfter = "HIGH";
    @NotBlank(message = "Change reason is required")
    private String changeReason;

    public SubmitChangeRequestDto() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }
    public String getRequirementTitleAfter() { return requirementTitleAfter; }
    public void setRequirementTitleAfter(String requirementTitleAfter) { this.requirementTitleAfter = requirementTitleAfter; }
    public String getRequirementTextAfter() { return requirementTextAfter; }
    public void setRequirementTextAfter(String requirementTextAfter) { this.requirementTextAfter = requirementTextAfter; }
    public String getComplexityAfter() { return complexityAfter; }
    public void setComplexityAfter(String complexityAfter) { this.complexityAfter = complexityAfter; }
    public String getPriorityAfter() { return priorityAfter; }
    public void setPriorityAfter(String priorityAfter) { this.priorityAfter = priorityAfter; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
}

