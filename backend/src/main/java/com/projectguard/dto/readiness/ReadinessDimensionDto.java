package com.projectguard.dto.readiness;

import java.time.LocalDateTime;

public class ReadinessDimensionDto {
    private String dimensionName;
    private String phaseSource;
    private String status; // AVAILABLE, STALE, INSUFFICIENT_DATA
    private Double score;
    private Double weight;
    private boolean stale;
    private String staleReason;
    private LocalDateTime lastUpdatedAt;
    private String summary;

    public ReadinessDimensionDto() {}

    public String getDimensionName() { return dimensionName; }
    public void setDimensionName(String dimensionName) { this.dimensionName = dimensionName; }
    public String getPhaseSource() { return phaseSource; }
    public void setPhaseSource(String phaseSource) { this.phaseSource = phaseSource; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public boolean isStale() { return stale; }
    public void setStale(boolean stale) { this.stale = stale; }
    public String getStaleReason() { return staleReason; }
    public void setStaleReason(String staleReason) { this.staleReason = staleReason; }
    public LocalDateTime getLastUpdatedAt() { return lastUpdatedAt; }
    public void setLastUpdatedAt(LocalDateTime lastUpdatedAt) { this.lastUpdatedAt = lastUpdatedAt; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
}

