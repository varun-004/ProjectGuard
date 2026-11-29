import api from './api';

export const roadmapService = {
    getRoadmap: async (projectId) => {
        const response = await api.get(`/projects/${projectId}/roadmap`);
        return response.data;
    },

    generateRoadmap: async (projectId, request = null) => {
        const response = await api.post(`/projects/${projectId}/roadmap`, request || {});
        return response.data;
    },

    recalculateRoadmap: async (projectId) => {
        const response = await api.post(`/projects/${projectId}/roadmap/recalculate`);
        return response.data;
    }
};

export default roadmapService;

