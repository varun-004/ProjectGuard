package com.projectguard.dto.risk;

import java.util.List;
import java.util.Map;

public class AdminRiskOverviewResponse {

    private long totalProjectsTracked;
    private long totalActiveRisks;
    private long totalCriticalWarnings;
    private long totalDelayedMilestones;
    private long totalOverdueTasks;
    private long totalNoDueDateMilestones;
    private long totalNoDueDateTasks;
    private String statusMessage;
    private Map<String, Long> risksBySeverity;
    private Map<String, Long> risksByCategory;
    private List<HighRiskProjectSummary> highRiskProjects;

    public AdminRiskOverviewResponse() {}

    public long getTotalProjectsTracked() { return totalProjectsTracked; }
    public void setTotalProjectsTracked(long totalProjectsTracked) { this.totalProjectsTracked = totalProjectsTracked; }

    public long getTotalActiveRisks() { return totalActiveRisks; }
    public void setTotalActiveRisks(long totalActiveRisks) { this.totalActiveRisks = totalActiveRisks; }

    public long getTotalCriticalWarnings() { return totalCriticalWarnings; }
    public void setTotalCriticalWarnings(long totalCriticalWarnings) { this.totalCriticalWarnings = totalCriticalWarnings; }

    public long getTotalDelayedMilestones() { return totalDelayedMilestones; }
    public void setTotalDelayedMilestones(long totalDelayedMilestones) { this.totalDelayedMilestones = totalDelayedMilestones; }

    public long getTotalOverdueTasks() { return totalOverdueTasks; }
    public void setTotalOverdueTasks(long totalOverdueTasks) { this.totalOverdueTasks = totalOverdueTasks; }

    public long getTotalNoDueDateMilestones() { return totalNoDueDateMilestones; }
    public void setTotalNoDueDateMilestones(long totalNoDueDateMilestones) { this.totalNoDueDateMilestones = totalNoDueDateMilestones; }

    public long getTotalNoDueDateTasks() { return totalNoDueDateTasks; }
    public void setTotalNoDueDateTasks(long totalNoDueDateTasks) { this.totalNoDueDateTasks = totalNoDueDateTasks; }

    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }

    public Map<String, Long> getRisksBySeverity() { return risksBySeverity; }
    public void setRisksBySeverity(Map<String, Long> risksBySeverity) { this.risksBySeverity = risksBySeverity; }

    public Map<String, Long> getRisksByCategory() { return risksByCategory; }
    public void setRisksByCategory(Map<String, Long> risksByCategory) { this.risksByCategory = risksByCategory; }

    public List<HighRiskProjectSummary> getHighRiskProjects() { return highRiskProjects; }
    public void setHighRiskProjects(List<HighRiskProjectSummary> highRiskProjects) { this.highRiskProjects = highRiskProjects; }

    public static class HighRiskProjectSummary {
        private Long projectId;
        private String projectTitle;
        private Long studentProfileId;
        private String studentName;
        private Double overallRiskScore;
        private String riskLevel;
        private Double completionPercentage;
        private int activeRisksCount;
        private int delayedMilestonesCount;
        private int overdueTasksCount;
        private int noDueDateMilestonesCount;
        private int noDueDateTasksCount;

        public HighRiskProjectSummary() {}

        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }

        public String getProjectTitle() { return projectTitle; }
        public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }

        public Long getStudentProfileId() { return studentProfileId; }
        public void setStudentProfileId(Long studentProfileId) { this.studentProfileId = studentProfileId; }

        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }

        public Double getOverallRiskScore() { return overallRiskScore; }
        public void setOverallRiskScore(Double overallRiskScore) { this.overallRiskScore = overallRiskScore; }

        public String getRiskLevel() { return riskLevel; }
        public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

        public Double getCompletionPercentage() { return completionPercentage; }
        public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

        public int getActiveRisksCount() { return activeRisksCount; }
        public void setActiveRisksCount(int activeRisksCount) { this.activeRisksCount = activeRisksCount; }

        public int getDelayedMilestonesCount() { return delayedMilestonesCount; }
        public void setDelayedMilestonesCount(int delayedMilestonesCount) { this.delayedMilestonesCount = delayedMilestonesCount; }

        public int getOverdueTasksCount() { return overdueTasksCount; }
        public void setOverdueTasksCount(int overdueTasksCount) { this.overdueTasksCount = overdueTasksCount; }

        public int getNoDueDateMilestonesCount() { return noDueDateMilestonesCount; }
        public void setNoDueDateMilestonesCount(int noDueDateMilestonesCount) { this.noDueDateMilestonesCount = noDueDateMilestonesCount; }

        public int getNoDueDateTasksCount() { return noDueDateTasksCount; }
        public void setNoDueDateTasksCount(int noDueDateTasksCount) { this.noDueDateTasksCount = noDueDateTasksCount; }
    }
}

