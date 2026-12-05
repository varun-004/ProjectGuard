import api from './api';

const changeImpactService = {
  getEffectiveRequirements: (projectId) =>
    api.get(`/projects/${projectId}/changes/requirements`),

  submitChangeRequest: (data) =>
    api.post('/changes', data),

  getProjectChanges: (projectId) =>
    api.get(`/projects/${projectId}/changes`),

  getChangeDetails: (changeId) =>
    api.get(`/changes/${changeId}`),

  reviewChangeRequest: (changeId, data) =>
    api.put(`/changes/${changeId}/review`, data),

  applyApprovedChange: (changeId) =>
    api.post(`/changes/${changeId}/apply`),

  getProjectChangeHistory: (projectId) =>
    api.get(`/projects/${projectId}/changes/history`),
};

export default changeImpactService;

