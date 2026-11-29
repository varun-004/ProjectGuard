import api from './api';

export const effortEstimationService = {
    calculateEffort: async (projectId, request = null) => {
        const response = await api.post(`/projects/${projectId}/effort-estimation`, request || {});
        return response.data;
    },

    getLatestEffort: async (projectId) => {
        const response = await api.get(`/projects/${projectId}/effort-estimation`);
        return response.data;
    }
};

export default effortEstimationService;

