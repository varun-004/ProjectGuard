package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "database_backup_records",
        indexes = {
                @Index(name = "idx_dbr_created", columnList = "created_at")
        }
)
public class DatabaseBackupRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "backup_name", nullable = false, length = 150)
    private String backupName;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "backup_type", nullable = false, length = 40)
    private String backupType = "SNAPSHOT_MANIFEST";

    @Column(name = "status", nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "record_counts_json", columnDefinition = "LONGTEXT")
    private String recordCountsJson;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes = 0L;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public DatabaseBackupRecord() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBackupName() { return backupName; }
    public void setBackupName(String backupName) { this.backupName = backupName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getBackupType() { return backupType; }
    public void setBackupType(String backupType) { this.backupType = backupType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRecordCountsJson() { return recordCountsJson; }
    public void setRecordCountsJson(String recordCountsJson) { this.recordCountsJson = recordCountsJson; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

