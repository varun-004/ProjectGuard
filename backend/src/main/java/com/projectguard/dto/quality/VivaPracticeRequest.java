package com.projectguard.dto.quality;

import jakarta.validation.constraints.NotBlank;

public class VivaPracticeRequest {
    @NotBlank(message = "Practice answer cannot be empty")
    private String submittedAnswer;

    public VivaPracticeRequest() {}

    public String getSubmittedAnswer() { return submittedAnswer; }
    public void setSubmittedAnswer(String submittedAnswer) { this.submittedAnswer = submittedAnswer; }
}

