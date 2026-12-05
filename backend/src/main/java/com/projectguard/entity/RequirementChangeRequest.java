package com.projectguard.entity;

import com.projectguard.entity.enums.ChangeRequestStatus;
import com.projectguard.entity.enums.ImpactLevel;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "requirement_change_requests",
        indexes = {
                @Index(name = "idx_rcr_project", columnList = "project_id"),
                @Index(name = "idx_rcr_student", columnList = "student_profile_id"),
                @Index(name = "idx_rcr_status", columnList = "status")
        }
)
public class RequirementChangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requirement_id")
    private ProjectRequirement requirement;

    @Column(name = "change_code", nullable = false, unique = true, length = 40)
    private String changeCode;

    @Column(name = "requirement_title_before", length = 200)
    private String requirementTitleBefore;

    @Column(name = "requirement_text_before", columnDefinition = "TEXT")
    private String requirementTextBefore;

    @Column(name = "complexity_before", length = 30)
    private String complexityBefore;

    @Column(name = "priority_before", length = 20)
    private String priorityBefore;

    @Column(name = "requirement_title_after", nullable = false, length = 200)
    private String requirementTitleAfter;

    @Column(name = "requirement_text_after", nullable = false, columnDefinition = "TEXT")
    private String requirementTextAfter;

    @Column(name = "complexity_after", nullable = false, length = 30)
    private String complexityAfter = "MEDIUM";

    @Column(name = "priority_after", nullable = false, length = 20)
    private String priorityAfter = "MEDIUM";

    @Column(name = "change_reason", nullable = false, columnDefinition = "TEXT")
    private String changeReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ChangeRequestStatus status = ChangeRequestStatus.PENDING_REVIEW;

    @Enumerated(EnumType.STRING)
    @Column(name = "impact_level", nullable = false, length = 20)
    private ImpactLevel impactLevel = ImpactLevel.MEDIUM;

    @Column(name = "additional_effort_hours", nullable = false)
    private Double additionalEffortHours = 0.0;

    @Column(name = "timeline_impact_days", nullable = false)
    private Integer timelineImpactDays = 0;

    @Column(name = "timeline_impact_weeks", nullable = false)
    private Double timelineImpactWeeks = 0.0;

    @Column(name = "complexity_delta_score", nullable = false)
    private Double complexityDeltaScore = 0.0;

    @Column(name = "tech_compatibility_impact", columnDefinition = "TEXT")
    private String techCompatibilityImpact;

    @Column(name = "architecture_impact_summary", columnDefinition = "TEXT")
    private String architectureImpactSummary;

    @Column(name = "implementation_impact_summary", columnDefinition = "TEXT")
    private String implementationImpactSummary;

    @Column(name = "additional_skills_json", columnDefinition = "TEXT")
    private String additionalSkillsJson;

    @Column(name = "affected_components_json", columnDefinition = "TEXT")
    private String affectedComponentsJson;

    @Column(name = "affected_milestones_json", columnDefinition = "TEXT")
    private String affectedMilestonesJson;

    @Column(name = "affected_tasks_json", columnDefinition = "TEXT")
    private String affectedTasksJson;

    @Column(name = "new_technical_risks_json", columnDefinition = "TEXT")
    private String newTechnicalRisksJson;

    @Column(name = "recommended_mitigations_json", columnDefinition = "TEXT")
    private String recommendedMitigationsJson;

    @Column(name = "assumptions_explanation", columnDefinition = "TEXT")
    private String assumptionsExplanation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_user_id")
    private User requestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "review_comments", columnDefinition = "TEXT")
    private String reviewComments;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "applied_to_planning", nullable = false)
    private Boolean appliedToPlanning = false;

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public RequirementChangeRequest() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public ProjectRequirement getRequirement() { return requirement; }
    public void setRequirement(ProjectRequirement requirement) { this.requirement = requirement; }
    public String getChangeCode() { return changeCode; }
    public void setChangeCode(String changeCode) { this.changeCode = changeCode; }
    public String getRequirementTitleBefore() { return requirementTitleBefore; }
    public void setRequirementTitleBefore(String requirementTitleBefore) { this.requirementTitleBefore = requirementTitleBefore; }
    public String getRequirementTextBefore() { return requirementTextBefore; }
    public void setRequirementTextBefore(String requirementTextBefore) { this.requirementTextBefore = requirementTextBefore; }
    public String getComplexityBefore() { return complexityBefore; }
    public void setComplexityBefore(String complexityBefore) { this.complexityBefore = complexityBefore; }
    public String getPriorityBefore() { return priorityBefore; }
    public void setPriorityBefore(String priorityBefore) { this.priorityBefore = priorityBefore; }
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
    public ChangeRequestStatus getStatus() { return status; }
    public void setStatus(ChangeRequestStatus status) { this.status = status; }
    public ImpactLevel getImpactLevel() { return impactLevel; }
    public void setImpactLevel(ImpactLevel impactLevel) { this.impactLevel = impactLevel; }
    public Double getAdditionalEffortHours() { return additionalEffortHours; }
    public void setAdditionalEffortHours(Double additionalEffortHours) { this.additionalEffortHours = additionalEffortHours; }
    public Integer getTimelineImpactDays() { return timelineImpactDays; }
    public void setTimelineImpactDays(Integer timelineImpactDays) { this.timelineImpactDays = timelineImpactDays; }
    public Double getTimelineImpactWeeks() { return timelineImpactWeeks; }
    public void setTimelineImpactWeeks(Double timelineImpactWeeks) { this.timelineImpactWeeks = timelineImpactWeeks; }
    public Double getComplexityDeltaScore() { return complexityDeltaScore; }
    public void setComplexityDeltaScore(Double complexityDeltaScore) { this.complexityDeltaScore = complexityDeltaScore; }
    public String getTechCompatibilityImpact() { return techCompatibilityImpact; }
    public void setTechCompatibilityImpact(String techCompatibilityImpact) { this.techCompatibilityImpact = techCompatibilityImpact; }
    public String getArchitectureImpactSummary() { return architectureImpactSummary; }
    public void setArchitectureImpactSummary(String architectureImpactSummary) { this.architectureImpactSummary = architectureImpactSummary; }
    public String getImplementationImpactSummary() { return implementationImpactSummary; }
    public void setImplementationImpactSummary(String implementationImpactSummary) { this.implementationImpactSummary = implementationImpactSummary; }
    public String getAdditionalSkillsJson() { return additionalSkillsJson; }
    public void setAdditionalSkillsJson(String additionalSkillsJson) { this.additionalSkillsJson = additionalSkillsJson; }
    public String getAffectedComponentsJson() { return affectedComponentsJson; }
    public void setAffectedComponentsJson(String affectedComponentsJson) { this.affectedComponentsJson = affectedComponentsJson; }
    public String getAffectedMilestonesJson() { return affectedMilestonesJson; }
    public void setAffectedMilestonesJson(String affectedMilestonesJson) { this.affectedMilestonesJson = affectedMilestonesJson; }
    public String getAffectedTasksJson() { return affectedTasksJson; }
    public void setAffectedTasksJson(String affectedTasksJson) { this.affectedTasksJson = affectedTasksJson; }
    public String getNewTechnicalRisksJson() { return newTechnicalRisksJson; }
    public void setNewTechnicalRisksJson(String newTechnicalRisksJson) { this.newTechnicalRisksJson = newTechnicalRisksJson; }
    public String getRecommendedMitigationsJson() { return recommendedMitigationsJson; }
    public void setRecommendedMitigationsJson(String recommendedMitigationsJson) { this.recommendedMitigationsJson = recommendedMitigationsJson; }
    public String getAssumptionsExplanation() { return assumptionsExplanation; }
    public void setAssumptionsExplanation(String assumptionsExplanation) { this.assumptionsExplanation = assumptionsExplanation; }
    public User getRequestedBy() { return requestedBy; }
    public void setRequestedBy(User requestedBy) { this.requestedBy = requestedBy; }
    public User getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(User reviewedBy) { this.reviewedBy = reviewedBy; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public Boolean getAppliedToPlanning() { return appliedToPlanning; }
    public void setAppliedToPlanning(Boolean appliedToPlanning) { this.appliedToPlanning = appliedToPlanning; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

