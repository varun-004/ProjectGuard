package com.projectguard.dto.effort;

public class PhaseEffortItemDto {
    private String phaseName;
    private String phaseCategory;
    private Double percentage;
    private Double estimatedHours;
    private String description;

    public PhaseEffortItemDto() {}

    public PhaseEffortItemDto(String phaseName, String phaseCategory, Double percentage, Double estimatedHours, String description) {
        this.phaseName = phaseName;
        this.phaseCategory = phaseCategory;
        this.percentage = percentage;
        this.estimatedHours = estimatedHours;
        this.description = description;
    }

    public String getPhaseName() { return phaseName; }
    public void setPhaseName(String phaseName) { this.phaseName = phaseName; }

    public String getPhaseCategory() { return phaseCategory; }
    public void setPhaseCategory(String phaseCategory) { this.phaseCategory = phaseCategory; }

    public Double getPercentage() { return percentage; }
    public void setPercentage(Double percentage) { this.percentage = percentage; }

    public Double getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(Double estimatedHours) { this.estimatedHours = estimatedHours; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

