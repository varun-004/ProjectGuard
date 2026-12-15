import axios from 'axios';

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
});

api.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error),
);

api.interceptors.response.use(
    (response) => response,
    (error) => {
        const status = error?.response?.status;
        const url = error?.config?.url || '';
        const hadToken = Boolean(localStorage.getItem('token'));
        const isAuthEndpoint = url.includes('/auth/login') || url.includes('/auth/register');

        if (status === 401 && hadToken && !isAuthEndpoint) {
            window.dispatchEvent(new CustomEvent('pg:session-expired'));
        }
        return Promise.reject(error);
    },
);

export default api;
