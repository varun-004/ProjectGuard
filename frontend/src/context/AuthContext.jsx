import React, { createContext, useState, useEffect, useCallback } from 'react';
import api from '../services/api';

export const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
    const [user, setUser] = useState(null);
    const [token, setToken] = useState(localStorage.getItem('token') || null);
    const [isLoading, setIsLoading] = useState(true);
    const [sessionExpired, setSessionExpired] = useState(false);

    useEffect(() => {
        const storedUsername = localStorage.getItem('username');
        const storedRole = localStorage.getItem('role');

        if (token && storedUsername && storedRole) {
            setUser({ username: storedUsername, role: storedRole });
        }
        setIsLoading(false);
    }, [token]);

    const logout = useCallback(() => {
        try {
            localStorage.removeItem('activeProjectId');
        } catch {
            // ignore storage errors
        }
        localStorage.removeItem('token');
        localStorage.removeItem('username');
        localStorage.removeItem('role');
        setToken(null);
        setUser(null);
    }, []);

    useEffect(() => {
        const handleSessionExpired = () => {
            setSessionExpired(true);
            logout();
        };
        window.addEventListener('pg:session-expired', handleSessionExpired);
        return () => window.removeEventListener('pg:session-expired', handleSessionExpired);
    }, [logout]);

    const clearSessionExpired = useCallback(() => {
        setSessionExpired(false);
    }, []);

    const login = async (username, password) => {
        try {
            const response = await api.post('/auth/login', { username, password });
            const { token: newToken, username: resUsername, role } = response.data;

            try {
                const prevUsername = localStorage.getItem('username');
                if (prevUsername && prevUsername !== resUsername) {
                    localStorage.removeItem('activeProjectId');
                }
            } catch {
                // ignore storage errors
            }
            localStorage.setItem('token', newToken);
            localStorage.setItem('username', resUsername);
            localStorage.setItem('role', role);

            setSessionExpired(false);
            setToken(newToken);
            setUser({ username: resUsername, role });
            return { success: true };
        } catch (error) {
            return { success: false, message: error.response?.data?.message || 'Login failed' };
        }
    };

    const register = async (username, email, password) => {
        try {
            await api.post('/auth/register', { username, email, password });
            return { success: true };
        } catch (error) {
            return { success: false, message: error.response?.data?.message || 'Registration failed' };
        }
    };

    const googleLogin = useCallback((newToken, username, role) => {
        try {
            const prevUsername = localStorage.getItem('username');
            if (prevUsername && prevUsername !== username) {
                localStorage.removeItem('activeProjectId');
            }
        } catch {
            // ignore storage errors
        }
        localStorage.setItem('token', newToken);
        localStorage.setItem('username', username);
        localStorage.setItem('role', role);

        setSessionExpired(false);
        setToken(newToken);
        setUser({ username, role });
    }, []);

    return (
        <AuthContext.Provider
            value={{
                user,
                token,
                isLoading,
                sessionExpired,
                clearSessionExpired,
                login,
                register,
                googleLogin,
                logout,
            }}
        >
            {children}
        </AuthContext.Provider>
    );
};
