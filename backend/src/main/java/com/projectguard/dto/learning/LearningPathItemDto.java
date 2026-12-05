package com.projectguard.dto.learning;

import com.projectguard.entity.enums.LearningItemStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LearningPathItemDto {
    private Long id;
    private Long skillId;
    private String skillName;
    private String topicTitle;
    private String category;
    private String priority;
    private String reason;
    private List<String> recommendedResources = new ArrayList<>();
    private String milestoneObjective;
    private Double estimatedHours;
    private LocalDate scheduledStartDate;
    private LocalDate scheduledDueDate;
    private LearningItemStatus status;
    private LocalDateTime completedAt;
    private Double postLearningAssessmentScore;
    private Integer orderIndex;

    public LearningPathItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSkillId() { return skillId; }
    public void setSkillId(Long skillId) { this.skillId = skillId; }
    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
    public String getTopicTitle() { return topicTitle; }
    public void setTopicTitle(String topicTitle) { this.topicTitle = topicTitle; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public List<String> getRecommendedResources() { return recommendedResources; }
    public void setRecommendedResources(List<String> recommendedResources) { this.recommendedResources = recommendedResources; }
    public String getMilestoneObjective() { return milestoneObjective; }
    public void setMilestoneObjective(String milestoneObjective) { this.milestoneObjective = milestoneObjective; }
    public Double getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(Double estimatedHours) { this.estimatedHours = estimatedHours; }
    public LocalDate getScheduledStartDate() { return scheduledStartDate; }
    public void setScheduledStartDate(LocalDate scheduledStartDate) { this.scheduledStartDate = scheduledStartDate; }
    public LocalDate getScheduledDueDate() { return scheduledDueDate; }
    public void setScheduledDueDate(LocalDate scheduledDueDate) { this.scheduledDueDate = scheduledDueDate; }
    public LearningItemStatus getStatus() { return status; }
    public void setStatus(LearningItemStatus status) { this.status = status; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public Double getPostLearningAssessmentScore() { return postLearningAssessmentScore; }
    public void setPostLearningAssessmentScore(Double postLearningAssessmentScore) { this.postLearningAssessmentScore = postLearningAssessmentScore; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
}

