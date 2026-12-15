import React, { useContext, useId } from 'react';
import { Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import { EmptyState, Icon, Skeleton } from './ui';

export const EmptyProjectState = ({
    title = 'Select a project first',
    description = 'Choose a recommended project before viewing or editing this stage.',
}) => (
    <EmptyState
        icon="compass"
        title={title}
        description={description}
        actionLabel="Go to Recommendations"
        actionTo="/recommendations"
    />
);

const ProjectPicker = ({
    value,
    onChange,
    label = 'Select Project',
    placeholder = 'Choose a project...',
    allowEmpty = false,
    emptyLabel,
    variant = 'light',
    id: providedId,
    className = '',
    updateContext = true,
}) => {
    const { user } = useContext(AuthContext);
    const activeCtx = useActiveProject();
    const activeProjectId = activeCtx?.activeProjectId ?? null;
    const setActiveProjectId = activeCtx?.setActiveProjectId;
    const projects = activeCtx?.projects ?? [];
    const loading = activeCtx?.loading ?? false;
    const autoId = useId();
    const selectId = providedId || autoId;

    const isStudent = user?.role === 'STUDENT' || user?.role === 'ROLE_STUDENT';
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
            <div
                className={`text-xs rounded-control px-3 py-2 ${
                    isDark
                        ? 'bg-sidebar-hover text-ink-secondary-on-dark border border-sidebar-active'
                        : 'bg-surface-secondary text-ink-secondary border border-border'
                } ${className}`}
            >
                Project selector is active for student accounts.
            </div>
        );
    }

    if (loading && projects.length === 0) {
        return (
            <div className={`space-y-1.5 ${className}`} aria-label="Loading projects">
                <Skeleton className={`h-3 w-24 ${isDark ? 'bg-sidebar-active' : ''}`} />
                <Skeleton className={`h-10 w-full ${isDark ? 'bg-sidebar-hover' : ''}`} />
            </div>
        );
    }

    if (projects.length === 0 && !allowEmpty) {
        return (
            <div
                className={`text-sm sm:text-xs rounded-control px-3 py-2.5 flex flex-wrap items-center justify-between gap-2 ${
                    isDark
                        ? 'bg-sidebar-hover text-ink-on-dark border border-sidebar-active'
                        : 'bg-warning-bg text-warning-fg border border-warning/30'
                } ${className}`}
            >
                <span>Select a project first — no projects loaded yet.</span>
                <Link
                    to="/recommendations"
                    className={`inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm font-semibold underline ${
                        isDark ? 'text-ink-on-dark hover:text-ink-secondary-on-dark' : 'text-primary hover:text-primary-hover'
                    }`}
                >
                    <span>Recommendations</span>
                    <Icon name="arrowRight" className="w-3 h-3" />
                </Link>
            </div>
        );
    }

    const selectClass = isDark
        ? 'w-full max-w-full min-w-0 min-h-[44px] sm:min-h-[40px] bg-surface text-ink-primary text-sm font-medium rounded-control px-3 py-2 border border-input-border shadow-card focus-visible:outline-2 focus-visible:outline-primary truncate'
        : variant === 'compact'
            ? 'w-full sm:w-auto max-w-full min-w-0 min-h-[44px] sm:min-h-[38px] text-sm sm:text-xs bg-surface-secondary border border-input-border rounded-control px-3 py-2 font-medium text-ink-primary focus-visible:outline-2 focus-visible:outline-primary sm:max-w-xs truncate'
            : 'w-full max-w-full min-w-0 min-h-[44px] sm:min-h-[40px] px-3 py-2 border border-input-border rounded-control text-sm bg-surface text-ink-primary hover:border-ink-muted focus-visible:outline-2 focus-visible:outline-primary truncate';

    return (
        <div className={`min-w-0 max-w-full ${className}`}>
            {label ? (
                <label
                    htmlFor={selectId}
                    className={`block mb-1.5 ${
                        isDark
                            ? 'text-sm sm:text-xs font-medium text-ink-secondary-on-dark'
                            : variant === 'compact'
                                ? 'text-sm sm:text-xs font-medium text-ink-secondary'
                                : 'text-[13px] font-medium text-ink-primary'
                    }`}
                >
                    {label}
                </label>
            ) : (
                <label htmlFor={selectId} className="sr-only">
                    Active project
                </label>
            )}
            <select
                id={selectId}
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
                            {title}{statusLabel ? ` (${statusLabel})` : ''}
                        </option>
                    );
                })}
            </select>
        </div>
    );
};

export default ProjectPicker;
