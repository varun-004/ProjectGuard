package com.projectguard.dto.team;

import jakarta.validation.constraints.NotBlank;

public class TeamDiscussionRequest {
    @NotBlank(message = "Discussion title is required")
    private String title;
    @NotBlank(message = "Discussion content is required")
    private String content;
    private String category = "GENERAL";
    private Long taskId;

    public TeamDiscussionRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
}

