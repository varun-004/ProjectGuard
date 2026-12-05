package com.projectguard.dto.traceability;

import jakarta.validation.constraints.NotBlank;

public class DesignItemDto {
    private Long id;
    private Long projectId;
    private String designCode;
    @NotBlank(message = "Design component title is required")
    private String title;
    private String componentType = "ARCHITECTURE";
    private String referencePath;
    private String description;

    public DesignItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getDesignCode() { return designCode; }
    public void setDesignCode(String designCode) { this.designCode = designCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getComponentType() { return componentType; }
    public void setComponentType(String componentType) { this.componentType = componentType; }
    public String getReferencePath() { return referencePath; }
    public void setReferencePath(String referencePath) { this.referencePath = referencePath; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

