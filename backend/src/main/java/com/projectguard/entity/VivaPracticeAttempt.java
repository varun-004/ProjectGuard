package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "viva_practice_attempts",
        indexes = {
                @Index(name = "idx_vpa_q", columnList = "viva_question_id"),
                @Index(name = "idx_vpa_stu", columnList = "student_profile_id")
        }
)
public class VivaPracticeAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "viva_question_id", nullable = false)
    private ProjectVivaQuestion vivaQuestion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "submitted_answer", nullable = false, columnDefinition = "TEXT")
    private String submittedAnswer;

    @Column(name = "matched_key_points_json", columnDefinition = "TEXT")
    private String matchedKeyPointsJson;

    @Column(name = "missing_key_points_json", columnDefinition = "TEXT")
    private String missingKeyPointsJson;

    @Column(name = "feedback_summary", columnDefinition = "TEXT")
    private String feedbackSummary;

    @Column(name = "score_percentage", nullable = false)
    private Double scorePercentage = 0.0;

    @CreationTimestamp
    @Column(name = "attempted_at", nullable = false, updatable = false)
    private LocalDateTime attemptedAt;

    public VivaPracticeAttempt() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProjectVivaQuestion getVivaQuestion() { return vivaQuestion; }
    public void setVivaQuestion(ProjectVivaQuestion vivaQuestion) { this.vivaQuestion = vivaQuestion; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public String getSubmittedAnswer() { return submittedAnswer; }
    public void setSubmittedAnswer(String submittedAnswer) { this.submittedAnswer = submittedAnswer; }
    public String getMatchedKeyPointsJson() { return matchedKeyPointsJson; }
    public void setMatchedKeyPointsJson(String matchedKeyPointsJson) { this.matchedKeyPointsJson = matchedKeyPointsJson; }
    public String getMissingKeyPointsJson() { return missingKeyPointsJson; }
    public void setMissingKeyPointsJson(String missingKeyPointsJson) { this.missingKeyPointsJson = missingKeyPointsJson; }
    public String getFeedbackSummary() { return feedbackSummary; }
    public void setFeedbackSummary(String feedbackSummary) { this.feedbackSummary = feedbackSummary; }
    public Double getScorePercentage() { return scorePercentage; }
    public void setScorePercentage(Double scorePercentage) { this.scorePercentage = scorePercentage; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
}

