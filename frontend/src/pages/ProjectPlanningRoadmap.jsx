import React, { useState, useEffect, useCallback, useContext } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import techValidationService from '../services/techValidationService';
import effortEstimationService from '../services/effortEstimationService';
import roadmapService from '../services/roadmapService';
import { Badge, Button, Card, CardBody, CardHeader, CardTitle, ChartWrapper, EmptyState, Icon, Input, KpiCard, Select, buttonClasses } from '../components/ui';

// ─── Status & Badge Helpers ───────────────────────────────────────────────────

const validationStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'VALIDATED':
            return {
                bg: 'bg-success-bg text-success-fg border-success/30',
                label: 'Validated & Architecturally Sound',
                icon: 'checkCircle'
            };
        case 'WARNING':
            return {
                bg: 'bg-warning-bg text-warning-fg border-warning/30',
                label: 'Warning: Skill or Architecture Gaps',
                icon: 'alertTriangle'
            };
        case 'NEEDS_REVISION':
            return {
                bg: 'bg-danger-bg text-danger-fg border-danger/30',
                label: 'Needs Revision: Conflicts or Missing Layers',
                icon: 'alertCircle'
            };
        default:
            return {
                bg: 'bg-surface-secondary text-ink-secondary border-border',
                label: 'Not Validated',
                icon: 'helpCircle'
            };
    }
};

const suitabilityBadge = (suitability) => {
    switch (suitability?.toUpperCase()) {
        case 'SUITABLE':
            return 'bg-success-bg text-success-fg border-success/30';
        case 'SUITABLE_WITH_IMPROVEMENT':
            return 'bg-warning-bg text-warning-fg border-warning/30';
        case 'NOT_RECOMMENDED':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        default:
            return 'bg-surface-subtle text-ink-secondary border-border';
    }
};

const delaySeverityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL':
        case 'HIGH':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'MEDIUM':
            return 'bg-warning-bg text-warning-fg border-warning/30';
        default:
            return 'bg-success-bg text-success-fg border-success/30';
    }
};

const taskStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'COMPLETED':
            return 'bg-success-bg text-success-fg border-success/30';
        case 'IN_PROGRESS':
            return 'bg-info-bg text-info-fg border-info/30';
        case 'BLOCKED':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'NOT_STARTED':
        default:
            return 'bg-surface-subtle text-ink-secondary border-border';
    }
};

const priorityBadge = (priority) => {
    switch (priority?.toUpperCase()) {
        case 'CRITICAL':
        case 'HIGH':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'MEDIUM':
            return 'bg-info-bg text-info-fg border-info/30';
        default:
            return 'bg-surface-secondary text-ink-secondary border-border';
    }
};

const roadmapStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'ON_TRACK':
            return {
                bg: 'bg-success text-ink-on-dark',
                border: 'border-success',
                label: 'On Track',
                icon: 'checkCircle'
            };
        case 'AT_RISK':
            return {
                bg: 'bg-warning text-ink-primary',
                border: 'border-warning',
                label: 'At Risk',
                icon: 'alertTriangle'
            };
        case 'DELAYED':
            return {
                bg: 'bg-danger text-ink-on-dark',
                border: 'border-danger',
                label: 'Delayed / Behind Schedule',
                icon: 'alertCircle'
            };
        case 'COMPLETED':
            return {
                bg: 'bg-primary text-ink-on-dark',
                border: 'border-primary',
                label: 'Completed',
                icon: 'flag'
            };
        default:
            return {
                bg: 'bg-navy text-ink-on-dark',
                border: 'border-navy',
                label: status || 'Planning',
                icon: 'clipboardCheck'
            };
    }
};

