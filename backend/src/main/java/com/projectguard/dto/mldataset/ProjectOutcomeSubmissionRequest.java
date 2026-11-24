package com.projectguard.dto.mldataset;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class ProjectOutcomeSubmissionRequest {

    @NotNull(message = "Project ID is required")
    private Long projectId;

    private LocalDate actualCompletionDate;

    @DecimalMin(value = "0.1", message = "Actual effort hours must be at least 0.1")
    private Double actualEffortHours;

    @Min(value = 0, message = "Requirements achieved cannot be negative")
    private Integer requirementsAchieved;

    @Min(value = 0, message = "Features completed cannot be negative")
    private Integer featuresCompleted;

    private Integer timelineVarianceDays;

    private String technicalDifficulties;

    private String resourceLimitations;

    private String delayReasons;

    @NotBlank(message = "Final completion status is required (e.g., COMPLETED, PARTIALLY_COMPLETED, ABANDONED, FAILED)")
    private String finalCompletionStatus;

    @NotBlank(message = "Outcome evidence is required (repository link, deployment URL, documentation, or demo)")
    @Size(min = 10, message = "Evidence description or reference link must be at least 10 characters")
    private String evidence;

    private String submissionNotes;

    public ProjectOutcomeSubmissionRequest() {}

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public LocalDate getActualCompletionDate() { return actualCompletionDate; }
    public void setActualCompletionDate(LocalDate actualCompletionDate) { this.actualCompletionDate = actualCompletionDate; }

    public Double getActualEffortHours() { return actualEffortHours; }
    public void setActualEffortHours(Double actualEffortHours) { this.actualEffortHours = actualEffortHours; }

    public Integer getRequirementsAchieved() { return requirementsAchieved; }
    public void setRequirementsAchieved(Integer requirementsAchieved) { this.requirementsAchieved = requirementsAchieved; }

    public Integer getFeaturesCompleted() { return featuresCompleted; }
    public void setFeaturesCompleted(Integer featuresCompleted) { this.featuresCompleted = featuresCompleted; }

    public Integer getTimelineVarianceDays() { return timelineVarianceDays; }
    public void setTimelineVarianceDays(Integer timelineVarianceDays) { this.timelineVarianceDays = timelineVarianceDays; }

    public String getTechnicalDifficulties() { return technicalDifficulties; }
    public void setTechnicalDifficulties(String technicalDifficulties) { this.technicalDifficulties = technicalDifficulties; }

    public String getResourceLimitations() { return resourceLimitations; }
    public void setResourceLimitations(String resourceLimitations) { this.resourceLimitations = resourceLimitations; }

    public String getDelayReasons() { return delayReasons; }
    public void setDelayReasons(String delayReasons) { this.delayReasons = delayReasons; }

    public String getFinalCompletionStatus() { return finalCompletionStatus; }
    public void setFinalCompletionStatus(String finalCompletionStatus) { this.finalCompletionStatus = finalCompletionStatus; }

    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }

    public String getSubmissionNotes() { return submissionNotes; }
    public void setSubmissionNotes(String submissionNotes) { this.submissionNotes = submissionNotes; }
}

