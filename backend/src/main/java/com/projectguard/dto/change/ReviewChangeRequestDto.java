package com.projectguard.dto.change;

import jakarta.validation.constraints.NotBlank;

public class ReviewChangeRequestDto {
    @NotBlank(message = "Review decision is required (APPROVED or REJECTED)")
    private String decision;
    private String reviewComments;
    private Boolean applyToPlanning = true;

    public ReviewChangeRequestDto() {}

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public Boolean getApplyToPlanning() { return applyToPlanning; }
    public void setApplyToPlanning(Boolean applyToPlanning) { this.applyToPlanning = applyToPlanning; }
}

