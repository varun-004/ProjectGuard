package com.projectguard.dto.readiness;

import java.util.ArrayList;
import java.util.List;

public class ReadinessComparisonDto {
    private ProjectReadinessReportDto currentReport;
    private ProjectReadinessReportDto previousReport;
    private Double overallScoreDelta;
    private List<String> dimensionChanges = new ArrayList<>();

    public ReadinessComparisonDto() {}

    public ProjectReadinessReportDto getCurrentReport() { return currentReport; }
    public void setCurrentReport(ProjectReadinessReportDto currentReport) { this.currentReport = currentReport; }
    public ProjectReadinessReportDto getPreviousReport() { return previousReport; }
    public void setPreviousReport(ProjectReadinessReportDto previousReport) { this.previousReport = previousReport; }
    public Double getOverallScoreDelta() { return overallScoreDelta; }
    public void setOverallScoreDelta(Double overallScoreDelta) { this.overallScoreDelta = overallScoreDelta; }
    public List<String> getDimensionChanges() { return dimensionChanges; }
    public void setDimensionChanges(List<String> dimensionChanges) { this.dimensionChanges = dimensionChanges; }
}

