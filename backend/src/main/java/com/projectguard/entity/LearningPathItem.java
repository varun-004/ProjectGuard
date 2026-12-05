package com.projectguard.entity;

import com.projectguard.entity.enums.LearningItemStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "learning_path_items",
        indexes = {
                @Index(name = "idx_lpi_path", columnList = "learning_path_id"),
                @Index(name = "idx_lpi_status", columnList = "status")
        }
)
public class LearningPathItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learning_path_id", nullable = false)
    private LearningPath learningPath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(name = "skill_name", length = 120)
    private String skillName;

    @Column(name = "topic_title", nullable = false, length = 200)
    private String topicTitle;

    @Column(name = "category", nullable = false, length = 40)
    private String category = "SKILL_GAP";

    @Column(name = "priority", nullable = false, length = 20)
    private String priority = "MEDIUM";

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "recommended_resources_json", columnDefinition = "LONGTEXT")
    private String recommendedResourcesJson;

    @Column(name = "milestone_objective", columnDefinition = "TEXT")
    private String milestoneObjective;

    @Column(name = "estimated_hours", nullable = false)
    private Double estimatedHours = 4.0;

    @Column(name = "scheduled_start_date")
    private LocalDate scheduledStartDate;

    @Column(name = "scheduled_due_date")
    private LocalDate scheduledDueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private LearningItemStatus status = LearningItemStatus.NOT_STARTED;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "post_learning_assessment_score")
    private Double postLearningAssessmentScore;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex = 1;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public LearningPathItem() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LearningPath getLearningPath() { return learningPath; }
    public void setLearningPath(LearningPath learningPath) { this.learningPath = learningPath; }
    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }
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
    public String getRecommendedResourcesJson() { return recommendedResourcesJson; }
    public void setRecommendedResourcesJson(String recommendedResourcesJson) { this.recommendedResourcesJson = recommendedResourcesJson; }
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
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

