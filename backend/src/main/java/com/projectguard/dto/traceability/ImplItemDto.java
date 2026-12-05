package com.projectguard.dto.traceability;

import jakarta.validation.constraints.NotBlank;

public class ImplItemDto {
    private Long id;
    private Long projectId;
    private String implCode;
    @NotBlank(message = "Implementation artifact title is required")
    private String title;
    private String artifactType = "CLASS";
    @NotBlank(message = "File, class, or API reference is required")
    private String fileOrClassRef;
    private String moduleName;
    private String description;

    public ImplItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getImplCode() { return implCode; }
    public void setImplCode(String implCode) { this.implCode = implCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getArtifactType() { return artifactType; }
    public void setArtifactType(String artifactType) { this.artifactType = artifactType; }
    public String getFileOrClassRef() { return fileOrClassRef; }
    public void setFileOrClassRef(String fileOrClassRef) { this.fileOrClassRef = fileOrClassRef; }
    public String getModuleName() { return moduleName; }
    public void setModuleName(String moduleName) { this.moduleName = moduleName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

