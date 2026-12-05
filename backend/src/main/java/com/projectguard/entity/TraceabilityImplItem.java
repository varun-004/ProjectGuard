package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "traceability_impl_items",
        indexes = {
                @Index(name = "idx_tii_proj_stu", columnList = "project_id,student_profile_id")
        }
)
public class TraceabilityImplItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "impl_code", nullable = false, length = 40)
    private String implCode;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "artifact_type", nullable = false, length = 50)
    private String artifactType = "CLASS";

    @Column(name = "file_or_class_ref", nullable = false, length = 255)
    private String fileOrClassRef;

    @Column(name = "module_name", length = 100)
    private String moduleName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public TraceabilityImplItem() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public void setStudentProfile(StudentProfile studentProfile) { this.studentProfile = studentProfile; }
    public String getImplCode() { return implCode; }
    public void setImplCode(String implCode) { this.implCode = implCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getArtifactType() { return artifactType; }
    public void setArtifactType(String artifactType) { this.artifactType = artifactType; }
    public String getFileOrClassRef() { return fileOrClassRef; }
    public void setFileOrClassRef(String fileOrClassRef) { this.fileOrClassRef = fileOrClassRef; }
    public String getModuleName() { return moduleName; }
    public void setModuleName(String moduleName) { this.moduleName = moduleName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

