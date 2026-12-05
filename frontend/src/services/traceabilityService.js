import api from './api';

const traceabilityService = {
  getSummary: (projectId) =>
    api.get(`/projects/${projectId}/traceability`),

  createRequirement: (projectId, data) =>
    api.post(`/projects/${projectId}/traceability/requirements`, data),

  createDesignItem: (projectId, data) =>
    api.post(`/projects/${projectId}/traceability/designs`, data),

  createImplItem: (projectId, data) =>
    api.post(`/projects/${projectId}/traceability/implementations`, data),

  createTestItem: (projectId, data) =>
    api.post(`/projects/${projectId}/traceability/tests`, data),

  updateTestStatus: (testItemId, executionStatus) =>
    api.put(`/traceability/tests/${testItemId}/status`, { executionStatus }),

  createLink: (projectId, data) =>
    api.post(`/projects/${projectId}/traceability/links`, data),

  verifyLink: (linkId, verified = true) =>
    api.put(`/traceability/links/${linkId}/verify`, null, { params: { verified } }),

  deleteLink: (linkId) =>
    api.delete(`/traceability/links/${linkId}`),
};

export default traceabilityService;

