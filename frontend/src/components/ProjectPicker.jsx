import React, { useContext } from 'react';
import { Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';

export const EmptyProjectState = ({ title = 'Select a project first', description = 'Choose a recommended project before viewing or editing this stage.' }) => (
    <div className="bg-white rounded-2xl border border-gray-200 p-8 sm:p-10 text-center shadow-sm space-y-3">
        <div className="text-3xl" aria-hidden="true">🧭</div>
        <h3 className="text-base font-bold text-gray-900">{title}</h3>
        <p className="text-xs sm:text-sm text-gray-500 max-w-md mx-auto">{description}</p>
        <div className="pt-1">
            <Link
                to="/recommendations"
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 shadow-sm transition-colors"
            >
                <span>Go to Recommendations</span>
                <span>→</span>
            </Link>
        </div>
    </div>
);

const ProjectPicker = ({
    value,
    onChange,
    label = 'Select Project',
    placeholder = 'Choose a project...',
    allowEmpty = false,
    emptyLabel,
    variant = 'light',
    id,
    className = '',
    updateContext = true,
}) => {
    const { user } = useContext(AuthContext);
    const activeCtx = useActiveProject();
    const activeProjectId = activeCtx?.activeProjectId ?? null;
    const setActiveProjectId = activeCtx?.setActiveProjectId;
    const projects = activeCtx?.projects ?? [];
    const loading = activeCtx?.loading ?? false;

    const isStudent = user?.role === 'STUDENT';
    const currentVal = value !== undefined ? (value ?? '') : (activeProjectId ?? '');
    const isDark = variant === 'dark';

    const handleChange = (e) => {
        const raw = e.target.value;
        const parsed = raw ? Number(raw) : null;
        if (updateContext && setActiveProjectId) {
            setActiveProjectId(parsed);
        }
        if (onChange) {
            onChange(parsed);
        }
    };

    if (!isStudent && projects.length === 0) {
        return (
            <div className={`text-xs rounded-lg px-3 py-2 ${isDark ? 'bg-white/10 text-indigo-200 border border-white/15' : 'bg-slate-50 text-slate-600 border border-slate-200'} ${className}`}>
                Project selector is active for student accounts.
            </div>
        );
    }

    if (loading && projects.length === 0) {
        return (
            <div className={`text-xs animate-pulse ${isDark ? 'text-indigo-200' : 'text-gray-500'} ${className}`}>
                Loading projects...
            </div>
        );
    }

    if (projects.length === 0 && !allowEmpty) {
        return (
            <div className={`text-xs rounded-lg px-3 py-2 flex flex-wrap items-center justify-between gap-2 ${isDark ? 'bg-white/10 text-indigo-100 border border-white/15' : 'bg-amber-50 text-amber-900 border border-amber-200'} ${className}`}>
                <span>Select a project first — no projects loaded yet.</span>
                <Link
                    to="/recommendations"
                    className={`font-semibold underline ${isDark ? 'text-white hover:text-indigo-200' : 'text-indigo-700 hover:text-indigo-900'}`}
                >
                    Recommendations →
                </Link>
            </div>
        );
    }

    const selectClass = isDark
        ? 'w-full bg-white/90 text-gray-900 text-sm font-semibold rounded-lg px-3 py-2 border-0 shadow focus:ring-2 focus:ring-indigo-400'
        : variant === 'compact'
            ? 'text-xs bg-gray-50 border border-gray-300 rounded-lg px-3 py-2 font-medium text-gray-800 focus:outline-none focus:ring-2 focus:ring-indigo-500 max-w-xs'
            : 'w-full px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-900 focus:outline-none focus:ring-2 focus:ring-indigo-500';

    return (
        <div className={className}>
            {label && (
                <label
                    htmlFor={id}
                    className={`block mb-1.5 ${
                        isDark
                            ? 'text-xs font-medium text-indigo-200'
                            : variant === 'compact'
                                ? 'text-xs font-semibold text-gray-600'
                                : 'text-sm font-medium text-gray-700'
                    }`}
                >
                    {label}
                </label>
            )}
            <select
                id={id}
                value={currentVal}
                onChange={handleChange}
                className={selectClass}
            >
                <option value="">{emptyLabel || placeholder}</option>
                {projects.map((p) => {
                    const pid = p.projectId || p.id;
                    const title = p.projectTitle || p.title || p.projectName || `Project #${pid}`;
                    const statusLabel = p.status || p.complexityLevel || p.complexity;
                    return (
                        <option key={pid} value={pid}>
                            {statusLabel ? `${title} (${statusLabel})` : title}
                        </option>
                    );
                })}
            </select>
        </div>
    );
};

export default ProjectPicker;
