package com.projectguard.dto.learning;

import com.projectguard.entity.enums.LearningItemStatus;

public class UpdateLearningItemRequest {
    private LearningItemStatus status;
    private Double postLearningAssessmentScore;

    public UpdateLearningItemRequest() {}

    public LearningItemStatus getStatus() { return status; }
    public void setStatus(LearningItemStatus status) { this.status = status; }
    public Double getPostLearningAssessmentScore() { return postLearningAssessmentScore; }
    public void setPostLearningAssessmentScore(Double postLearningAssessmentScore) { this.postLearningAssessmentScore = postLearningAssessmentScore; }
}

