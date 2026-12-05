package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "project_defense_preps",
        indexes = {
                @Index(name = "idx_pdp_project", columnList = "project_id"),
                @Index(name = "idx_pdp_student", columnList = "student_profile_id")
        }
)
public class ProjectDefensePrep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "report_sections_json", columnDefinition = "LONGTEXT")
    private String reportSectionsJson;

    @Column(name = "slide_deck_outline_json", columnDefinition = "LONGTEXT")
    private String slideDeckOutlineJson;

    @Column(name = "completed_sections_json", columnDefinition = "TEXT")
    private String completedSectionsJson;

    @Column(name = "preparation_progress_percentage", nullable = false)
    private Double preparationProgressPercentage = 0.0;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @OneToMany(mappedBy = "defensePrep", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectVivaQuestion> vivaQuestions = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProjectDefensePrep() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public String getReportSectionsJson() { return reportSectionsJson; }
    public void setReportSectionsJson(String reportSectionsJson) { this.reportSectionsJson = reportSectionsJson; }
    public String getSlideDeckOutlineJson() { return slideDeckOutlineJson; }
    public void setSlideDeckOutlineJson(String slideDeckOutlineJson) { this.slideDeckOutlineJson = slideDeckOutlineJson; }
    public String getCompletedSectionsJson() { return completedSectionsJson; }
    public void setCompletedSectionsJson(String completedSectionsJson) { this.completedSectionsJson = completedSectionsJson; }
    public Double getPreparationProgressPercentage() { return preparationProgressPercentage; }
    public void setPreparationProgressPercentage(Double preparationProgressPercentage) { this.preparationProgressPercentage = preparationProgressPercentage; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public List<ProjectVivaQuestion> getVivaQuestions() { return vivaQuestions; }
    public void setVivaQuestions(List<ProjectVivaQuestion> vivaQuestions) { this.vivaQuestions = vivaQuestions; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

