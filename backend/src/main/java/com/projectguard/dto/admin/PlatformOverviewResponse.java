package com.projectguard.dto.admin;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PlatformOverviewResponse {
    private Map<String, Object> serviceHealth = new LinkedHashMap<>();
    private Map<String, Object> apiPerformance = new LinkedHashMap<>();
    private Map<String, Object> environmentValidation = new LinkedHashMap<>();
    private List<Map<String, Object>> readinessChecks = new ArrayList<>();
    private List<Map<String, Object>> recentAuditLogs = new ArrayList<>();
    private List<Map<String, Object>> backups = new ArrayList<>();
    private List<String> restoreProcedureSteps = new ArrayList<>();
    private LocalDateTime evaluatedAt;

    public PlatformOverviewResponse() {}

    public Map<String, Object> getServiceHealth() { return serviceHealth; }
    public void setServiceHealth(Map<String, Object> serviceHealth) { this.serviceHealth = serviceHealth; }
    public Map<String, Object> getApiPerformance() { return apiPerformance; }
    public void setApiPerformance(Map<String, Object> apiPerformance) { this.apiPerformance = apiPerformance; }
    public Map<String, Object> getEnvironmentValidation() { return environmentValidation; }
    public void setEnvironmentValidation(Map<String, Object> environmentValidation) { this.environmentValidation = environmentValidation; }
    public List<Map<String, Object>> getReadinessChecks() { return readinessChecks; }
    public void setReadinessChecks(List<Map<String, Object>> readinessChecks) { this.readinessChecks = readinessChecks; }
    public List<Map<String, Object>> getRecentAuditLogs() { return recentAuditLogs; }
    public void setRecentAuditLogs(List<Map<String, Object>> recentAuditLogs) { this.recentAuditLogs = recentAuditLogs; }
    public List<Map<String, Object>> getBackups() { return backups; }
    public void setBackups(List<Map<String, Object>> backups) { this.backups = backups; }
    public List<String> getRestoreProcedureSteps() { return restoreProcedureSteps; }
    public void setRestoreProcedureSteps(List<String> restoreProcedureSteps) { this.restoreProcedureSteps = restoreProcedureSteps; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(LocalDateTime evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}

