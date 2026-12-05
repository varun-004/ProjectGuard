package com.projectguard.dto.quality;

import java.util.ArrayList;
import java.util.List;

public class VivaQuestionDto {
    private Long id;
    private String category;
    private String difficulty;
    private String question;
    private String suggestedAnswer;
    private String studentPracticeNotes;
    private Boolean isMastered;
    // Phase 23 enhancements
    private List<String> keyPoints = new ArrayList<>();
    private String relatedComponent;
    private String sourceOfInformation;
    private String generationSource;
    private List<VivaPracticeAttemptDto> practiceHistory = new ArrayList<>();

    public VivaQuestionDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public List<String> getKeyPoints() { return keyPoints; }
    public void setKeyPoints(List<String> keyPoints) { this.keyPoints = keyPoints; }
    public String getRelatedComponent() { return relatedComponent; }
    public void setRelatedComponent(String relatedComponent) { this.relatedComponent = relatedComponent; }
    public String getSourceOfInformation() { return sourceOfInformation; }
    public void setSourceOfInformation(String sourceOfInformation) { this.sourceOfInformation = sourceOfInformation; }
    public String getGenerationSource() { return generationSource; }
    public void setGenerationSource(String generationSource) { this.generationSource = generationSource; }
    public List<VivaPracticeAttemptDto> getPracticeHistory() { return practiceHistory; }
    public void setPracticeHistory(List<VivaPracticeAttemptDto> practiceHistory) { this.practiceHistory = practiceHistory; }
}
