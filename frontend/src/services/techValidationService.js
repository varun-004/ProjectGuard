import api from './api';

export const techValidationService = {
    validateTechStack: async (projectId, request = null) => {
        const response = await api.post(`/projects/${projectId}/tech-validation`, request || {});
        return response.data;
    },

    getLatestTechValidation: async (projectId) => {
        const response = await api.get(`/projects/${projectId}/tech-validation`);
        return response.data;
    }
};

export default techValidationService;

