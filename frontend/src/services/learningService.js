import api from './api';

const learningService = {
  getMyLearningPaths: () => api.get('/learning-assistant/paths'),

  getLearningPath: (pathId) => api.get(`/learning-assistant/paths/${pathId}`),

  generateLearningPath: (data = {}) => api.post('/learning-assistant/paths', data),

  adaptLearningPath: (pathId) => api.post(`/learning-assistant/paths/${pathId}/adapt`),

  updateLearningItem: (itemId, data) => api.put(`/learning-assistant/items/${itemId}`, data),
};

export default learningService;
