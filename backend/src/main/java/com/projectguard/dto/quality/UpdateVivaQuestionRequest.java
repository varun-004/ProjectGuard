package com.projectguard.dto.quality;

public class UpdateVivaQuestionRequest {
    private String studentPracticeNotes;
    private Boolean isMastered;

    public UpdateVivaQuestionRequest() {}

    public String getStudentPracticeNotes() { return studentPracticeNotes; }
    public void setStudentPracticeNotes(String studentPracticeNotes) { this.studentPracticeNotes = studentPracticeNotes; }
    public Boolean getIsMastered() { return isMastered; }
    public void setIsMastered(Boolean isMastered) { this.isMastered = isMastered; }
}

