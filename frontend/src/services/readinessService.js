import api from './api';

const readinessService = {
  generateReport: (projectId) =>
    api.post(`/projects/${projectId}/readiness-reports`),

  getHistory: (projectId) =>
    api.get(`/projects/${projectId}/readiness-reports/history`),

  compareReports: (projectId) =>
    api.get(`/projects/${projectId}/readiness-reports/compare`),

  getReportById: (reportId) =>
    api.get(`/readiness-reports/${reportId}`),

  downloadPdf: (reportId) =>
    api.get(`/readiness-reports/${reportId}/pdf`, { responseType: 'blob' }),

  getConfig: () =>
    api.get('/readiness-reports/config'),

  updateConfig: (data) =>
    api.put('/readiness-reports/config', data),
};

export default readinessService;

