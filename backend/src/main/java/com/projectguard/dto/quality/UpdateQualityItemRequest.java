package com.projectguard.dto.quality;

import com.projectguard.entity.enums.QualityCheckStatus;

public class UpdateQualityItemRequest {
    private QualityCheckStatus status;
    private String evidenceNotes;
    private String artifactReference;

    public UpdateQualityItemRequest() {}

    public QualityCheckStatus getStatus() { return status; }
    public void setStatus(QualityCheckStatus status) { this.status = status; }
    public String getEvidenceNotes() { return evidenceNotes; }
    public void setEvidenceNotes(String evidenceNotes) { this.evidenceNotes = evidenceNotes; }
    public String getArtifactReference() { return artifactReference; }
    public void setArtifactReference(String artifactReference) { this.artifactReference = artifactReference; }
}

