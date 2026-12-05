package com.projectguard.dto.change;

import java.time.LocalDateTime;

public class RequirementVersionHistoryDto {
    private Long id;
    private Long changeRequestId;
    private Long requirementId;
    private Integer versionNumber;
    private String requirementTitle;
    private String requirementText;
    private String actionType;
    private String actorUsername;
    private String actorRole;
    private String notes;
    private LocalDateTime createdAt;

    public RequirementVersionHistoryDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getChangeRequestId() { return changeRequestId; }
    public void setChangeRequestId(Long changeRequestId) { this.changeRequestId = changeRequestId; }
    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getRequirementTitle() { return requirementTitle; }
    public void setRequirementTitle(String requirementTitle) { this.requirementTitle = requirementTitle; }
    public String getRequirementText() { return requirementText; }
    public void setRequirementText(String requirementText) { this.requirementText = requirementText; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getActorUsername() { return actorUsername; }
    public void setActorUsername(String actorUsername) { this.actorUsername = actorUsername; }
    public String getActorRole() { return actorRole; }
    public void setActorRole(String actorRole) { this.actorRole = actorRole; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

