package com.projectguard.dto.traceability;

import jakarta.validation.constraints.NotBlank;

public class CreateRequirementRequest {
    private String reqCode;
    @NotBlank(message = "Requirement title is required")
    private String title;
    @NotBlank(message = "Requirement description is required")
    private String requirementText;
    private String category = "FUNCTIONAL";
    private String priority = "MEDIUM";
    private String complexityLevel = "MEDIUM";

    public CreateRequirementRequest() {}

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
}