const ProjectPlanningRoadmap = ({ embedded = false, forcedTab = null }) => {
    const { projectId: urlProjectId } = useParams();
    const navigate = useNavigate();
    const { user } = useContext(AuthContext);

    // Navigation and Project Selection
    const { activeProjectId, setActiveProjectId, projects, loading: loadingProjects } = useActiveProject();
    const numericUrlId = urlProjectId ? Number(urlProjectId) : null;
    const selectedProjectId = numericUrlId || activeProjectId;
    const [activeTab, setActiveTab] = useState(forcedTab || 'tech_validation'); // 'tech_validation' | 'effort_estimation' | 'roadmap' | 'pipeline_view'

    useEffect(() => {
        if (forcedTab) {
            setActiveTab(forcedTab);
        }
    }, [forcedTab]);

    // Loading & Error States
    const [loadingData, setLoadingData] = useState(false);
    const [actionLoading, setActionLoading] = useState(false);
    const [error, setError] = useState(null);
    const [successMessage, setSuccessMessage] = useState(null);

    // Phase 13 Tech Stack Validation State
    const [techValidation, setTechValidation] = useState(null);
    const [customTechInput, setCustomTechInput] = useState('');

    // Phase 14 Effort Estimation State
    const [effortEstimation, setEffortEstimation] = useState(null);
    const [effortParams, setEffortParams] = useState({
        weeklyHours: 15,
        teamSize: 1,
        complexity: ''
    });

    // Phase 15 Roadmap State & Task Filters
    const [roadmap, setRoadmap] = useState(null);
    const [expandedMilestones, setExpandedMilestones] = useState({});
    const [taskQuery, setTaskQuery] = useState('');
    const [taskStatusFilter, setTaskStatusFilter] = useState('ALL');
    const [taskPriorityFilter, setTaskPriorityFilter] = useState('ALL');

    // ─── Sync URL projectId into ActiveProjectContext without re-fetching recommendations ──
    useEffect(() => {
        if (numericUrlId && numericUrlId !== activeProjectId) {
            setActiveProjectId(numericUrlId);
        }
    }, [numericUrlId, activeProjectId, setActiveProjectId]);

    // ─── Load Data for Selected Project ────────────────────────────────────────
    const loadProjectData = useCallback(async (projId) => {
        if (!projId) return;
        setLoadingData(true);
        setError(null);
        try {
            // Load Tech Validation, Effort Estimation, and Roadmap in parallel
            const [techRes, effortRes, roadmapRes] = await Promise.allSettled([
                techValidationService.getLatestTechValidation(projId),
                effortEstimationService.getLatestEffort(projId),
                roadmapService.getRoadmap(projId)
            ]);

            if (techRes.status === 'fulfilled') {
                setTechValidation(techRes.value);
            } else {
                setTechValidation(null);
            }

            if (effortRes.status === 'fulfilled') {
                setEffortEstimation(effortRes.value);
                if (effortRes.value) {
                    setEffortParams(prev => ({
                        ...prev,
                        weeklyHours: effortRes.value.weeklyAvailabilityHours || prev.weeklyHours,
                        teamSize: effortRes.value.teamSize || prev.teamSize
                    }));
                }
            } else {
                setEffortEstimation(null);
            }

            if (roadmapRes.status === 'fulfilled') {
                setRoadmap(roadmapRes.value);
                // Expand all milestones by default
                if (roadmapRes.value?.milestones) {
                    const expanded = {};
                    roadmapRes.value.milestones.forEach(m => { expanded[m.id] = true; });
                    setExpandedMilestones(expanded);
                }
            } else {
                setRoadmap(null);
            }
        } catch (err) {
            console.error('Error loading project planning data:', err);
            setError('Failed to load project planning data.');
        } finally {
            setLoadingData(false);
        }
    }, []);

    useEffect(() => {
        if (selectedProjectId) {
            loadProjectData(selectedProjectId);
        } else {
            setTechValidation(null);
            setEffortEstimation(null);
            setRoadmap(null);
        }
    }, [selectedProjectId, loadProjectData]);

    const handleProjectChange = (pid) => {
        setActiveProjectId(pid);
        if (!embedded) {
            navigate(pid ? `/roadmap/${pid}` : '/roadmap');
        }
    };

    // ─── Phase 13: Validate Tech Stack ─────────────────────────────────────────
    const handleValidateTechStack = async (customTechnologies = null) => {
        if (!selectedProjectId) return;
        setActionLoading(true);
        setError(null);
        setSuccessMessage(null);
        try {
            const req = customTechnologies ? { technologies: customTechnologies } : null;
            const res = await techValidationService.validateTechStack(selectedProjectId, req);
            setTechValidation(res);
            setSuccessMessage(`Technology stack validated successfully! Compatibility Score: ${res.overallScore}%`);
            setTimeout(() => setSuccessMessage(null), 4000);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Tech stack validation failed.');
        } finally {
            setActionLoading(false);
        }
    };

    const handleCustomTechValidation = (e) => {
        e.preventDefault();
        if (!customTechInput.trim()) return;
        const techs = customTechInput.split(',').map(s => s.trim()).filter(Boolean);
        handleValidateTechStack(techs);
    };

    // ─── Phase 14: Calculate Effort ───────────────────────────────────────────
    const handleCalculateEffort = async (e) => {
        if (e) e.preventDefault();
        if (!selectedProjectId) return;
        setActionLoading(true);
        setError(null);
        setSuccessMessage(null);
        try {
            const req = {
                weeklyHoursOverride: Number(effortParams.weeklyHours),
                teamSizeOverride: Number(effortParams.teamSize),
                complexityOverride: effortParams.complexity || null
            };
            const res = await effortEstimationService.calculateEffort(selectedProjectId, req);
            setEffortEstimation(res); if (roadmap && (roadmap.totalLoggedHours ?? 0) === 0 && (roadmap.completionPercentage ?? 0) === 0) { try { const updatedRoadmap = await roadmapService.generateRoadmap(selectedProjectId, { regenerateExisting: true }); setRoadmap(updatedRoadmap); } catch { /* non-fatal */ } }
            setSuccessMessage(`Effort estimation updated: ${res.totalEstimatedHours} total hours (~${res.estimatedDurationWeeks} weeks)`);
            setTimeout(() => setSuccessMessage(null), 4000);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Effort calculation failed.');
        } finally {
            setActionLoading(false);
        }
    };

    // ─── Phase 15: Generate / Recalculate Roadmap ──────────────────────────────
    const handleGenerateRoadmap = async () => {
        if (!selectedProjectId) return;
        setActionLoading(true);
        setError(null);
        setSuccessMessage(null);
        try {
            const res = await roadmapService.generateRoadmap(selectedProjectId, {
                regenerateExisting: Boolean(roadmap)
            });
            setRoadmap(res);
            if (res.milestones) {
                const expanded = {};
                res.milestones.forEach(m => { expanded[m.id] = true; });
                setExpandedMilestones(expanded);
            }
            setSuccessMessage(`Personalized engineering roadmap generated with ${res.milestones?.length || 6} milestones!`);
            setTimeout(() => setSuccessMessage(null), 4000);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Roadmap generation failed.');
        } finally {
            setActionLoading(false);
        }
    };

    const handleRecalculateRoadmap = async () => {
        if (!selectedProjectId) return;
        setActionLoading(true);
        setError(null);
        setSuccessMessage(null);
        try {
            const res = await roadmapService.recalculateRoadmap(selectedProjectId);
            setSuccessMessage(
                res.recalculationNotes ||
                `Schedule recalculated: ${res.recalculatedMilestonesCount || 0} milestone(s) adjusted, ${res.scheduleVarianceDays || 0} days variance.`
            );
            // Reload roadmap
            const updatedRoadmap = await roadmapService.getRoadmap(selectedProjectId);
            setRoadmap(updatedRoadmap);
            setTimeout(() => setSuccessMessage(null), 5000);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Roadmap recalculation failed.');
        } finally {
            setActionLoading(false);
        }
    };

    // ─── Integrated Task Actions (Phase 11 Execution) ──────────────────────────
    const toggleMilestoneExpand = (milestoneId) => {
        setExpandedMilestones(prev => ({
            ...prev,
            [milestoneId]: !prev[milestoneId]
        }));
    };

    const setAllMilestonesExpanded = (expand) => {
        if (!roadmap?.milestones) return;
        const next = {};
        roadmap.milestones.forEach((m) => { next[m.id] = expand; });
        setExpandedMilestones(next);
    };

    const currentProject = projects.find(p => (p.projectId || p.id) === selectedProjectId);

    const completedTasksTotal = roadmap?.milestones?.reduce(
        (sum, m) => sum + (m.completedTaskCount ?? (m.tasks ? m.tasks.filter(t => t.status === 'COMPLETED').length : 0)),
        0
    ) || 0;
    const totalTasksTotal = roadmap?.totalTasks ?? (roadmap?.milestones?.reduce(
        (sum, m) => sum + (m.taskCount ?? m.tasks?.length ?? 0),
        0
    ) || 0);
    const completedMilestonesTotal = roadmap?.milestones?.filter(m => m.status === 'COMPLETED').length || 0;
    const totalMilestonesTotal = roadmap?.totalMilestones ?? roadmap?.milestones?.length ?? 0;

    return (
        <div className={embedded ? 'space-y-6' : 'space-y-6 pb-12'}>
            {!embedded && (
            <div className="bg-surface border border-border rounded-card p-6 md:p-7 text-ink-primary shadow-card">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
                    <div>
                        <div className="inline-flex items-center gap-2 px-2.5 py-1 rounded-full bg-accent-soft text-primary border border-primary/20 text-xs font-semibold uppercase tracking-wider mb-3">
                            <span>Tech Stack Check · Effort Estimate · Roadmap</span>
                            <span>•</span>
                            <span>Full Engineering Pipeline</span>
                        </div>
                        <h1 className="text-2xl md:text-3xl font-extrabold tracking-tight text-ink-primary">
                            Personalized Engineering Roadmap & Estimation
                        </h1>
                        <p className="text-ink-secondary mt-2 max-w-2xl text-sm md:text-base">
                            Validate your project technology stack, compute accurate effort breakdowns, and execute through automated milestones connected directly to risk tracking.
                        </p>
                    </div>

                    {/* Project Selector */}
                    <div className="bg-surface-secondary rounded-card p-4 border border-border w-full md:w-auto md:min-w-[280px]">
                        <ProjectPicker
                            variant="light"
                            label="Select Active Project:"
                            value={selectedProjectId}
                            onChange={handleProjectChange}
                        />

                        {currentProject && (
                            <div className="mt-2 flex items-center justify-between text-xs text-ink-secondary">
                                <span>Domain: {currentProject.domain || 'Software'}</span>
                                <span className="bg-accent-soft text-primary border border-primary/20 px-2 py-0.5 rounded text-[11px] font-semibold">
                                    {currentProject.complexity || 'MEDIUM'}
                                </span>
                            </div>
                        )}
                    </div>
                </div>

                {/* Quick Navigation */}
                <div className="mt-6 pt-4 border-t border-divider flex flex-wrap items-center gap-3 text-xs">
                    <span className="text-ink-muted-text font-medium">Integrated Modules:</span>
                    <Link
                        to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                        className="px-3 py-1 rounded-control bg-surface-secondary border border-border hover:bg-accent-soft text-ink-secondary hover:text-primary transition-colors flex items-center gap-1.5"
                    >
                        <Icon name="shield" className="w-3.5 h-3.5" />
                        <span>Risk Center</span>
                    </Link>
                    <Link
                        to="/predict"
                        className="px-3 py-1 rounded-control bg-surface-secondary border border-border hover:bg-accent-soft text-ink-secondary hover:text-primary transition-colors flex items-center gap-1.5"
                    >
                        <Icon name="target" className="w-3.5 h-3.5" />
                        <span>Feasibility Predictor</span>
                    </Link>
                    <Link
                        to="/assessments"
                        className="px-3 py-1 rounded-control bg-surface-secondary border border-border hover:bg-accent-soft text-ink-secondary hover:text-primary transition-colors flex items-center gap-1.5"
                    >
                        <Icon name="clipboardCheck" className="w-3.5 h-3.5" />
                        <span>Skill Assessments</span>
                    </Link>
                </div>
            </div>
            )}

            {/* ─── Feedback Alerts ─── */}
            {error && (
                <div role="alert" className="bg-danger-bg border border-danger/30 text-danger-fg px-4 py-3 rounded-card flex items-center justify-between shadow-card">
                    <div className="flex items-center gap-2">
                        <Icon name="alertTriangle" className="w-4 h-4 shrink-0" />
                        <span className="text-sm font-medium">{error}</span>
                    </div>
                    <button type="button" onClick={() => setError(null)} aria-label="Dismiss error" className="text-danger-fg hover:opacity-80 p-1 cursor-pointer"><Icon name="x" className="w-4 h-4" /></button>
                </div>
            )}
            {successMessage && (
                <div role="status" className="bg-success-bg border border-success/30 text-success-fg px-4 py-3 rounded-card flex items-center justify-between shadow-card">
                    <div className="flex items-center gap-2">
                        <Icon name="checkCircle" className="w-4 h-4 shrink-0" />
                        <span className="text-sm font-medium">{successMessage}</span>
                    </div>
                    <button type="button" onClick={() => setSuccessMessage(null)} aria-label="Dismiss success message" className="text-success-fg hover:opacity-80 p-1 cursor-pointer"><Icon name="x" className="w-4 h-4" /></button>
                </div>
            )}

            {!selectedProjectId && !loadingProjects ? (
                user?.role === 'STUDENT' ? (
                    <EmptyProjectState />
                ) : (
                    <div className="bg-surface rounded-card border border-border p-8 text-center text-sm text-ink-secondary">
                        Switch to a student account to manage project roadmaps.
                    </div>
                )
            ) : (
            <>
            {/* ─── Navigation Tabs ─── */}
            {!embedded && (
            <div className="flex border-b border-divider overflow-x-auto gap-2 text-sm font-semibold">
                <button
                    onClick={() => setActiveTab('tech_validation')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'tech_validation'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="wrench" className="w-4 h-4" />
                    <span>Tech Check</span>
                    {techValidation && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-success-bg text-success-fg font-bold">
                            {techValidation.overallScore}%
                        </span>
                    )}
                </button>

                <button
                    onClick={() => setActiveTab('effort_estimation')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'effort_estimation'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="clock" className="w-4 h-4" />
                    <span>Effort</span>
                    {effortEstimation && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-info-bg text-info-fg">
                            {effortEstimation.totalEstimatedHours}h
                        </span>
                    )}
                </button>

                <button
                    onClick={() => setActiveTab('roadmap')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'roadmap'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="map" className="w-4 h-4" />
                    <span>Roadmap</span>
                    {roadmap && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-accent-soft text-primary">
                            {completedTasksTotal}/{totalTasksTotal}
                        </span>
                    )}
                </button>

                {(user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN') && (
                    <button
                        onClick={() => setActiveTab('pipeline_view')}
                        className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                            activeTab === 'pipeline_view'
                                ? 'border-primary text-primary'
                                : 'border-transparent text-ink-secondary hover:text-ink-primary'
                        }`}
                    >
                        <Icon name="cpu" className="w-4 h-4" />
                        <span>Integrated Architecture</span>
                    </button>
                )}
            </div>
            )}

            {/* ─── TAB 1: TECH STACK VALIDATION ─── */}
            {activeTab === 'tech_validation' && (
                <div className="space-y-6">
                    {/* Executive Action Header */}
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6 flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
                        <div className="min-w-0 space-y-1">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                <Icon name="wrench" className="w-3.5 h-3.5 text-accent" />
                                <span>Tech Stack Validation</span>
                            </span>
                            <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words mt-1.5">
                                Architectural Compatibility &amp; Readiness Check
                            </h2>
                            <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                                Validates project technologies against student skill profiles, assessment benchmarks, architecture layers, and known conflicts.
                            </p>
                        </div>
                        <button
                            type="button"
                            onClick={() => handleValidateTechStack()}
                            disabled={actionLoading || !selectedProjectId}
                            className="min-h-[44px] px-4 py-2 bg-primary hover:bg-primary-hover disabled:opacity-50 text-ink-on-dark text-sm font-semibold rounded-control transition-colors flex items-center gap-2 whitespace-nowrap cursor-pointer focus-visible:outline-2 focus-visible:outline-accent shrink-0"
                        >
                            <Icon name="refresh" className="w-4 h-4" />
                            <span>{actionLoading ? 'Validating...' : 'Re-Validate Stack'}</span>
                        </button>
                    </section>

                    {techValidation ? (
                        <>
                            {/* Score & Summary Banner */}
                            <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Overall Compatibility
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className={`text-4xl font-extrabold ${
                                            techValidation.overallScore >= 80 ? 'text-success-fg' :
                                            techValidation.overallScore >= 60 ? 'text-warning-fg' : 'text-danger-fg'
                                        }`}>
                                            {techValidation.overallScore}%
                                        </span>
                                        <span className="text-xs text-ink-muted-text">/ 100</span>
                                    </div>
                                    <div className="w-full bg-surface-subtle rounded-full h-2 mt-3 overflow-hidden">
                                        <div
                                            className={`h-full transition-all duration-500 ${
                                                techValidation.overallScore >= 80 ? 'bg-success' :
                                                techValidation.overallScore >= 60 ? 'bg-warning' : 'bg-danger'
                                            }`}
                                            style={{ width: `${techValidation.overallScore}%` }}
                                        />
                                    </div>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Validation Status
                                    </span>
                                    <div className="mt-2">
                                        {(() => {
                                            const badge = validationStatusBadge(techValidation.status);
                                            return (
                                                <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-control text-xs font-bold border ${badge.bg}`}>
                                                    <Icon name={badge.icon} className="w-3.5 h-3.5" />
                                                    <span>{badge.label}</span>
                                                </span>
                                            );
                                        })()}
                                    </div>
                                    <span className="text-xs text-ink-muted-text mt-2">
                                        Computed via authentic student profile & assessments
                                    </span>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Total Technologies
                                    </span>
                                    <div className="mt-2 text-3xl font-bold text-ink-primary">
                                        {techValidation.technologies?.length || 0}
                                    </div>
                                    <div className="flex gap-2 text-xs text-ink-secondary mt-2">
                                        <span className="text-success-fg font-semibold">
                                            {techValidation.technologies?.filter(t => t.suitability === 'SUITABLE').length || 0} Suitable
                                        </span>
                                        <span>•</span>
                                        <span className="text-warning-fg font-semibold">
                                            {techValidation.technologies?.filter(t => t.suitability === 'SUITABLE_WITH_IMPROVEMENT').length || 0} Impr.
                                        </span>
                                    </div>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Architectural Coverage
                                    </span>
                                    <div className="mt-2 flex flex-wrap gap-1">
                                        {Object.entries(techValidation.architecturalCoverage || techValidation.layerCoverage || {}).map(([layer, covered]) => (
                                            <span
                                                key={layer}
                                                className={`text-[11px] px-2 py-0.5 rounded font-semibold border ${
                                                    covered
                                                        ? 'bg-success-bg text-success-fg border-success/30'
                                                        : 'bg-danger-bg text-danger-fg border-danger/30 line-through'
                                                }`}
                                            >
                                                {layer}
                                            </span>
                                        ))}
                                    </div>
                                    <span className="text-xs text-ink-muted-text mt-2">
                                        Missing layers require architectural setup
                                    </span>
                                </div>
                            </div>

                            {/* Detailed Per-Technology Validation Cards */}
                            {techValidation.technologies?.length > 0 && (
                                <ChartWrapper
                                    title="Technology Compatibility Overview"
                                    subtitle="Per-technology fit scores evaluated against your assessed skills"
                                    items={techValidation.technologies.map((t) => ({
                                        label: t.technologyName,
                                        value: Math.max(0, Math.min(100, Math.round(t.compatibilityScore || 0))),
                                        text: `${t.compatibilityScore ?? 0}% (${(t.suitability || 'Checked').replace(/_/g, ' ')})`,
                                        tone: t.suitability === 'SUITABLE' ? 'success' : t.suitability === 'SUITABLE_WITH_IMPROVEMENT' ? 'warning' : 'danger',
                                    }))}
                                    valueSuffix="%"
                                    ariaLabel="Technology compatibility bar chart"
                                />
                            )}

                            <div className="bg-surface rounded-card p-6 border border-border shadow-card space-y-4">
                                <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                    <Icon name="search" className="w-4 h-4 text-primary" />
                                    <span>Detailed Technology Assessment Breakdown</span>
                                </h3>

                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                    {techValidation.technologies?.map((tech, idx) => (
                                        <div
                                            key={idx}
                                            className="p-4 rounded-card border border-border bg-surface-secondary hover:bg-surface hover:border-primary/40 transition-all shadow-card space-y-2.5 min-w-0"
                                        >
                                            <div className="flex flex-wrap items-start justify-between gap-2 min-w-0">
                                                <div className="min-w-0">
                                                    <span className="text-xs font-semibold text-primary uppercase tracking-wider">
                                                        {tech.category || tech.layer || 'Technology'}
                                                    </span>
                                                    <h4 className="text-base font-bold text-ink-primary break-words">
                                                        {tech.technologyName}
                                                    </h4>
                                                </div>
                                                <span className={`text-xs px-2.5 py-1 rounded-full font-bold border shrink-0 ${suitabilityBadge(tech.suitability)}`}>
                                                    {tech.suitability?.replace(/_/g, ' ')}
                                                </span>
                                            </div>

                                            <div className="flex items-center gap-3 text-xs text-ink-secondary">
                                                <span>Compatibility Score: <strong className="text-ink-primary">{tech.compatibilityScore}%</strong></span>
                                                {(tech.learningHoursRequired ?? tech.estimatedLearningHours) > 0 && (
                                                    <span>• Est. Learning: <strong className="text-warning-fg">+{tech.learningHoursRequired ?? tech.estimatedLearningHours}h</strong></span>
                                                )}
                                            </div>

                                            <p className="text-sm sm:text-xs text-ink-secondary leading-relaxed bg-surface p-2.5 rounded-control border border-divider">
                                                {tech.fitReason || tech.suitabilityReason}
                                            </p>

                                            {/* Prerequisites */}
                                            {tech.missingPrerequisites && tech.missingPrerequisites.length > 0 && (
                                                <div className="text-xs bg-warning-bg/80 border border-warning/30 p-2.5 rounded-control text-warning-fg space-y-1">
                                                    <span className="font-semibold block text-[11px] uppercase tracking-wider">
                                                        Missing Prerequisites:
                                                    </span>
                                                    <div className="flex flex-wrap gap-1">
                                                        {tech.missingPrerequisites.map((p, i) => (
                                                            <span key={i} className="bg-surface text-warning-fg border border-warning/30 px-2 py-0.5 rounded text-[11px] font-medium">
                                                                {p}
                                                            </span>
                                                        ))}
                                                    </div>
                                                </div>
                                            )}

                                            {/* Alternatives */}
                                            {(tech.alternatives || tech.recommendedAlternatives) && (tech.alternatives || tech.recommendedAlternatives).length > 0 && (
                                                <div className="text-xs bg-accent-soft/80 border border-primary/20 p-2.5 rounded-control text-primary space-y-1">
                                                    <span className="font-semibold block text-[11px] uppercase tracking-wider">
                                                        Recommended Alternatives:
                                                    </span>
                                                    <div className="flex flex-wrap gap-1">
                                                        {(tech.alternatives || tech.recommendedAlternatives).map((alt, i) => (
                                                            <span key={i} className="bg-surface text-primary px-2 py-0.5 rounded border border-primary/25 text-[11px] font-medium">
                                                                {alt}
                                                            </span>
                                                        ))}
                                                    </div>
                                                </div>
                                            )}
                                        </div>
                                    ))}
                                </div>
                            </div>

                            {/* Recommendations & Action Plan */}
                            {techValidation.recommendations && techValidation.recommendations.length > 0 && (
                                <div className="bg-surface rounded-card p-6 border border-border shadow-card space-y-3">
                                    <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                        <Icon name="clipboardCheck" className="w-4 h-4 text-primary" />
                                        <span>Architectural Recommendations & Skill Bridging</span>
                                    </h3>
                                    <ul className="space-y-2">
                                        {techValidation.recommendations.map((rec, i) => (
                                            <li key={i} className="text-sm text-ink-secondary flex items-start gap-2 bg-accent-soft/50 p-3 rounded-control border border-primary/15">
                                                <span className="text-primary font-bold">•</span>
                                                <span>{rec}</span>
                                            </li>
                                        ))}
                                    </ul>
                                </div>
                            )}
                        </>
                    ) : (
                        <div className="bg-surface rounded-card p-12 text-center border border-border shadow-card space-y-4">
                            <div className="mx-auto w-12 h-12 rounded-full bg-surface-subtle text-ink-secondary flex items-center justify-center"><Icon name="wrench" className="w-6 h-6" /></div>
                            <h3 className="text-lg font-bold text-ink-primary">
                                No Technology Validation Recorded Yet
                            </h3>
                            <p className="text-sm text-ink-secondary max-w-md mx-auto">
                                Validate the selected project's tech stack to detect skill discrepancies, missing prerequisites, architectural layer coverage, and obtain realistic learning curve buffers.
                            </p>
                            <button
                                onClick={() => handleValidateTechStack()}
                                disabled={actionLoading || !selectedProjectId}
                                className="min-h-[44px] px-5 py-2.5 bg-primary hover:bg-primary-hover disabled:bg-surface-subtle text-ink-on-dark text-sm font-semibold rounded-control shadow-card transition-colors cursor-pointer"
                            >
                                {actionLoading ? 'Validating...' : 'Validate Tech Stack Now'}
                            </button>
                        </div>
                    )}

                    {/* Interactive Stack Tester / What-If Evaluator */}
                    <div className="bg-surface-secondary rounded-card p-6 border border-border shadow-card space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="wrench" className="w-4 h-4 text-primary" />
                            <span>Interactive What-If Stack Evaluator</span>
                        </h3>
                        <p className="text-sm sm:text-xs text-ink-secondary">
                            Want to test an alternative architecture (e.g., adding Redis, Docker, Flutter, PostgreSQL)? Enter comma-separated technologies below to evaluate compatibility against your profile.
                        </p>
                        <form onSubmit={handleCustomTechValidation} className="flex flex-col sm:flex-row gap-3 pt-2">
                            <input
                                id="custom-tech-stack"
                                aria-label="Custom technology stack (comma-separated)"
                                type="text"
                                value={customTechInput}
                                onChange={(e) => setCustomTechInput(e.target.value)}
                                placeholder="e.g. React, Spring Boot, PostgreSQL, Docker, TensorFlow"
                                className="flex-1 min-h-[44px] bg-surface border border-input-border rounded-control px-3 py-2 text-base sm:text-sm text-ink-primary focus:ring-2 focus:ring-primary focus:border-primary"
                            />
                            <button
                                type="submit"
                                disabled={actionLoading || !customTechInput.trim()}
                                className="min-h-[44px] px-4 py-2 bg-primary hover:bg-primary-hover disabled:bg-surface-subtle text-ink-on-dark text-sm font-semibold rounded-control shadow-card whitespace-nowrap transition-colors cursor-pointer"
                            >
                                Evaluate Custom Stack
                            </button>
                        </form>
                    </div>
                </div>
            )}

            {/* ─── TAB 2: EFFORT & TIME ESTIMATION ─── */}
            {activeTab === 'effort_estimation' && (
                <div className="space-y-6">
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                            <div className="min-w-0 space-y-1">
                                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                    <Icon name="clock" className="w-3.5 h-3.5 text-accent" />
                                    <span>Effort Engine</span>
                                </span>
                                <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark mt-1.5">
                                    Effort &amp; Duration Estimation Workbench
                                </h2>
                                <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                                    Algorithmic estimation based on requirements count, architectural complexity, learning curve buffers from Tech Stack Check, and Brooks&apos; law team capacity factor.
                                </p>
                            </div>
                            {effortEstimation && (
                                <div className="shrink-0 bg-sidebar-hover border border-white/10 rounded-card px-4 py-3 text-left sm:text-right">
                                    <span className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark font-semibold block">
                                        Target Completion
                                    </span>
                                    <span className="text-lg font-extrabold text-ink-on-dark">
                                        {effortEstimation.estimatedCompletionDate || effortEstimation.targetCompletionDate || '—'}
                                    </span>
                                </div>
                            )}
                        </div>
                    </section>

                    {/* Parameter Controls & Form */}
                    <div className="bg-surface rounded-card p-6 border border-border shadow-card space-y-4">
                        <form onSubmit={handleCalculateEffort} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                            <div>
                                <label htmlFor="effort-weekly-hours" className="block text-sm sm:text-xs font-semibold text-ink-primary mb-1">
                                    Weekly Availability (Hours/Week):
                                </label>
                                <input
                                    id="effort-weekly-hours"
                                    type="number"
                                    min="2"
                                    max="80"
                                    step="1"
                                    value={effortParams.weeklyHours}
                                    onChange={(e) => setEffortParams({ ...effortParams, weeklyHours: e.target.value })}
                                    className="w-full min-h-[44px] bg-surface border border-input-border rounded-control px-3 py-2 text-base sm:text-sm text-ink-primary focus:ring-2 focus:ring-primary"
                                />
                                <span className="text-[11px] text-ink-muted-text mt-1 block">Hours student/team can dedicate</span>
                            </div>

                            <div>
                                <label htmlFor="effort-team-size" className="block text-sm sm:text-xs font-semibold text-ink-primary mb-1">
                                    Team Size (Persons):
                                </label>
                                <input
                                    id="effort-team-size"
                                    type="number"
                                    min="1"
                                    max="10"
                                    step="1"
                                    value={effortParams.teamSize}
                                    onChange={(e) => setEffortParams({ ...effortParams, teamSize: e.target.value })}
                                    className="w-full min-h-[44px] bg-surface border border-input-border rounded-control px-3 py-2 text-base sm:text-sm text-ink-primary focus:ring-2 focus:ring-primary"
                                />
                                <span className="text-[11px] text-ink-muted-text mt-1 block">Capacity factor: (team)^0.85</span>
                            </div>

                            <div>
                                <label htmlFor="effort-complexity" className="block text-sm sm:text-xs font-semibold text-ink-primary mb-1">
                                    Complexity Override (Optional):
                                </label>
                                <select
                                    id="effort-complexity"
                                    value={effortParams.complexity}
                                    onChange={(e) => setEffortParams({ ...effortParams, complexity: e.target.value })}
                                    className="w-full min-h-[44px] bg-surface border border-input-border rounded-control px-3 py-2 text-base sm:text-sm text-ink-primary focus:ring-2 focus:ring-primary"
                                >
                                    <option value="">Default (From Project)</option>
                                    <option value="EASY">EASY / LOW (1.0x multiplier)</option>
                                    <option value="MEDIUM">MEDIUM (1.25x multiplier)</option>
                                    <option value="COMPLEX">COMPLEX / HIGH (1.6x multiplier)</option>
                                    <option value="ADVANCED">ADVANCED / VERY_HIGH (2.1x multiplier)</option>
                                </select>
                                <span className="text-[11px] text-ink-muted-text mt-1 block">Multiplies baseline feature hours</span>
                            </div>

                            <div className="flex items-end">
                                <button
                                    type="submit"
                                    disabled={actionLoading || !selectedProjectId}
                                    className="w-full min-h-[44px] py-2 px-4 bg-primary hover:bg-primary-hover disabled:bg-surface-subtle text-ink-on-dark text-sm font-semibold rounded-control shadow-card transition-colors flex items-center justify-center gap-2 cursor-pointer focus-visible:outline-2 focus-visible:outline-primary"
                                >
                                    {actionLoading ? 'Calculating...' : 'Recalculate Effort'}
                                </button>
                            </div>
                        </form>
                    </div>

                    {effortEstimation ? (
                        <>
                            {/* Summary Metrics Cards */}
                            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Total Estimated Effort
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className="text-4xl font-extrabold text-primary">
                                            {effortEstimation.totalEstimatedHours}
                                        </span>
                                        <span className="text-sm font-semibold text-ink-secondary">hours</span>
                                    </div>
                                    <div className="text-xs text-ink-secondary mt-2">
                                        Range: <strong className="text-success-fg">{effortEstimation.optimisticHours}h</strong> (opt.) – <strong className="text-danger-fg">{effortEstimation.pessimisticHours}h</strong> (pess.)
                                    </div>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Projected Duration
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className="text-4xl font-extrabold text-info-fg">
                                            {effortEstimation.estimatedDurationWeeks}
                                        </span>
                                        <span className="text-sm font-semibold text-ink-secondary">weeks</span>
                                    </div>
                                    <div className="text-xs text-ink-secondary mt-2">
                                        Capacity factor: {effortEstimation.teamCapacityFactor || 1.0}x ({effortParams.weeklyHours}h/wk, team {effortParams.teamSize})
                                    </div>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Target Completion Date
                                    </span>
                                    <div className="mt-2">
                                        <span className="text-2xl font-extrabold text-ink-primary">
                                            {effortEstimation.estimatedCompletionDate || effortEstimation.targetCompletionDate || '—'}
                                        </span>
                                    </div>
                                    <div className="text-xs text-ink-secondary mt-2">
                                        Calculated from today + {effortEstimation.estimatedDurationWeeks} weeks
                                    </div>
                                </div>

                                <div className="bg-surface p-5 rounded-card border border-border shadow-card flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-ink-muted-text uppercase tracking-wider">
                                        Identified Delay Factors
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className={`text-4xl font-extrabold ${
                                            (effortEstimation.delayFactors?.length || 0) > 2 ? 'text-warning-fg' : 'text-success-fg'
                                        }`}>
                                            {effortEstimation.delayFactors?.length || 0}
                                        </span>
                                        <span className="text-sm font-semibold text-ink-secondary">factors</span>
                                    </div>
                                    <div className="text-xs text-ink-secondary mt-2">
                                        Requires risk mitigation in Risk Center
                                    </div>
                                </div>
                            </div>

                            {/* 7-Stage Effort Breakdown */}
                            {(effortEstimation.phases || effortEstimation.phaseBreakdown || []).length > 0 && (
                                <ChartWrapper
                                    title="Effort Allocation by Lifecycle Stage"
                                    subtitle="Share of estimated engineering hours across all stages"
                                    items={(effortEstimation.phases || effortEstimation.phaseBreakdown || []).map((phase, idx) => ({
                                        label: `0${idx + 1} · ${phase.phaseName}`,
                                        value: Math.round(phase.percentage ?? phase.percentageOfTotal ?? 0),
                                        text: `${phase.estimatedHours}h (${phase.percentage ?? phase.percentageOfTotal}%)`,
                                        tone: 'primary',
                                    }))}
                                    valueSuffix="%"
                                    ariaLabel="Lifecycle effort allocation"
                                />
                            )}

                            <div className="bg-surface rounded-card p-6 border border-border shadow-card space-y-4">
                                <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                    <Icon name="layers" className="w-4 h-4 text-primary" />
                                    <span>7-Stage Engineering Lifecycle Effort Breakdown</span>
                                </h3>

                                <div className="space-y-4">
                                    {(effortEstimation.phases || effortEstimation.phaseBreakdown || []).map((phase, idx) => (
                                        <div key={idx} className="p-4 rounded-card border border-border bg-surface-secondary hover:bg-surface hover:border-primary/30 transition-all space-y-2">
                                            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-1 text-sm">
                                                <div className="flex items-center gap-2">
                                                    <span className="w-6 h-6 rounded-full bg-accent-soft text-primary flex items-center justify-center text-xs font-bold">
                                                        {idx + 1}
                                                    </span>
                                                    <span className="font-bold text-ink-primary">
                                                        {phase.phaseName}
                                                    </span>
                                                </div>
                                                <div className="flex items-center gap-3 text-xs">
                                                    <span className="font-bold text-primary">{phase.estimatedHours} hours</span>
                                                    <span className="text-ink-muted-text">({phase.percentage ?? phase.percentageOfTotal}%)</span>
                                                </div>
                                            </div>

                                            {/* Progress Bar */}
                                            <div className="w-full bg-surface-subtle rounded-full h-2 overflow-hidden">
                                                <div
                                                    className="bg-accent h-full rounded-full transition-all duration-500"
                                                    style={{ width: `${Math.min((phase.percentage ?? phase.percentageOfTotal ?? 0) * 3, 100)}%` }}
                                                />
                                            </div>

                                            {/* Description or Key Deliverables */}
                                            {phase.description && (
                                                <p className="text-sm sm:text-xs text-ink-secondary pt-0.5">{phase.description}</p>
                                            )}
                                            {phase.keyTasks && phase.keyTasks.length > 0 && (
                                                <div className="flex flex-wrap gap-1.5 pt-1">
                                                    {phase.keyTasks.map((task, tIdx) => (
                                                        <span key={tIdx} className="text-[11px] bg-surface border border-border text-ink-secondary px-2 py-0.5 rounded">
                                                            {task}
                                                        </span>
                                                    ))}
                                                </div>
                                            )}
                                        </div>
                                    ))}
                                </div>
                            </div>

                            {/* Delay Factors & Risk Mitigations */}
                            {effortEstimation.delayFactors && effortEstimation.delayFactors.length > 0 && (
                                <div className="bg-surface rounded-card p-6 border border-border shadow-card space-y-4">
                                    <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                        <Icon name="alertTriangle" className="w-4 h-4 text-warning-fg" />
                                        <span>Identified Delay Factors & Recommended Mitigations</span>
                                    </h3>

                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        {effortEstimation.delayFactors.map((df, idx) => (
                                            <div
                                                key={idx}
                                                className="p-4 rounded-card border border-border bg-warning-bg/30 hover:bg-surface hover:border-warning/40 transition-all space-y-2"
                                            >
                                                <div className="flex items-start justify-between gap-2">
                                                    <h4 className="text-sm font-bold text-ink-primary">
                                                        {df.factorTitle || df.factorName}
                                                    </h4>
                                                    <span className={`text-[11px] px-2 py-0.5 rounded font-bold border ${delaySeverityBadge(df.severity)}`}>
                                                        {df.severity}
                                                    </span>
                                                </div>
                                                <p className="text-sm sm:text-xs text-ink-secondary">
                                                    {df.explanation || df.description}
                                                </p>
                                                <div className="text-xs bg-surface p-2.5 rounded-control border border-warning/30 text-warning-fg">
                                                    <strong className="block text-[11px] uppercase tracking-wider text-warning-fg mb-0.5">
                                                        Mitigation Strategy:
                                                    </strong>
                                                    {df.mitigationTip || df.mitigationSuggestion}
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                </div>
                            )}

                            {/* Assumptions & No-Requirements Disclosure */}
                            {(effortEstimation.noRequirements || effortEstimation.actualRequirementCount === 0) && (
                                <div className="bg-warning-bg border border-warning/30 rounded-card p-4 text-xs text-warning-fg">
                                    <strong>No requirements recorded:</strong> 0 formal project requirements exist yet for this project, so no requirement count was assumed. The minimum 80h capstone baseline floor and technology learning buffer apply. Add requirements in Traceability for requirement-driven sizing.
                                </div>
                            )}
                            {effortEstimation.assumptions && effortEstimation.assumptions.length > 0 && (
                                <div className="bg-surface-secondary rounded-card p-5 border border-border text-xs text-ink-secondary space-y-2">
                                    <h4 className="font-bold text-ink-primary uppercase tracking-wider text-[11px]">
                                        Estimation Assumptions & Transparent Logic:
                                    </h4>
                                    {Array.isArray(effortEstimation.assumptions) ? (
                                        <ul className="list-disc pl-5 space-y-1 text-sm sm:text-xs">
                                            {effortEstimation.assumptions.map((assump, i) => (
                                                <li key={i}>{assump}</li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="leading-relaxed text-sm sm:text-xs">{effortEstimation.assumptions}</p>
                                    )}
                                </div>
                            )}
                        </>
                    ) : (
                        <div className="bg-surface rounded-card p-12 text-center border border-border shadow-card space-y-4">
                            <div className="mx-auto w-12 h-12 rounded-full bg-surface-subtle text-ink-secondary flex items-center justify-center"><Icon name="clock" className="w-6 h-6" /></div>
                            <h3 className="text-lg font-bold text-ink-primary">
                                No Effort Estimation Calculated Yet
                            </h3>
                            <p className="text-sm text-ink-secondary max-w-md mx-auto">
                                Calculate realistic effort hours, lifecycle phases, and project completion dates tailored to your available hours and project features.
                            </p>
                            <button
                                onClick={handleCalculateEffort}
                                disabled={actionLoading || !selectedProjectId}
                                className="px-5 py-2.5 bg-primary hover:bg-primary-hover disabled:bg-surface-subtle text-ink-on-dark text-sm font-semibold rounded-control shadow-card transition-colors cursor-pointer"
                            >
                                {actionLoading ? 'Calculating...' : 'Calculate Effort Estimation'}
                            </button>
                        </div>
                    )}
                </div>
            )}

            {/* ─── TAB 3: PERSONALIZED ROADMAP ─── */}
            {activeTab === 'roadmap' && (() => {
                const normalizedQuery = taskQuery.trim().toLowerCase();
                const filterTask = (task) => {
                    if (taskStatusFilter !== 'ALL' && (task.status || 'NOT_STARTED') !== taskStatusFilter) return false;
                    if (taskPriorityFilter !== 'ALL' && (task.priority || 'MEDIUM') !== taskPriorityFilter) return false;
                    if (normalizedQuery) {
                        const haystack = `${task.title || ''} ${task.description || ''} ${task.phaseCategory || ''} ${task.requiredSkills || ''}`.toLowerCase();
                        if (!haystack.includes(normalizedQuery)) return false;
                    }
                    return true;
                };
                const hasActiveTaskFilter = Boolean(normalizedQuery || taskStatusFilter !== 'ALL' || taskPriorityFilter !== 'ALL');
                const milestoneChartItems = (roadmap?.milestones || []).map((m, idx) => {
                    const mTasks = m.tasks || [];
                    const mDone = mTasks.filter((t) => t.status === 'COMPLETED').length;
                    const pct = mTasks.length > 0 ? Math.round((mDone / mTasks.length) * 100) : (m.status === 'COMPLETED' ? 100 : 0);
                    return {
                        label: `M${idx + 1} · ${m.title}`,
                        value: pct,
                        text: `${mDone}/${mTasks.length} tasks (${pct}%)`,
                        tone: pct === 100 ? 'success' : pct > 0 ? 'primary' : 'neutral',
                    };
                });

                return (
                <div className="space-y-6">
                    {/* Action & Control Bar */}
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6 flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
                        <div className="min-w-0 space-y-1">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                <Icon name="map" className="w-3.5 h-3.5 text-accent" />
                                <span>Execution Schedule</span>
                            </span>
                            <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words mt-1.5">
                                {currentProject?.title || currentProject?.projectTitle || 'Personalized Engineering Roadmap'}
                            </h2>
                            <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                                Granular milestones and actionable tasks mapped directly into Execution tracking.
                            </p>
                        </div>

                        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
                            <button
                                type="button"
                                onClick={handleRecalculateRoadmap}
                                disabled={actionLoading || !selectedProjectId || !roadmap}
                                className="min-h-[44px] px-3.5 py-2 bg-sidebar-hover hover:bg-sidebar-active border border-white/15 disabled:opacity-50 text-ink-on-dark text-sm sm:text-xs font-semibold rounded-control transition-colors flex items-center gap-1.5 whitespace-nowrap cursor-pointer focus-visible:outline-2 focus-visible:outline-accent"
                            >
                                <Icon name="refresh" className="w-3.5 h-3.5" />
                                <span>Recalculate Schedule</span>
                            </button>
                            <button
                                type="button"
                                onClick={handleGenerateRoadmap}
                                disabled={actionLoading || !selectedProjectId}
                                className="min-h-[44px] px-4 py-2 bg-primary hover:bg-primary-hover disabled:opacity-50 text-ink-on-dark text-sm sm:text-xs font-semibold rounded-control transition-colors flex items-center gap-1.5 whitespace-nowrap cursor-pointer focus-visible:outline-2 focus-visible:outline-accent"
                            >
                                <Icon name="cpu" className="w-4 h-4" />
                                <span>{roadmap ? 'Re-Generate Roadmap' : 'Generate Fresh Roadmap'}</span>
                            </button>
                        </div>
                    </section>

                    {roadmap ? (
                        <>
                            {/* Summary KPI Strip */}
                            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                                <KpiCard
                                    icon="flag"
                                    label="Milestones"
                                    value={`${completedMilestonesTotal} / ${totalMilestonesTotal}`}
                                    sub={roadmapStatusBadge(roadmap.overallStatus).label}
                                    tone="primary"
                                />
                                <KpiCard
                                    icon="clipboardCheck"
                                    label="Tasks"
                                    value={`${completedTasksTotal} / ${totalTasksTotal}`}
                                    sub={`${Math.round(roadmap.completionPercentage ?? roadmap.overallCompletionPercentage ?? 0)}% overall completion`}
                                    tone="success"
                                />
                                <KpiCard
                                    icon="trendingUp"
                                    label="Effort Logged"
                                    value={`${roadmap.totalLoggedHours ?? roadmap.actualHoursSpent ?? 0}h`}
                                    sub={`of ${roadmap.totalEstimatedHours || 0}h estimated`}
                                    tone="info"
                                />
                                <KpiCard
                                    icon="clock"
                                    label="Target Date"
                                    value={roadmap.projectedCompletionDate || roadmap.targetCompletionDate || 'Pending'}
                                    sub={roadmap.domainTemplateApplied || 'Schedule timeline'}
                                    tone="warning"
                                />
                            </div>

                            {/* Milestone Timeline Progress Chart */}
                            {milestoneChartItems.length > 0 && (
                                <ChartWrapper
                                    title="Milestone Progress Timeline"
                                    subtitle="Task completion across sequenced engineering milestones"
                                    items={milestoneChartItems}
                                    valueSuffix="%"
                                    ariaLabel="Milestone progress bar chart"
                                />
                            )}

                            {/* Roadmap Status Banner */}
                            <div className="bg-surface rounded-card p-5 sm:p-6 border border-border shadow-card space-y-4">
                                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                                    <div className="flex flex-wrap items-center gap-3 min-w-0">
                                        {(() => {
                                            const badge = roadmapStatusBadge(roadmap.overallStatus);
                                            return (
                                                <div className={`px-4 py-1.5 rounded-control font-extrabold text-sm flex items-center gap-2 shadow-card ${badge.bg}`}>
                                                    <Icon name={badge.icon} className="w-3.5 h-3.5" />
                                                    <span>{badge.label}</span>
                                                </div>
                                            );
                                        })()}
                                        <div className="text-xs text-ink-secondary min-w-0">
                                            Target Completion: <strong className="text-ink-primary">{roadmap.projectedCompletionDate || roadmap.targetCompletionDate || 'Pending'}</strong>
                                            {roadmap.domainTemplateApplied && (
                                                <span className={`ml-2 inline-block px-2 py-0.5 rounded-full text-[11px] font-semibold border ${roadmap.genericFallbackUsed ? 'bg-warning-bg text-warning-fg border-warning/30' : 'bg-accent-soft text-primary border-primary/20'}`}>
                                                    {roadmap.domainTemplateApplied}
                                                </span>
                                            )}
                                        </div>
                                    </div>
                                    <div className="flex flex-wrap gap-2 shrink-0">
                                        <Button variant="outline" size="sm" className="min-h-[44px] sm:min-h-[36px]" onClick={() => setAllMilestonesExpanded(true)}>
                                            Expand All
                                        </Button>
                                        <Button variant="outline" size="sm" className="min-h-[44px] sm:min-h-[36px]" onClick={() => setAllMilestonesExpanded(false)}>
                                            Collapse All
                                        </Button>
                                    </div>
                                </div>

                                {roadmap.effortAssumptions && (
                                    <div className="bg-surface-secondary border border-border rounded-control p-3 text-sm sm:text-xs text-ink-secondary space-y-1 break-words">
                                        <p>{roadmap.effortAssumptions}</p>
                                    </div>
                                )}

                                {/* Progress Bar */}
                                <div className="space-y-1">
                                    <div className="flex justify-between text-xs font-semibold">
                                        <span className="text-ink-secondary">Overall Roadmap Completion</span>
                                        <span className="text-primary">{Math.round(roadmap.completionPercentage ?? roadmap.overallCompletionPercentage ?? 0)}%</span>
                                    </div>
                                    <div className="w-full bg-surface-subtle rounded-full h-3 overflow-hidden">
                                        <div
                                            className="bg-accent h-full rounded-full transition-all"
                                            style={{ width: `${Math.min(roadmap.completionPercentage ?? roadmap.overallCompletionPercentage ?? 0, 100)}%` }}
                                        />
                                    </div>
                                </div>

                                {(roadmap.noRequirements || roadmap.actualRequirementCount === 0) && (
                                    <div className="bg-warning-bg border border-warning/30 rounded-card p-3 text-xs text-warning-fg">
                                        <strong>No requirements recorded:</strong> Roadmap effort aligns with the minimum baseline floor until formal requirements are added.
                                    </div>
                                )}

                                {/* Next Actionable Task Highlight */}
                                {roadmap.nextActionableTask && (
                                    <div className="bg-accent-soft/75 border border-primary/20 rounded-card p-4 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
                                        <div className="min-w-0">
                                            <span className="text-[11px] font-bold text-primary uppercase tracking-wider block">
                                                Next Recommended Action
                                            </span>
                                            <h4 className="text-sm font-bold text-ink-primary mt-0.5 break-words">
                                                {roadmap.nextActionableTask.title}
                                            </h4>
                                            <p className="text-sm sm:text-xs text-ink-secondary mt-0.5 break-words">
                                                {roadmap.nextActionableTask.description}
                                            </p>
                                        </div>
                                        <div className="flex items-center gap-2 shrink-0">
                                            <Link
                                                to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                                                className={buttonClasses({ variant: 'primary', size: 'md', className: 'min-h-[44px] whitespace-nowrap' })}
                                            >
                                                Manage tasks and log effort →
                                            </Link>
                                        </div>
                                    </div>
                                )}
                            </div>

                            {/* Task Search & Filters */}
                            <Card padding="sm">
                                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 items-end">
                                    <Input
                                        label="Search tasks & deliverables"
                                        type="search"
                                        placeholder="Filter by title, skill, category..."
                                        value={taskQuery}
                                        onChange={(e) => setTaskQuery(e.target.value)}
                                        containerClassName="sm:col-span-2"
                                    />
                                    <Select
                                        label="Task Status"
                                        value={taskStatusFilter}
                                        onChange={(e) => setTaskStatusFilter(e.target.value)}
                                    >
                                        <option value="ALL">All Statuses</option>
                                        <option value="NOT_STARTED">Not Started</option>
                                        <option value="IN_PROGRESS">In Progress</option>
                                        <option value="COMPLETED">Completed</option>
                                        <option value="BLOCKED">Blocked</option>
                                    </Select>
                                    <Select
                                        label="Priority"
                                        value={taskPriorityFilter}
                                        onChange={(e) => setTaskPriorityFilter(e.target.value)}
                                    >
                                        <option value="ALL">All Priorities</option>
                                        <option value="CRITICAL">Critical</option>
                                        <option value="HIGH">High</option>
                                        <option value="MEDIUM">Medium</option>
                                        <option value="LOW">Low</option>
                                    </Select>
                                </div>
                            </Card>

                            {/* 6 Milestone Cards with Granular Tasks */}
                            <div className="space-y-4">
                                {roadmap.milestones?.map((milestone, mIdx) => {
                                    const isExpanded = expandedMilestones[milestone.id];
                                    const allTasks = milestone.tasks || [];
                                    const tasks = hasActiveTaskFilter ? allTasks.filter(filterTask) : allTasks;
                                    const completedTasks = allTasks.filter(t => t.status === 'COMPLETED').length;
                                    const progressPercent = allTasks.length > 0 ? Math.round((completedTasks / allTasks.length) * 100) : 0;

                                    return (
                                        <div
                                            key={milestone.id || mIdx}
                                            className="bg-surface rounded-card border border-border shadow-card overflow-hidden transition-all"
                                        >
                                            {/* Milestone Header */}
                                            <button
                                                type="button"
                                                aria-expanded={Boolean(isExpanded)}
                                                onClick={() => toggleMilestoneExpand(milestone.id)}
                                                className="w-full text-left p-5 min-h-[44px] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 cursor-pointer hover:bg-surface-secondary transition-colors focus-visible:outline-2 focus-visible:outline-primary"
                                            >
                                                <div className="flex items-start gap-3 min-w-0">
                                                    <span className="w-8 h-8 rounded-control bg-accent-soft border border-primary/20 text-primary flex items-center justify-center text-sm font-extrabold flex-shrink-0 mt-0.5">
                                                        M{mIdx + 1}
                                                    </span>
                                                    <div className="min-w-0">
                                                        <div className="flex flex-wrap items-center gap-2 min-w-0">
                                                            <h3 className="text-base font-bold text-ink-primary break-words">
                                                                {milestone.title}
                                                            </h3>
                                                            <span className={`text-[11px] px-2.5 py-0.5 rounded-full font-bold border shrink-0 ${taskStatusBadge(milestone.status)}`}>
                                                                {milestone.status}
                                                            </span>
                                                        </div>
                                                        <p className="text-sm sm:text-xs text-ink-secondary mt-1 max-w-2xl break-words">
                                                            {milestone.description || milestone.deliverables}
                                                        </p>
                                                    </div>
                                                </div>

                                                <div className="flex items-center gap-4 text-xs flex-shrink-0">
                                                    <div className="text-left sm:text-right">
                                                        <span className="text-ink-muted-text block text-[11px]">Due Date</span>
                                                        <span className="font-semibold text-ink-primary">{milestone.dueDate || '—'}</span>
                                                    </div>
                                                    <div className="text-left sm:text-right">
                                                        <span className="text-ink-muted-text block text-[11px]">Progress</span>
                                                        <span className="font-bold text-primary">{progressPercent}%</span>
                                                    </div>
                                                    <Icon name={isExpanded ? 'chevronUp' : 'chevronDown'} className="w-4 h-4 text-ink-muted-text" />
                                                </div>
                                            </button>

                                            {/* Tasks List (Collapsible) */}
                                            {isExpanded && (
                                                <div className="border-t border-divider bg-surface-secondary p-5 space-y-3">
                                                    <div className="flex justify-between items-center text-xs font-semibold text-ink-muted-text uppercase tracking-wider pb-1">
                                                        <span>
                                                            Granular Engineering Tasks ({tasks.length}{hasActiveTaskFilter ? ` of ${allTasks.length}` : ''})
                                                        </span>
                                                        <span>Execution Task</span>
                                                    </div>

                                                    {tasks.length > 0 ? (
                                                        <div className="space-y-2.5">
                                                            {tasks.map((task) => (
                                                                <div
                                                                    key={task.id}
                                                                    className="bg-surface p-4 rounded-card border border-border hover:border-primary/40 transition-all shadow-card flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3"
                                                                >
                                                                    <div className="space-y-1.5 flex-1 min-w-0">
                                                                        <div className="flex flex-wrap items-center gap-2 min-w-0">
                                                                            <h4 className="text-sm font-bold text-ink-primary break-words">
                                                                                {task.title}
                                                                            </h4>
                                                                            <span className={`text-[11px] px-2 py-0.5 rounded font-bold border ${taskStatusBadge(task.status)}`}>
                                                                                {task.status}
                                                                            </span>
                                                                            <span className={`text-[11px] px-2 py-0.5 rounded font-semibold border ${priorityBadge(task.priority)}`}>
                                                                                {task.priority}
                                                                            </span>
                                                                            {task.phaseCategory && (
                                                                                <span className="text-[11px] bg-surface-subtle text-ink-secondary px-2 py-0.5 rounded border border-border font-medium">
                                                                                    {task.phaseCategory}
                                                                                </span>
                                                                            )}
                                                                            {task.isBlocked && (
                                                                                <span className="text-[11px] bg-danger-bg text-danger-fg px-2 py-0.5 rounded border border-danger/30 font-bold flex items-center gap-1">
                                                                                    <span>Blocked</span>
                                                                                </span>
                                                                            )}
                                                                        </div>

                                                                        <p className="text-sm sm:text-xs text-ink-secondary break-words">
                                                                            {task.description}
                                                                        </p>

                                                                        {task.isBlocked && task.blockerReason && (
                                                                            <div className="text-xs bg-danger-bg text-danger-fg p-2 rounded border border-danger/30 break-words">
                                                                                <strong>Blocker:</strong> {task.blockerReason}
                                                                            </div>
                                                                        )}

                                                                        <div className="flex flex-wrap items-center gap-3 text-xs text-ink-secondary pt-1">
                                                                            <span>Due: <strong className="text-ink-primary">{task.dueDate || '—'}</strong></span>
                                                                            <span>Est: <strong className="text-ink-primary">{task.estimatedHours || 0}h</strong></span>
                                                                            <span>Logged: <strong className="text-primary">{task.actualHours || 0}h</strong></span>

                                                                            {task.requiredSkills && (
                                                                                <div className="flex flex-wrap items-center gap-1 min-w-0">
                                                                                    <span className="text-ink-muted-text">Skills:</span>
                                                                                    <span className="text-primary bg-accent-soft px-1.5 py-0.5 rounded text-[11px] font-medium break-words">
                                                                                        {task.requiredSkills}
                                                                                    </span>
                                                                                </div>
                                                                            )}
                                                                        </div>
                                                                    </div>

                                                                    {/* Link to Execution for Task updates */}
                                                                    <div className="flex items-center flex-shrink-0 self-end sm:self-center">
                                                                        <Link
                                                                            to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                                                                            className="inline-flex items-center min-h-[44px] sm:min-h-[38px] px-3 py-2 sm:py-1.5 bg-accent-soft hover:bg-brand-100 text-primary border border-primary/25 text-sm sm:text-xs font-semibold rounded-control transition-colors whitespace-nowrap"
                                                                        >
                                                                            Manage tasks and log effort →
                                                                        </Link>
                                                                    </div>
                                                                </div>
                                                            ))}
                                                        </div>
                                                    ) : (
                                                        <div className="text-xs text-ink-muted-text text-center py-4 bg-surface rounded-control border border-dashed border-border space-y-2">
                                                            <p>
                                                                {hasActiveTaskFilter
                                                                    ? 'No tasks in this milestone match the current search/filter criteria.'
                                                                    : 'No tasks generated under this milestone yet.'}
                                                            </p>
                                                            {hasActiveTaskFilter && (
                                                                <Button
                                                                    variant="outline"
                                                                    size="sm"
                                                                    onClick={() => {
                                                                        setTaskQuery('');
                                                                        setTaskStatusFilter('ALL');
                                                                        setTaskPriorityFilter('ALL');
                                                                    }}
                                                                >
                                                                    Clear Filters
                                                                </Button>
                                                            )}
                                                        </div>
                                                    )}
                                                </div>
                                            )}
                                        </div>
                                    );
                                })}
                            </div>
                        </>
                    ) : (
                        <div className="bg-surface rounded-card p-12 text-center border border-border shadow-card space-y-4">
                            <div className="mx-auto w-12 h-12 rounded-full bg-surface-subtle text-ink-secondary flex items-center justify-center"><Icon name="map" className="w-6 h-6" /></div>
                            <h3 className="text-lg font-bold text-ink-primary">
                                No Engineering Roadmap Generated Yet
                            </h3>
                            <p className="text-sm text-ink-secondary max-w-md mx-auto">
                                Generate your personalized engineering roadmap to break down your project into 6 standard milestones and granular tasks, integrated with Execution and Risk Center scoring.
                            </p>
                            <button
                                type="button"
                                onClick={handleGenerateRoadmap}
                                disabled={actionLoading || !selectedProjectId}
                                className="min-h-[44px] px-5 py-2.5 bg-primary hover:bg-primary-hover disabled:bg-surface-subtle text-ink-on-dark text-sm font-semibold rounded-control shadow-card transition-colors cursor-pointer"
                            >
                                {actionLoading ? 'Generating...' : 'Generate Roadmap Now'}
                            </button>
                        </div>
                    )}
                </div>
                );
            })()}

            {/* ─── TAB 4: INTEGRATED ARCHITECTURE VIEW ─── */}
            {activeTab === 'pipeline_view' && (
                <div className="bg-surface rounded-card p-6 md:p-8 border border-border shadow-card space-y-6">
                    <div>
                        <h2 className="text-lg font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="cpu" className="w-4 h-4 text-primary" />
                            <span>Integrated ProjectGuard Engineering Intelligence Pipeline</span>
                        </h2>
                        <p className="text-xs text-ink-secondary mt-1">
                            How Tech Validation, Effort Estimation, and Roadmap Generation connect with verified datasets, ML feasibility, and Execution Risk tracking.
                        </p>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                        {/* Step 1 */}
                        <div className="p-5 rounded-card border border-primary/20 bg-accent-soft/45 space-y-3">
                            <div className="w-8 h-8 rounded-control bg-primary text-ink-on-dark font-bold flex items-center justify-center text-sm">
                                01
                            </div>
                            <h3 className="text-sm font-bold text-ink-primary">
                                Tech Stack Validation
                            </h3>
                            <p className="text-xs text-ink-secondary leading-relaxed">
                                Evaluates every chosen framework against student assessment scores and profile skills. Discovers layer gaps (e.g. missing database or frontend) and produces learning curve buffers.
                            </p>
                            <div className="text-xs text-primary font-semibold bg-surface p-2 rounded border border-primary/20">
                                Output: Compatibility Score &amp; Learning Hours
                            </div>
                        </div>

                        {/* Step 2 */}
                        <div className="p-5 rounded-card border border-info/25 bg-info-bg/45 space-y-3">
                            <div className="w-8 h-8 rounded-control bg-info text-ink-on-dark font-bold flex items-center justify-center text-sm">
                                02
                            </div>
                            <h3 className="text-sm font-bold text-ink-primary">
                                Effort &amp; Time Estimation
                            </h3>
                            <p className="text-xs text-ink-secondary leading-relaxed">
                                Merges feature requirements, complexity multipliers, and learning hours with Brooks&apos; law team capacity (T^0.85) into a structured lifecycle breakdown.
                            </p>
                            <div className="text-xs text-info-fg font-semibold bg-surface p-2 rounded border border-info/25">
                                Output: Total Hours, Duration &amp; Delay Factors
                            </div>
                        </div>

                        {/* Step 3 */}
                        <div className="p-5 rounded-card border border-accent/25 bg-violet-soft/60 space-y-3">
                            <div className="w-8 h-8 rounded-control bg-accent text-ink-on-dark font-bold flex items-center justify-center text-sm">
                                03
                            </div>
                            <h3 className="text-sm font-bold text-ink-primary">
                                Personalized Roadmap
                            </h3>
                            <p className="text-xs text-ink-secondary leading-relaxed">
                                Dynamically instantiates persistent milestone and task records. Logging effort or reporting delays immediately updates the 5-dimension Risk scoring engine.
                            </p>
                            <div className="text-xs text-violet-text font-semibold bg-surface p-2 rounded border border-accent/25">
                                Output: 6 Milestones, Execution &amp; Schedule Recalc
                            </div>
                        </div>
                    </div>

                    {/* Multi-User Security & Integrity Invariants */}
                    <div className="p-5 rounded-card border border-success/30 bg-success-bg/50 text-xs text-success-fg space-y-2">
                        <h4 className="font-bold uppercase tracking-wider text-[11px] text-success-fg">
                            Security &amp; Integrity Invariants:
                        </h4>
                        <ul className="list-disc pl-5 space-y-1">
                            <li><strong>Multi-User Ownership:</strong> Students can only view, validate, calculate, and modify projects owned by their authenticated profile.</li>
                            <li><strong>Zero Mock Data:</strong> Milestones and tasks are saved directly into the database schema and power genuine execution metrics.</li>
                            <li><strong>Separation of Engines:</strong> The deterministic effort estimation engine does not replace or distort the binary feasibility ML classifier.</li>
                        </ul>
                    </div>
                </div>
            )}
            </>
            )}

            {/* Next Step Journey Card */}
            {!embedded && (
            <div className="mt-8 bg-accent-soft/75 border border-primary/20 rounded-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-primary">Next Step</p>
                    <h3 className="text-base font-bold text-ink-primary mt-0.5">Execute tasks and monitor risks</h3>
                    <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                        Manage milestones, update task progress, log hours, and track project risk mitigation actions.
                    </p>
                </div>
                <Link
                    to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                    className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
                >
                    <span>Next: Execution &amp; Risks</span>
                    <Icon name="arrowRight" className="w-4 h-4" />
                </Link>
            </div>
            )}
        </div>
    );
};

export default ProjectPlanningRoadmap;
