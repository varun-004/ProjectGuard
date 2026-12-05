package com.projectguard.dto.admin;

/**
 * Aggregate statistics returned by GET /api/admin/stats.
 */
public class AdminStatsResponse {

    private long totalUsers;
    private long totalStudents;
    private long totalAdmins;
    private long totalProjects;
    private long catalogProjects;
    private long aiGeneratedProjects;
    private long approvedProjects;
    private long totalBranches;
    private long totalDomains;
    private long totalSkills;
    private long totalTechnologies;
    private long totalAssessmentAttempts;
    private long totalAssessmentResults;
    private long totalMlDatasetRecords;
    private long pendingOutcomeRecords;
    private long trainingReadyRecords;

    public AdminStatsResponse() {}

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getTotalStudents() { return totalStudents; }
    public void setTotalStudents(long totalStudents) { this.totalStudents = totalStudents; }

    public long getTotalAdmins() { return totalAdmins; }
    public void setTotalAdmins(long totalAdmins) { this.totalAdmins = totalAdmins; }

    public long getTotalProjects() { return totalProjects; }
    public void setTotalProjects(long totalProjects) { this.totalProjects = totalProjects; }

    public long getCatalogProjects() { return catalogProjects; }
    public void setCatalogProjects(long catalogProjects) { this.catalogProjects = catalogProjects; }

    public long getAiGeneratedProjects() { return aiGeneratedProjects; }
    public void setAiGeneratedProjects(long aiGeneratedProjects) { this.aiGeneratedProjects = aiGeneratedProjects; }

    public long getApprovedProjects() { return approvedProjects; }
    public void setApprovedProjects(long approvedProjects) { this.approvedProjects = approvedProjects; }

    public long getTotalBranches() { return totalBranches; }
    public void setTotalBranches(long totalBranches) { this.totalBranches = totalBranches; }

    public long getTotalDomains() { return totalDomains; }
    public void setTotalDomains(long totalDomains) { this.totalDomains = totalDomains; }

    public long getTotalSkills() { return totalSkills; }
    public void setTotalSkills(long totalSkills) { this.totalSkills = totalSkills; }

    public long getTotalTechnologies() { return totalTechnologies; }
    public void setTotalTechnologies(long totalTechnologies) { this.totalTechnologies = totalTechnologies; }

    public long getTotalAssessmentAttempts() { return totalAssessmentAttempts; }
    public void setTotalAssessmentAttempts(long totalAssessmentAttempts) { this.totalAssessmentAttempts = totalAssessmentAttempts; }

    public long getTotalAssessmentResults() { return totalAssessmentResults; }
    public void setTotalAssessmentResults(long totalAssessmentResults) { this.totalAssessmentResults = totalAssessmentResults; }

    public long getTotalMlDatasetRecords() { return totalMlDatasetRecords; }
    public void setTotalMlDatasetRecords(long totalMlDatasetRecords) { this.totalMlDatasetRecords = totalMlDatasetRecords; }

    public long getPendingOutcomeRecords() { return pendingOutcomeRecords; }
    public void setPendingOutcomeRecords(long pendingOutcomeRecords) { this.pendingOutcomeRecords = pendingOutcomeRecords; }

    public long getTrainingReadyRecords() { return trainingReadyRecords; }
    public void setTrainingReadyRecords(long trainingReadyRecords) { this.trainingReadyRecords = trainingReadyRecords; }

    // Phase 16–19 stats
    private long totalTeams;
    private long totalLearningPaths;
    private long totalQualityAudits;
    private long totalDefensePreps;
    private long totalDeploymentChecks;
    private long passedDeploymentChecks;
    private long totalAuditLogs;
    private long totalBackupRecords;

    public long getTotalTeams() { return totalTeams; }
    public void setTotalTeams(long totalTeams) { this.totalTeams = totalTeams; }
    public long getTotalLearningPaths() { return totalLearningPaths; }
    public void setTotalLearningPaths(long totalLearningPaths) { this.totalLearningPaths = totalLearningPaths; }
    public long getTotalQualityAudits() { return totalQualityAudits; }
    public void setTotalQualityAudits(long totalQualityAudits) { this.totalQualityAudits = totalQualityAudits; }
    public long getTotalDefensePreps() { return totalDefensePreps; }
    public void setTotalDefensePreps(long totalDefensePreps) { this.totalDefensePreps = totalDefensePreps; }
    public long getTotalDeploymentChecks() { return totalDeploymentChecks; }
    public void setTotalDeploymentChecks(long totalDeploymentChecks) { this.totalDeploymentChecks = totalDeploymentChecks; }
    public long getPassedDeploymentChecks() { return passedDeploymentChecks; }
    public void setPassedDeploymentChecks(long passedDeploymentChecks) { this.passedDeploymentChecks = passedDeploymentChecks; }
    public long getTotalAuditLogs() { return totalAuditLogs; }
    public void setTotalAuditLogs(long totalAuditLogs) { this.totalAuditLogs = totalAuditLogs; }
    public long getTotalBackupRecords() { return totalBackupRecords; }
    public void setTotalBackupRecords(long totalBackupRecords) { this.totalBackupRecords = totalBackupRecords; }
}
