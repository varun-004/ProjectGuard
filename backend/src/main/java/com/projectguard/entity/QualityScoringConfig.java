package com.projectguard.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "quality_scoring_configs")
public class QualityScoringConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_name", nullable = false, unique = true, length = 100)
    private String configName;

    @Column(name = "req_coverage_weight", nullable = false)
    private Double reqCoverageWeight = 20.0;

    @Column(name = "testing_weight", nullable = false)
    private Double testingWeight = 20.0;

    @Column(name = "documentation_weight", nullable = false)
    private Double documentationWeight = 15.0;

    @Column(name = "architecture_weight", nullable = false)
    private Double architectureWeight = 20.0;

    @Column(name = "security_weight", nullable = false)
    private Double securityWeight = 15.0;

    @Column(name = "code_quality_weight", nullable = false)
    private Double codeQualityWeight = 10.0;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "updated_by_username", length = 100)
    private String updatedByUsername;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public QualityScoringConfig() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }
    public Double getReqCoverageWeight() { return reqCoverageWeight; }
    public void setReqCoverageWeight(Double reqCoverageWeight) { this.reqCoverageWeight = reqCoverageWeight; }
    public Double getTestingWeight() { return testingWeight; }
    public void setTestingWeight(Double testingWeight) { this.testingWeight = testingWeight; }
    public Double getDocumentationWeight() { return documentationWeight; }
    public void setDocumentationWeight(Double documentationWeight) { this.documentationWeight = documentationWeight; }
    public Double getArchitectureWeight() { return architectureWeight; }
    public void setArchitectureWeight(Double architectureWeight) { this.architectureWeight = architectureWeight; }
    public Double getSecurityWeight() { return securityWeight; }
    public void setSecurityWeight(Double securityWeight) { this.securityWeight = securityWeight; }
    public Double getCodeQualityWeight() { return codeQualityWeight; }
    public void setCodeQualityWeight(Double codeQualityWeight) { this.codeQualityWeight = codeQualityWeight; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public String getUpdatedByUsername() { return updatedByUsername; }
    public void setUpdatedByUsername(String updatedByUsername) { this.updatedByUsername = updatedByUsername; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

