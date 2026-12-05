package com.projectguard.dto.quality;

import com.projectguard.entity.enums.QualityCheckStatus;
import com.projectguard.entity.enums.VerificationMode;
import java.time.LocalDateTime;

public class QualityCheckItemDto {
    private Long id;
    private String category;
    private String title;
    private String description;
    private VerificationMode verificationMode;
    private QualityCheckStatus status;
    private String evidenceNotes;
    private String artifactReference;
    private String verifiedByUsername;
    private LocalDateTime verifiedAt;

    public QualityCheckItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public VerificationMode getVerificationMode() { return verificationMode; }
    public void setVerificationMode(VerificationMode verificationMode) { this.verificationMode = verificationMode; }
    public QualityCheckStatus getStatus() { return status; }
    public void setStatus(QualityCheckStatus status) { this.status = status; }
    public String getEvidenceNotes() { return evidenceNotes; }
    public void setEvidenceNotes(String evidenceNotes) { this.evidenceNotes = evidenceNotes; }
    public String getArtifactReference() { return artifactReference; }
    public void setArtifactReference(String artifactReference) { this.artifactReference = artifactReference; }
    public String getVerifiedByUsername() { return verifiedByUsername; }
    public void setVerifiedByUsername(String verifiedByUsername) { this.verifiedByUsername = verifiedByUsername; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}

