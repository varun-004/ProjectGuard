package com.projectguard.dto.quality;

import jakarta.validation.constraints.DecimalMin;
import java.time.LocalDateTime;

public class QualityScoringConfigDto {
    private Long id;
    private String configName;
    @DecimalMin("0.0")
    private Double reqCoverageWeight = 20.0;
    @DecimalMin("0.0")
    private Double testingWeight = 20.0;
    @DecimalMin("0.0")
    private Double documentationWeight = 15.0;
    @DecimalMin("0.0")
    private Double architectureWeight = 20.0;
    @DecimalMin("0.0")
    private Double securityWeight = 15.0;
    @DecimalMin("0.0")
    private Double codeQualityWeight = 10.0;
    private String updatedByUsername;
    private LocalDateTime updatedAt;

    public QualityScoringConfigDto() {}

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
    public String getUpdatedByUsername() { return updatedByUsername; }
    public void setUpdatedByUsername(String updatedByUsername) { this.updatedByUsername = updatedByUsername; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

