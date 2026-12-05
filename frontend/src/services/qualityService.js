import api from './api';

const qualityService = {
  // Phase 18 Quality Audit
  getQualityAudit: (projectId) => api.get(`/projects/${projectId}/quality-audit`),
  runQualityAudit: (projectId) => api.post(`/projects/${projectId}/quality-audit`),
  updateQualityCheckItem: (itemId, data) =>
    api.put(`/projects/quality-checks/${itemId}`, data),

  // Phase 22 Quality Evaluation Engine
  evaluateQuality: (projectId) => api.post(`/projects/${projectId}/quality-evaluation`),
  getQualityHistory: (projectId) => api.get(`/projects/${projectId}/quality-evaluation/history`),
  getQualityConfig: () => api.get('/quality-evaluation/config'),
  updateQualityConfig: (data) => api.put('/quality-evaluation/config', data),

  // Phase 18 & 23 Defense Prep & Technical Viva Practice
  getDefensePrep: (projectId) => api.get(`/projects/${projectId}/defense-prep`),
  generateDefensePrep: (projectId) => api.post(`/projects/${projectId}/defense-prep`),
  regenerateDefenseQuestions: (projectId) => api.post(`/projects/${projectId}/defense-prep/regenerate`),
  toggleDefenseSection: (projectId, sectionKey) =>
    api.put(`/projects/${projectId}/defense-prep/sections`, { sectionKey }),
  updateVivaQuestion: (questionId, data) =>
    api.put(`/projects/viva-questions/${questionId}`, data),
  submitVivaPractice: (questionId, submittedAnswer) =>
    api.post(`/projects/viva-questions/${questionId}/practice`, { submittedAnswer }),
};

export default qualityService;
