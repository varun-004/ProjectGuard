package com.projectguard.dto.traceability;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class TestItemDto {
    private Long id;
    private Long projectId;
    private String testCode;
    @NotBlank(message = "Test case title is required")
    private String title;
    private String testType = "INTEGRATION";
    @NotBlank(message = "Test reference is required")
    private String testReference;
    private String executionStatus = "NOT_RUN";
    private LocalDateTime lastVerifiedAt;

    public TestItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTestType() { return testType; }
    public void setTestType(String testType) { this.testType = testType; }
    public String getTestReference() { return testReference; }
    public void setTestReference(String testReference) { this.testReference = testReference; }
    public String getExecutionStatus() { return executionStatus; }
    public void setExecutionStatus(String executionStatus) { this.executionStatus = executionStatus; }
    public LocalDateTime getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(LocalDateTime lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }
}

