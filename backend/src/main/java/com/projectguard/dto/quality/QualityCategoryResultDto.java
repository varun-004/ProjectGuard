package com.projectguard.dto.quality;

public class QualityCategoryResultDto {
    private String category;
    private Double weight;
    private Double score;
    private String evidenceMode;
    private String dataSource;
    private String statusNote;

    public QualityCategoryResultDto() {}

    public QualityCategoryResultDto(String category, Double weight, Double score, String evidenceMode, String dataSource, String statusNote) {
        this.category = category;
        this.weight = weight;
        this.score = score;
        this.evidenceMode = evidenceMode;
        this.dataSource = dataSource;
        this.statusNote = statusNote;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getEvidenceMode() { return evidenceMode; }
    public void setEvidenceMode(String evidenceMode) { this.evidenceMode = evidenceMode; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getStatusNote() { return statusNote; }
    public void setStatusNote(String statusNote) { this.statusNote = statusNote; }
}

