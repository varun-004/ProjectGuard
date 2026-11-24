package com.projectguard.dto.mldataset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class OutcomeVerificationRequest {

    /**
     * Whether the outcome submission is approved/validated or rejected.
     */
    @NotNull(message = "Approved decision is required (true to validate, false to reject)")
    private Boolean approved;

    /**
     * Verified outcome class: FEASIBLE or NOT_FEASIBLE.
     * Required when approved is true.
     */
    private String outcome;

    /**
     * Required when approved is false.
     */
    private String rejectionReason;

    /**
     * Auditor verification evidence and notes.
     */
    @NotBlank(message = "Verification evaluation evidence is required")
    @Size(min = 10, message = "Verification evaluation evidence must be at least 10 characters")
    private String labelEvidence;

    private String verificationNotes;

    /**
     * Required if overriding an already verified outcome.
     */
    private Boolean allowCorrection;

    public OutcomeVerificationRequest() {}

    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean approved) { this.approved = approved; }

    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getLabelEvidence() { return labelEvidence; }
    public void setLabelEvidence(String labelEvidence) { this.labelEvidence = labelEvidence; }

    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }

    public Boolean getAllowCorrection() { return allowCorrection; }
    public void setAllowCorrection(Boolean allowCorrection) { this.allowCorrection = allowCorrection; }
}

