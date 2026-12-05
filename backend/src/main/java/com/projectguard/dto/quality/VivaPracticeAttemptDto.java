package com.projectguard.dto.quality;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class VivaPracticeAttemptDto {
    private Long id;
    private Long vivaQuestionId;
    private String submittedAnswer;
    private List<String> matchedKeyPoints = new ArrayList<>();
    private List<String> missingKeyPoints = new ArrayList<>();
    private String feedbackSummary;
    private Double scorePercentage;
    private LocalDateTime attemptedAt;

    public VivaPracticeAttemptDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getVivaQuestionId() { return vivaQuestionId; }
    public void setVivaQuestionId(Long vivaQuestionId) { this.vivaQuestionId = vivaQuestionId; }
    public String getSubmittedAnswer() { return submittedAnswer; }
    public void setSubmittedAnswer(String submittedAnswer) { this.submittedAnswer = submittedAnswer; }
    public List<String> getMatchedKeyPoints() { return matchedKeyPoints; }
    public void setMatchedKeyPoints(List<String> matchedKeyPoints) { this.matchedKeyPoints = matchedKeyPoints; }
    public List<String> getMissingKeyPoints() { return missingKeyPoints; }
    public void setMissingKeyPoints(List<String> missingKeyPoints) { this.missingKeyPoints = missingKeyPoints; }
    public String getFeedbackSummary() { return feedbackSummary; }
    public void setFeedbackSummary(String feedbackSummary) { this.feedbackSummary = feedbackSummary; }
    public Double getScorePercentage() { return scorePercentage; }
    public void setScorePercentage(Double scorePercentage) { this.scorePercentage = scorePercentage; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
    public void setAttemptedAt(LocalDateTime attemptedAt) { this.attemptedAt = attemptedAt; }
}

