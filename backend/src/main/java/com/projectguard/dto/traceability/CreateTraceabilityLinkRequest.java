package com.projectguard.dto.traceability;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CreateTraceabilityLinkRequest {
    @NotBlank(message = "Source type is required (REQUIREMENT, DESIGN, IMPLEMENTATION)")
    private String sourceType;
    @NotNull(message = "Source ID is required")
    private Long sourceId;
    @NotBlank(message = "Target type is required (DESIGN, IMPLEMENTATION, TEST)")
    private String targetType;
    @NotNull(message = "Target ID is required")
    private Long targetId;
    private Boolean isVerified = false;
    private String notes;

    public CreateTraceabilityLinkRequest() {}

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public Boolean getIsVerified() { return isVerified; }
    public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

