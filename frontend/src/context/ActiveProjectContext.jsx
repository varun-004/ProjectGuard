import React, { createContext, useContext, useState, useEffect, useCallback, useRef } from 'react';
import { AuthContext } from './AuthContext';
import recommendationService from '../services/recommendationService';
import teamService from '../services/teamService';

export const ActiveProjectContext = createContext(null);

const STORAGE_KEY = 'activeProjectId';

const readStoredProjectId = () => {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (!raw) return null;
        const parsed = Number(raw);
        return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
    } catch {
        return null;
    }
};

const writeStoredProjectId = (projectId) => {
    try {
        if (projectId == null || projectId === '') {
            localStorage.removeItem(STORAGE_KEY);
        } else {
            localStorage.setItem(STORAGE_KEY, String(projectId));
        }
    } catch {
        // Ignore storage quota or privacy-mode errors
    }
};

export const ActiveProjectProvider = ({ children }) => {
    const { user, token, isLoading: authLoading } = useContext(AuthContext);
    const [activeProjectId, setActiveProjectIdState] = useState(readStoredProjectId);
    const [projects, setProjects] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);
    const activeIdRef = useRef(activeProjectId);

    useEffect(() => {
        activeIdRef.current = activeProjectId;
    }, [activeProjectId]);

    const setActiveProjectId = useCallback((projectId) => {
        const normalized = projectId == null || projectId === '' ? null : Number(projectId);
        const valid = normalized != null && Number.isFinite(normalized) && normalized > 0 ? normalized : null;
        activeIdRef.current = valid;
        setActiveProjectIdState(valid);
        writeStoredProjectId(valid);
    }, []);

    const isStudent = Boolean(token && user && user.role === 'STUDENT');

    const refreshProjects = useCallback(async () => {
        if (!isStudent) {
            setProjects([]);
            setError(null);
            setLoading(false);
            return [];
        }
        setLoading(true);
        setError(null);
        try {
            const [res, teamsRes] = await Promise.all([
                recommendationService.getRecommendations(),
                teamService.getMyTeams().catch(() => ({ data: [] })),
            ]);
            const recsList = res.data?.recommendations || (Array.isArray(res.data) ? res.data : []);
            const seenIds = new Set(recsList.map((p) => Number(p.projectId || p.id)));
            const teamProjects = (Array.isArray(teamsRes?.data) ? teamsRes.data : [])
                .filter((t) => t.projectId && t.currentUserInviteStatus === 'ACTIVE' && !seenIds.has(Number(t.projectId)))
                .map((t) => {
                    seenIds.add(Number(t.projectId));
                    return {
                        projectId: t.projectId,
                        title: t.projectTitle || `Team Project #${t.projectId}`,
                        status: `Team: ${t.name}`,
                    };
                });
            const list = [...recsList, ...teamProjects];
            setProjects(list);

            const currentId = activeIdRef.current ?? readStoredProjectId();
            if (currentId != null) {
                const exists = list.some((p) => Number(p.projectId || p.id) === Number(currentId));
                if (exists) {
                    setActiveProjectId(currentId);
                } else {
                    setActiveProjectId(null);
                }
            }
            return list;
        } catch (err) {
            setProjects([]);
            setError(err.response?.data?.message || 'Unable to load projects.');
            return [];
        } finally {
            setLoading(false);
        }
    }, [isStudent, setActiveProjectId]);

    useEffect(() => {
        if (authLoading) return;
        if (!token || !user) {
            setProjects([]);
            setError(null);
            setLoading(false);
            setActiveProjectId(null);
            return;
        }
        if (user.role !== 'STUDENT') {
            setProjects([]);
            setError(null);
            setLoading(false);
            setActiveProjectIdState(null);
            return;
        }
        const stored = readStoredProjectId();
        setActiveProjectIdState(stored);
        activeIdRef.current = stored;
        refreshProjects();
    }, [authLoading, token, user?.username, user?.role, refreshProjects, setActiveProjectId]);

    return (
        <ActiveProjectContext.Provider
            value={{
                activeProjectId,
                setActiveProjectId,
                projects,
                loading,
                error,
                refreshProjects,
            }}
        >
            {children}
        </ActiveProjectContext.Provider>
    );
};

export const useActiveProject = () => useContext(ActiveProjectContext);
