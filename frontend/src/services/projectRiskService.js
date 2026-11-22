import api from './api';

const projectRiskService = {
    // ─── Milestones ────────────────────────────────────────────────────────────
    createMilestone: (projectId, data) => api.post(`/projects/${projectId}/milestones`, data),
    getMilestones: (projectId) => api.get(`/projects/${projectId}/milestones`),
    updateMilestone: (milestoneId, data) => api.put(`/milestones/${milestoneId}`, data),
    deleteMilestone: (milestoneId) => api.delete(`/milestones/${milestoneId}`),

    // ─── Tasks ─────────────────────────────────────────────────────────────────
    createTask: (milestoneId, data) => api.post(`/milestones/${milestoneId}/tasks`, data),
    getMilestoneTasks: (milestoneId) => api.get(`/milestones/${milestoneId}/tasks`),
    getProjectTasks: (projectId) => api.get(`/projects/${projectId}/tasks`),
    updateTask: (taskId, data) => api.put(`/tasks/${taskId}`, data),
    deleteTask: (taskId) => api.delete(`/tasks/${taskId}`),

    // ─── Effort Logs ───────────────────────────────────────────────────────────
    logEffort: (taskId, data) => api.post(`/tasks/${taskId}/effort-logs`, data),
    getTaskEffortLogs: (taskId) => api.get(`/tasks/${taskId}/effort-logs`),

    // ─── Progress & Timeline ───────────────────────────────────────────────────
    getProjectProgress: (projectId) => api.get(`/projects/${projectId}/progress`),
    getProjectTimeline: (projectId) => api.get(`/projects/${projectId}/timeline`),

    // ─── Risk Analysis ─────────────────────────────────────────────────────────
    triggerRiskAssessment: (projectId) => api.post(`/projects/${projectId}/risk-assessment`),
    getLatestRiskScore: (projectId) => api.get(`/projects/${projectId}/risk-score`),
    getProjectRisks: (projectId, params) => api.get(`/projects/${projectId}/risks`, { params }),

    // ─── Early Warnings ────────────────────────────────────────────────────────
    getEarlyWarnings: (projectId) => api.get(`/projects/${projectId}/early-warnings`),
    acknowledgeEarlyWarning: (warningId) => api.put(`/early-warnings/${warningId}/acknowledge`),
    resolveEarlyWarning: (warningId) => api.put(`/early-warnings/${warningId}/resolve`),

    // ─── Mitigation Actions ────────────────────────────────────────────────────
    getMitigationActions: (projectId, status) => api.get(`/projects/${projectId}/mitigation-actions`, { params: { status } }),
    createCustomMitigationAction: (riskId, data) => api.post(`/risks/${riskId}/mitigation-actions`, data),
    updateMitigationAction: (actionId, data) => api.put(`/mitigation-actions/${actionId}`, data),

    // ─── Admin Risk Overview ───────────────────────────────────────────────────
    getAdminRiskOverview: () => api.get('/admin/risks/overview')
};

export default projectRiskService;

