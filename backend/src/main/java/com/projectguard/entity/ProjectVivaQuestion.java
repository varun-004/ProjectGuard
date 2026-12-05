package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_viva_questions",
        indexes = {
                @Index(name = "idx_pvq_prep", columnList = "defense_prep_id")
        }
)
public class ProjectVivaQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "defense_prep_id", nullable = false)
    private ProjectDefensePrep defensePrep;

    @Column(name = "category", nullable = false, length = 40)
    private String category;

    @Column(name = "difficulty", nullable = false, length = 20)
    private String difficulty = "INTERMEDIATE";

    @Column(name = "question", nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "suggested_answer", nullable = false, columnDefinition = "TEXT")
    private String suggestedAnswer;

    @Column(name = "student_practice_notes", columnDefinition = "TEXT")
    private String studentPracticeNotes;

    @Column(name = "is_mastered", nullable = false)
    private Boolean isMastered = false;

    // Phase 23 enhancements
    @Column(name = "key_points_json", columnDefinition = "TEXT")
    private String keyPointsJson;

    @Column(name = "related_component", length = 150)
    private String relatedComponent;

    @Column(name = "source_of_information", length = 255)
    private String sourceOfInformation;

    @Column(name = "generation_source", length = 40)
    private String generationSource = "RULE_BASED";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectVivaQuestion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProjectDefensePrep getDefensePrep() { return defensePrep; }
    public void setDefensePrep(ProjectDefensePrep defensePrep) { this.defensePrep = defensePrep; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getSuggestedAnswer() { return suggestedAnswer; }
    public void setSuggestedAnswer(String suggestedAnswer) { this.suggestedAnswer = suggestedAnswer; }
    public String getStudentPracticeNotes() { return studentPracticeNotes; }
    public void setStudentPracticeNotes(String studentPracticeNotes) { this.studentPracticeNotes = studentPracticeNotes; }
    public Boolean getIsMastered() { return isMastered; }
    public void setIsMastered(Boolean isMastered) { this.isMastered = isMastered; }
    public String getKeyPointsJson() { return keyPointsJson; }
    public void setKeyPointsJson(String keyPointsJson) { this.keyPointsJson = keyPointsJson; }
    public String getRelatedComponent() { return relatedComponent; }
    public void setRelatedComponent(String relatedComponent) { this.relatedComponent = relatedComponent; }
    public String getSourceOfInformation() { return sourceOfInformation; }
    public void setSourceOfInformation(String sourceOfInformation) { this.sourceOfInformation = sourceOfInformation; }
    public String getGenerationSource() { return generationSource; }
    public void setGenerationSource(String generationSource) { this.generationSource = generationSource; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
