package com.projectguard.entity;

import com.projectguard.entity.enums.TechValidationStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "project_tech_validations",
        indexes = {
                @Index(name = "idx_tech_val_project", columnList = "project_id"),
                @Index(name = "idx_tech_val_student", columnList = "student_profile_id"),
                @Index(name = "idx_tech_val_status", columnList = "status")
        }
)
public class ProjectTechValidation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "overall_score", nullable = false)
    private Double overallScore = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TechValidationStatus status = TechValidationStatus.VALIDATED;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Column(name = "architectural_coverage", columnDefinition = "TEXT")
    private String architecturalCoverage;

    @Column(name = "validation_details_json", columnDefinition = "LONGTEXT")
    private String validationDetailsJson;

    @Column(name = "recommendations_json", columnDefinition = "LONGTEXT")
    private String recommendationsJson;

    @Column(name = "validated_at", nullable = false)
    private LocalDateTime validatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectTechValidation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }

    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }

    public Double getOverallScore() { return overallScore; }
    public void setOverallScore(Double overallScore) { this.overallScore = overallScore; }

    public TechValidationStatus getStatus() { return status; }
    public void setStatus(TechValidationStatus status) { this.status = status; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getArchitecturalCoverage() { return architecturalCoverage; }
    public void setArchitecturalCoverage(String architecturalCoverage) { this.architecturalCoverage = architecturalCoverage; }

    public String getValidationDetailsJson() { return validationDetailsJson; }
    public void setValidationDetailsJson(String validationDetailsJson) { this.validationDetailsJson = validationDetailsJson; }

    public String getRecommendationsJson() { return recommendationsJson; }
    public void setRecommendationsJson(String recommendationsJson) { this.recommendationsJson = recommendationsJson; }

    public LocalDateTime getValidatedAt() { return validatedAt; }
    public void setValidatedAt(LocalDateTime validatedAt) { this.validatedAt = validatedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

