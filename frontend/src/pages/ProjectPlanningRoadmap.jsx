import React, { useState, useEffect, useCallback, useContext } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import techValidationService from '../services/techValidationService';
import effortEstimationService from '../services/effortEstimationService';
import roadmapService from '../services/roadmapService';
import projectRiskService from '../services/projectRiskService';
import recommendationService from '../services/recommendationService';

// ─── Status & Badge Helpers ───────────────────────────────────────────────────

const validationStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'VALIDATED':
            return {
                bg: 'bg-emerald-50 text-emerald-700 border-emerald-200',
                label: 'Validated & Architecturally Sound',
                icon: '✓'
            };
        case 'WARNING':
            return {
                bg: 'bg-amber-50 text-amber-700 border-amber-200',
                label: 'Warning: Skill or Architecture Gaps',
                icon: '⚠️'
            };
        case 'NEEDS_REVISION':
            return {
                bg: 'bg-rose-50 text-rose-700 border-rose-200',
                label: 'Needs Revision: Conflicts or Missing Layers',
                icon: '✕'
            };
        default:
            return {
                bg: 'bg-slate-50 text-slate-700 border-slate-200',
                label: 'Not Validated',
                icon: '—'
            };
    }
};

const suitabilityBadge = (suitability) => {
    switch (suitability?.toUpperCase()) {
        case 'SUITABLE':
            return 'bg-emerald-100 text-emerald-800 border-emerald-200';
        case 'SUITABLE_WITH_IMPROVEMENT':
            return 'bg-amber-100 text-amber-800 border-amber-200';
        case 'NOT_RECOMMENDED':
            return 'bg-rose-100 text-rose-800 border-rose-200';
        default:
            return 'bg-gray-100 text-gray-700 border-gray-200';
    }
};

const delaySeverityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL':
            return 'bg-red-100 text-red-800 border-red-200';
        case 'HIGH':
            return 'bg-orange-100 text-orange-800 border-orange-200';
        case 'MEDIUM':
            return 'bg-amber-100 text-amber-800 border-amber-200';
        default:
            return 'bg-emerald-100 text-emerald-800 border-emerald-200';
    }
};

const taskStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'COMPLETED':
            return 'bg-emerald-100 text-emerald-800 border-emerald-200';
        case 'IN_PROGRESS':
            return 'bg-blue-100 text-blue-800 border-blue-200';
        case 'BLOCKED':
            return 'bg-rose-100 text-rose-800 border-rose-200';
        case 'NOT_STARTED':
        default:
            return 'bg-slate-100 text-slate-700 border-slate-200';
    }
};

const priorityBadge = (priority) => {
    switch (priority?.toUpperCase()) {
        case 'CRITICAL':
            return 'bg-red-50 text-red-700 border-red-200';
        case 'HIGH':
            return 'bg-orange-50 text-orange-700 border-orange-200';
        case 'MEDIUM':
            return 'bg-blue-50 text-blue-700 border-blue-200';
        default:
            return 'bg-gray-50 text-gray-600 border-gray-200';
    }
};

const roadmapStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'ON_TRACK':
            return {
                bg: 'bg-emerald-500 text-white',
                border: 'border-emerald-500',
                label: 'On Track',
                icon: '🟢'
            };
        case 'AT_RISK':
            return {
                bg: 'bg-amber-500 text-white',
                border: 'border-amber-500',
                label: 'At Risk',
                icon: '🟡'
            };
        case 'DELAYED':
            return {
                bg: 'bg-rose-500 text-white',
                border: 'border-rose-500',
                label: 'Delayed / Behind Schedule',
                icon: '🔴'
            };
        case 'COMPLETED':
            return {
                bg: 'bg-indigo-600 text-white',
                border: 'border-indigo-600',
                label: 'Completed',
                icon: '🏆'
            };
        default:
            return {
                bg: 'bg-slate-500 text-white',
                border: 'border-slate-500',
                label: status || 'Planning',
                icon: '📋'
            };
    }
};

const ProjectPlanningRoadmap = () => {
    const { projectId: urlProjectId } = useParams();
    const navigate = useNavigate();
    const { user } = useContext(AuthContext);

    // Navigation and Project Selection
    const [projects, setProjects] = useState([]);
    const [selectedProjectId, setSelectedProjectId] = useState(urlProjectId ? Number(urlProjectId) : null);
    const [activeTab, setActiveTab] = useState('tech_validation'); // 'tech_validation' | 'effort_estimation' | 'roadmap' | 'pipeline_view'

    // Loading & Error States
    const [loadingProjects, setLoadingProjects] = useState(true);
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

    // Phase 15 Roadmap State
    const [roadmap, setRoadmap] = useState(null);
    const [expandedMilestones, setExpandedMilestones] = useState({});

    // Task Action Modals (Integrated with Phase 11)
    const [showEffortModal, setShowEffortModal] = useState(false);
    const [selectedTaskForEffort, setSelectedTaskForEffort] = useState(null);
    const [effortLogForm, setEffortLogForm] = useState({
        hoursSpent: 2.0,
        logDate: new Date().toISOString().split('T')[0],
        description: ''
    });

    const [showStatusModal, setShowStatusModal] = useState(false);
    const [selectedTaskForStatus, setSelectedTaskForStatus] = useState(null);
    const [statusUpdateForm, setStatusUpdateForm] = useState({
        status: 'IN_PROGRESS',
        isBlocked: false,
        blockerReason: ''
    });

    // ─── Fetch Projects on Mount ───────────────────────────────────────────────
    useEffect(() => {
        const fetchProjects = async () => {
            setLoadingProjects(true);
            try {
                const res = await recommendationService.getRecommendations();
                const list = res.data?.recommendations || (Array.isArray(res.data) ? res.data : []);
                setProjects(list);
                if (list.length > 0) {
                    if (!selectedProjectId) {
                        const firstId = list[0].projectId || list[0].id;
                        setSelectedProjectId(Number(firstId));
                    }
                }
            } catch (err) {
                console.error('Error fetching student projects:', err);
            } finally {
                setLoadingProjects(false);
            }
        };

        fetchProjects();
    }, [selectedProjectId]);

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
        }
    }, [selectedProjectId, loadProjectData]);

    const handleProjectChange = (e) => {
        const id = Number(e.target.value);
        setSelectedProjectId(id);
        navigate(`/roadmap/${id}`);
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
            setEffortEstimation(res);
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

    const handleOpenEffortModal = (task) => {
        setSelectedTaskForEffort(task);
        setEffortLogForm({
            hoursSpent: 2.0,
            logDate: new Date().toISOString().split('T')[0],
            description: `Worked on ${task.title}`
        });
        setShowEffortModal(true);
    };

    const handleSubmitEffort = async (e) => {
        e.preventDefault();
        if (!selectedTaskForEffort) return;
        setActionLoading(true);
        try {
            await projectRiskService.logEffort(selectedTaskForEffort.id, effortLogForm);
            setShowEffortModal(false);
            setSuccessMessage(`Logged ${effortLogForm.hoursSpent} hours on "${selectedTaskForEffort.title}"`);
            setTimeout(() => setSuccessMessage(null), 4000);
            // Refresh roadmap data
            const updatedRoadmap = await roadmapService.getRoadmap(selectedProjectId);
            setRoadmap(updatedRoadmap);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Failed to log effort.');
        } finally {
            setActionLoading(false);
        }
    };

    const handleOpenStatusModal = (task) => {
        setSelectedTaskForStatus(task);
        setStatusUpdateForm({
            status: task.status || 'IN_PROGRESS',
            isBlocked: task.isBlocked || false,
            blockerReason: task.blockerReason || ''
        });
        setShowStatusModal(true);
    };

    const handleSubmitStatus = async (e) => {
        e.preventDefault();
        if (!selectedTaskForStatus) return;
        setActionLoading(true);
        try {
            await projectRiskService.updateTask(selectedTaskForStatus.id, {
                title: selectedTaskForStatus.title,
                description: selectedTaskForStatus.description,
                priority: selectedTaskForStatus.priority,
                estimatedHours: selectedTaskForStatus.estimatedHours,
                dueDate: selectedTaskForStatus.dueDate,
                status: statusUpdateForm.status,
                isBlocked: statusUpdateForm.isBlocked,
                blockerReason: statusUpdateForm.isBlocked ? statusUpdateForm.blockerReason : null
            });
            setShowStatusModal(false);
            setSuccessMessage(`Updated task status for "${selectedTaskForStatus.title}"`);
            setTimeout(() => setSuccessMessage(null), 4000);
            // Refresh roadmap data
            const updatedRoadmap = await roadmapService.getRoadmap(selectedProjectId);
            setRoadmap(updatedRoadmap);
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Failed to update task.');
        } finally {
            setActionLoading(false);
        }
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
        <div className="space-y-6 pb-12">
            {/* ─── Top Header & Project Selector ─── */}
            <div className="bg-gradient-to-r from-indigo-900 via-indigo-800 to-violet-900 rounded-2xl p-6 md:p-8 text-white shadow-xl">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
                    <div>
                        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 backdrop-blur-md text-xs font-semibold uppercase tracking-wider mb-3">
                            <span>Tech Stack Check · Effort Estimate · Roadmap</span>
                            <span>•</span>
                            <span>Full Engineering Pipeline</span>
                        </div>
                        <h1 className="text-2xl md:text-3xl font-extrabold tracking-tight">
                            Personalized Engineering Roadmap & Estimation
                        </h1>
                        <p className="text-indigo-200 mt-2 max-w-2xl text-sm md:text-base">
                            Validate your project technology stack, compute accurate effort breakdowns, and execute through automated milestones connected directly to risk tracking.
                        </p>
                    </div>

                    {/* Project Selector */}
                    <div className="bg-white/10 backdrop-blur-md rounded-xl p-4 border border-white/15 min-w-[280px]">
                        <label className="block text-xs font-medium text-indigo-200 mb-2">
                            Select Active Project:
                        </label>
                        {loadingProjects ? (
                            <div className="text-xs text-indigo-200 animate-pulse">Loading projects...</div>
                        ) : projects.length > 0 ? (
                            <select
                                value={selectedProjectId || ''}
                                onChange={handleProjectChange}
                                className="w-full bg-white/90 text-gray-900 text-sm font-semibold rounded-lg px-3 py-2 border-0 shadow focus:ring-2 focus:ring-indigo-400"
                            >
                                {projects.map(p => {
                                    const id = p.projectId || p.id;
                                    const title = p.title || p.projectTitle || `Project #${id}`;
                                    return (
                                        <option key={id} value={id}>
                                            {title}
                                        </option>
                                    );
                                })}
                            </select>
                        ) : (
                            <div className="text-xs text-indigo-300">
                                No projects found. Complete your profile and recommendations first!
                            </div>
                        )}

                        {currentProject && (
                            <div className="mt-2 flex items-center justify-between text-xs text-indigo-200">
                                <span>Domain: {currentProject.domain || 'Software'}</span>
                                <span className="bg-white/20 px-2 py-0.5 rounded text-[11px] font-semibold">
                                    {currentProject.complexity || 'MEDIUM'}
                                </span>
                            </div>
                        )}
                    </div>
                </div>

                {/* Quick Navigation / Phase Links */}
                <div className="mt-6 pt-4 border-t border-white/10 flex flex-wrap items-center gap-3 text-xs">
                    <span className="text-indigo-300 font-medium">Integrated Modules:</span>
                    <Link
                        to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                        className="px-3 py-1 rounded-lg bg-white/10 hover:bg-white/20 text-white transition-colors flex items-center gap-1.5"
                    >
                        <span>🛡️</span>
                        <span>Risk Center</span>
                    </Link>
                    <Link
                        to="/predict"
                        className="px-3 py-1 rounded-lg bg-white/10 hover:bg-white/20 text-white transition-colors flex items-center gap-1.5"
                    >
                        <span>🎯</span>
                        <span>Feasibility Predictor</span>
                    </Link>
                    <Link
                        to="/assessments"
                        className="px-3 py-1 rounded-lg bg-white/10 hover:bg-white/20 text-white transition-colors flex items-center gap-1.5"
                    >
                        <span>✦</span>
                        <span>Skill Assessments</span>
                    </Link>
                </div>
            </div>

            {/* ─── Feedback Alerts ─── */}
            {error && (
                <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-xl flex items-center justify-between shadow-sm">
                    <div className="flex items-center gap-2">
                        <span className="text-lg">⚠️</span>
                        <span className="text-sm font-medium">{error}</span>
                    </div>
                    <button onClick={() => setError(null)} className="text-red-400 hover:text-red-700 font-bold">✕</button>
                </div>
            )}
            {successMessage && (
                <div className="bg-emerald-50 border border-emerald-200 text-emerald-800 px-4 py-3 rounded-xl flex items-center justify-between shadow-sm">
                    <div className="flex items-center gap-2">
                        <span className="text-lg">✓</span>
                        <span className="text-sm font-medium">{successMessage}</span>
                    </div>
                    <button onClick={() => setSuccessMessage(null)} className="text-emerald-400 hover:text-emerald-700 font-bold">✕</button>
                </div>
            )}

            {/* ─── Navigation Tabs ─── */}
            <div className="flex border-b border-gray-200 overflow-x-auto gap-2 text-sm font-semibold">
                <button
                    onClick={() => setActiveTab('tech_validation')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'tech_validation'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-gray-500 hover:text-gray-700'
                    }`}
                >
                    <span>🛠️</span>
                    <span>Tech Check</span>
                    {techValidation && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 font-bold">
                            {techValidation.overallScore}%
                        </span>
                    )}
                </button>

                <button
                    onClick={() => setActiveTab('effort_estimation')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'effort_estimation'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-gray-500 hover:text-gray-700'
                    }`}
                >
                    <span>⏱️</span>
                    <span>Effort</span>
                    {effortEstimation && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-blue-50 text-blue-700">
                            {effortEstimation.totalEstimatedHours}h
                        </span>
                    )}
                </button>

                <button
                    onClick={() => setActiveTab('roadmap')}
                    className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                        activeTab === 'roadmap'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-gray-500 hover:text-gray-700'
                    }`}
                >
                    <span>🗺️</span>
                    <span>Roadmap</span>
                    {roadmap && (
                        <span className="ml-1 text-xs px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
                            {completedTasksTotal}/{totalTasksTotal}
                        </span>
                    )}
                </button>

                {(user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN') && (
                    <button
                        onClick={() => setActiveTab('pipeline_view')}
                        className={`pb-3 px-4 border-b-2 transition-colors flex items-center gap-2 whitespace-nowrap ${
                            activeTab === 'pipeline_view'
                                ? 'border-indigo-600 text-indigo-600'
                                : 'border-transparent text-gray-500 hover:text-gray-700'
                        }`}
                    >
                        <span>⚡</span>
                        <span>Integrated Architecture</span>
                    </button>
                )}
            </div>

            {/* ─── TAB 1: TECH STACK VALIDATION (PHASE 13) ─── */}
            {activeTab === 'tech_validation' && (
                <div className="space-y-6">
                    {/* Action Bar */}
                    <div className="bg-white rounded-xl p-5 border border-gray-200 shadow-sm flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
                        <div>
                            <h2 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                                <span>🛠️</span>
                                <span>Tech Stack Check — Architectural Validation</span>
                            </h2>
                            <p className="text-xs text-gray-500 mt-1">
                                Validates project technologies against student skill profiles, assessment benchmarks, architecture layers, and known conflicts.
                            </p>
                        </div>
                        <button
                            onClick={() => handleValidateTechStack()}
                            disabled={actionLoading || !selectedProjectId}
                            className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow-sm transition-colors flex items-center gap-2 whitespace-nowrap"
                        >
                            {actionLoading ? 'Validating...' : '✓ Re-Validate Stack'}
                        </button>
                    </div>

                    {techValidation ? (
                        <>
                            {/* Score & Summary Banner */}
                            <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Overall Compatibility
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className={`text-4xl font-extrabold ${
                                            techValidation.overallScore >= 80 ? 'text-emerald-600' :
                                            techValidation.overallScore >= 60 ? 'text-amber-600' : 'text-rose-600'
                                        }`}>
                                            {techValidation.overallScore}%
                                        </span>
                                        <span className="text-xs text-gray-400">/ 100</span>
                                    </div>
                                    <div className="w-full bg-gray-100 rounded-full h-2 mt-3 overflow-hidden">
                                        <div
                                            className={`h-full transition-all duration-500 ${
                                                techValidation.overallScore >= 80 ? 'bg-emerald-500' :
                                                techValidation.overallScore >= 60 ? 'bg-amber-500' : 'bg-rose-500'
                                            }`}
                                            style={{ width: `${techValidation.overallScore}%` }}
                                        />
                                    </div>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Validation Status
                                    </span>
                                    <div className="mt-2">
                                        {(() => {
                                            const badge = validationStatusBadge(techValidation.status);
                                            return (
                                                <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-bold border ${badge.bg}`}>
                                                    <span>{badge.icon}</span>
                                                    <span>{badge.label}</span>
                                                </span>
                                            );
                                        })()}
                                    </div>
                                    <span className="text-xs text-gray-400 mt-2">
                                        Computed via authentic student profile & assessments
                                    </span>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Total Technologies
                                    </span>
                                    <div className="mt-2 text-3xl font-bold text-gray-800">
                                        {techValidation.technologies?.length || 0}
                                    </div>
                                    <div className="flex gap-2 text-xs text-gray-500 mt-2">
                                        <span className="text-emerald-600 font-semibold">
                                            {techValidation.technologies?.filter(t => t.suitability === 'SUITABLE').length || 0} Suitable
                                        </span>
                                        <span>•</span>
                                        <span className="text-amber-600 font-semibold">
                                            {techValidation.technologies?.filter(t => t.suitability === 'SUITABLE_WITH_IMPROVEMENT').length || 0} Impr.
                                        </span>
                                    </div>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Architectural Coverage
                                    </span>
                                    <div className="mt-2 flex flex-wrap gap-1">
                                        {Object.entries(techValidation.architecturalCoverage || techValidation.layerCoverage || {}).map(([layer, covered]) => (
                                            <span
                                                key={layer}
                                                className={`text-[11px] px-2 py-0.5 rounded font-semibold border ${
                                                    covered
                                                        ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                                                        : 'bg-rose-50 text-rose-600 border-rose-200 line-through'
                                                }`}
                                            >
                                                {layer}
                                            </span>
                                        ))}
                                    </div>
                                    <span className="text-xs text-gray-400 mt-2">
                                        Missing layers require architectural setup
                                    </span>
                                </div>
                            </div>

                            {/* Detailed Per-Technology Validation Cards */}
                            <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-4">
                                <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                    <span>🔍</span>
                                    <span>Detailed Technology Assessment Breakdown</span>
                                </h3>

                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                    {techValidation.technologies?.map((tech, idx) => (
                                        <div
                                            key={idx}
                                            className="p-4 rounded-xl border border-gray-200 bg-gray-50/60 hover:bg-white hover:border-indigo-200 transition-all shadow-sm space-y-2.5"
                                        >
                                            <div className="flex items-start justify-between gap-2">
                                                <div>
                                                    <span className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
                                                        {tech.category || tech.layer || 'Technology'}
                                                    </span>
                                                    <h4 className="text-base font-bold text-gray-900">
                                                        {tech.technologyName}
                                                    </h4>
                                                </div>
                                                <span className={`text-xs px-2.5 py-1 rounded-full font-bold border ${suitabilityBadge(tech.suitability)}`}>
                                                    {tech.suitability?.replace(/_/g, ' ')}
                                                </span>
                                            </div>

                                            <div className="flex items-center gap-3 text-xs text-gray-500">
                                                <span>Compatibility Score: <strong className="text-gray-800">{tech.compatibilityScore}%</strong></span>
                                                {(tech.learningHoursRequired ?? tech.estimatedLearningHours) > 0 && (
                                                    <span>• Est. Learning: <strong className="text-amber-700">+{tech.learningHoursRequired ?? tech.estimatedLearningHours}h</strong></span>
                                                )}
                                            </div>

                                            <p className="text-xs text-gray-600 leading-relaxed bg-white p-2.5 rounded-lg border border-gray-100">
                                                {tech.fitReason || tech.suitabilityReason}
                                            </p>

                                            {/* Prerequisites */}
                                            {tech.missingPrerequisites && tech.missingPrerequisites.length > 0 && (
                                                <div className="text-xs bg-amber-50/80 border border-amber-200/80 p-2.5 rounded-lg text-amber-800 space-y-1">
                                                    <span className="font-semibold block text-[11px] uppercase tracking-wider">
                                                        ⚠️ Missing Prerequisites:
                                                    </span>
                                                    <div className="flex flex-wrap gap-1">
                                                        {tech.missingPrerequisites.map((p, i) => (
                                                            <span key={i} className="bg-amber-100 text-amber-900 px-2 py-0.5 rounded text-[11px] font-medium">
                                                                {p}
                                                            </span>
                                                        ))}
                                                    </div>
                                                </div>
                                            )}

                                            {/* Alternatives */}
                                            {(tech.alternatives || tech.recommendedAlternatives) && (tech.alternatives || tech.recommendedAlternatives).length > 0 && (
                                                <div className="text-xs bg-indigo-50/80 border border-indigo-200/80 p-2.5 rounded-lg text-indigo-800 space-y-1">
                                                    <span className="font-semibold block text-[11px] uppercase tracking-wider">
                                                        💡 Recommended Alternatives:
                                                    </span>
                                                    <div className="flex flex-wrap gap-1">
                                                        {(tech.alternatives || tech.recommendedAlternatives).map((alt, i) => (
                                                            <span key={i} className="bg-white text-indigo-700 px-2 py-0.5 rounded border border-indigo-200 text-[11px] font-medium">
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
                                <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-3">
                                    <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                        <span>📋</span>
                                        <span>Architectural Recommendations & Skill Bridging</span>
                                    </h3>
                                    <ul className="space-y-2">
                                        {techValidation.recommendations.map((rec, i) => (
                                            <li key={i} className="text-xs md:text-sm text-gray-700 flex items-start gap-2 bg-indigo-50/40 p-3 rounded-lg border border-indigo-100">
                                                <span className="text-indigo-600 font-bold">•</span>
                                                <span>{rec}</span>
                                            </li>
                                        ))}
                                    </ul>
                                </div>
                            )}
                        </>
                    ) : (
                        <div className="bg-white rounded-xl p-12 text-center border border-gray-200 shadow-sm space-y-4">
                            <span className="text-4xl">🛠️</span>
                            <h3 className="text-lg font-bold text-gray-800">
                                No Technology Validation Recorded Yet
                            </h3>
                            <p className="text-sm text-gray-500 max-w-md mx-auto">
                                Validate the selected project's tech stack to detect skill discrepancies, missing prerequisites, architectural layer coverage, and obtain realistic learning curve buffers.
                            </p>
                            <button
                                onClick={() => handleValidateTechStack()}
                                disabled={actionLoading || !selectedProjectId}
                                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow transition-colors"
                            >
                                {actionLoading ? 'Validating...' : 'Validate Tech Stack Now'}
                            </button>
                        </div>
                    )}

                    {/* Interactive Stack Tester / What-If Evaluator */}
                    <div className="bg-gradient-to-br from-slate-50 to-indigo-50/30 rounded-xl p-6 border border-indigo-100 shadow-sm space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>🧪</span>
                            <span>Interactive What-If Stack Evaluator</span>
                        </h3>
                        <p className="text-xs text-gray-600">
                            Want to test an alternative architecture (e.g., adding Redis, Docker, Flutter, PostgreSQL)? Enter comma-separated technologies below to evaluate compatibility against your profile.
                        </p>
                        <form onSubmit={handleCustomTechValidation} className="flex flex-col sm:flex-row gap-3 pt-2">
                            <input
                                type="text"
                                value={customTechInput}
                                onChange={(e) => setCustomTechInput(e.target.value)}
                                placeholder="e.g. React, Spring Boot, PostgreSQL, Docker, TensorFlow"
                                className="flex-1 bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500"
                            />
                            <button
                                type="submit"
                                disabled={actionLoading || !customTechInput.trim()}
                                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow-sm whitespace-nowrap transition-colors"
                            >
                                Evaluate Custom Stack
                            </button>
                        </form>
                    </div>
                </div>
            )}

            {/* ─── TAB 2: EFFORT & TIME ESTIMATION (PHASE 14) ─── */}
            {activeTab === 'effort_estimation' && (
                <div className="space-y-6">
                    {/* Parameter Controls & Form */}
                    <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-4">
                        <div>
                            <h2 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                                <span>⏱️</span>
                                <span>Effort Estimate — Duration & Workload Engine</span>
                            </h2>
                            <p className="text-xs text-gray-500 mt-1">
                                Algorithmic estimation based on requirements count, architectural complexity, learning curve buffers from Tech Stack Check, and Brooks' law team capacity factor.
                            </p>
                        </div>

                        <form onSubmit={handleCalculateEffort} className="grid grid-cols-1 sm:grid-cols-4 gap-4 pt-2">
                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Weekly Availability (Hours/Week):
                                </label>
                                <input
                                    type="number"
                                    min="2"
                                    max="80"
                                    step="1"
                                    value={effortParams.weeklyHours}
                                    onChange={(e) => setEffortParams({ ...effortParams, weeklyHours: e.target.value })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                />
                                <span className="text-[11px] text-gray-400 mt-1 block">Hours student/team can dedicate</span>
                            </div>

                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Team Size (Persons):
                                </label>
                                <input
                                    type="number"
                                    min="1"
                                    max="10"
                                    step="1"
                                    value={effortParams.teamSize}
                                    onChange={(e) => setEffortParams({ ...effortParams, teamSize: e.target.value })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                />
                                <span className="text-[11px] text-gray-400 mt-1 block">Capacity factor: (team)^0.85</span>
                            </div>

                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Complexity Override (Optional):
                                </label>
                                    <select
                                    value={effortParams.complexity}
                                    onChange={(e) => setEffortParams({ ...effortParams, complexity: e.target.value })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                >
                                    <option value="">Default (From Project)</option>
                                    <option value="EASY">EASY / LOW (1.0x multiplier)</option>
                                    <option value="MEDIUM">MEDIUM (1.25x multiplier)</option>
                                    <option value="COMPLEX">COMPLEX / HIGH (1.6x multiplier)</option>
                                    <option value="ADVANCED">ADVANCED / VERY_HIGH (2.1x multiplier)</option>
                                </select>
                                <span className="text-[11px] text-gray-400 mt-1 block">Multiplies baseline feature hours</span>
                            </div>

                            <div className="flex items-end">
                                <button
                                    type="submit"
                                    disabled={actionLoading || !selectedProjectId}
                                    className="w-full py-2 px-4 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow-sm transition-colors flex items-center justify-center gap-2"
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
                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Total Estimated Effort
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className="text-4xl font-extrabold text-indigo-600">
                                            {effortEstimation.totalEstimatedHours}
                                        </span>
                                        <span className="text-sm font-semibold text-gray-500">hours</span>
                                    </div>
                                    <div className="text-xs text-gray-500 mt-2">
                                        Range: <strong className="text-emerald-700">{effortEstimation.optimisticHours}h</strong> (opt.) – <strong className="text-rose-700">{effortEstimation.pessimisticHours}h</strong> (pess.)
                                    </div>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Projected Duration
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className="text-4xl font-extrabold text-blue-600">
                                            {effortEstimation.estimatedDurationWeeks}
                                        </span>
                                        <span className="text-sm font-semibold text-gray-500">weeks</span>
                                    </div>
                                    <div className="text-xs text-gray-500 mt-2">
                                        Capacity factor: {effortEstimation.teamCapacityFactor || 1.0}x ({effortParams.weeklyHours}h/wk, team {effortParams.teamSize})
                                    </div>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Target Completion Date
                                    </span>
                                    <div className="mt-2">
                                        <span className="text-2xl font-extrabold text-gray-800">
                                            {effortEstimation.estimatedCompletionDate || effortEstimation.targetCompletionDate || '—'}
                                        </span>
                                    </div>
                                    <div className="text-xs text-gray-500 mt-2">
                                        Calculated from today + {effortEstimation.estimatedDurationWeeks} weeks
                                    </div>
                                </div>

                                <div className="bg-white p-5 rounded-xl border border-gray-200 shadow-sm flex flex-col justify-between">
                                    <span className="text-xs font-semibold text-gray-500 uppercase tracking-wider">
                                        Identified Delay Factors
                                    </span>
                                    <div className="mt-2 flex items-baseline gap-2">
                                        <span className={`text-4xl font-extrabold ${
                                            (effortEstimation.delayFactors?.length || 0) > 2 ? 'text-amber-600' : 'text-emerald-600'
                                        }`}>
                                            {effortEstimation.delayFactors?.length || 0}
                                        </span>
                                        <span className="text-sm font-semibold text-gray-500">factors</span>
                                    </div>
                                    <div className="text-xs text-gray-500 mt-2">
                                        Requires risk mitigation in Risk Center
                                    </div>
                                </div>
                            </div>

                            {/* 7-Phase Effort Breakdown */}
                            <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-4">
                                <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                    <span>📊</span>
                                    <span>7-Phase Engineering Lifecycle Effort Breakdown</span>
                                </h3>

                                <div className="space-y-4">
                                    {(effortEstimation.phases || effortEstimation.phaseBreakdown || []).map((phase, idx) => (
                                        <div key={idx} className="p-4 rounded-xl border border-gray-100 bg-gray-50/50 hover:bg-white hover:border-indigo-100 transition-all space-y-2">
                                            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-1 text-sm">
                                                <div className="flex items-center gap-2">
                                                    <span className="w-6 h-6 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center text-xs font-bold">
                                                        {idx + 1}
                                                    </span>
                                                    <span className="font-bold text-gray-800">
                                                        {phase.phaseName}
                                                    </span>
                                                </div>
                                                <div className="flex items-center gap-3 text-xs">
                                                    <span className="font-bold text-indigo-600">{phase.estimatedHours} hours</span>
                                                    <span className="text-gray-400">({phase.percentage ?? phase.percentageOfTotal}%)</span>
                                                </div>
                                            </div>

                                            {/* Progress Bar */}
                                            <div className="w-full bg-gray-200 rounded-full h-2 overflow-hidden">
                                                <div
                                                    className="bg-indigo-600 h-full rounded-full transition-all duration-500"
                                                    style={{ width: `${Math.min((phase.percentage ?? phase.percentageOfTotal ?? 0) * 3, 100)}%` }}
                                                />
                                            </div>

                                            {/* Phase Description or Key Deliverables */}
                                            {phase.description && (
                                                <p className="text-xs text-gray-500 pt-0.5">{phase.description}</p>
                                            )}
                                            {phase.keyTasks && phase.keyTasks.length > 0 && (
                                                <div className="flex flex-wrap gap-1.5 pt-1">
                                                    {phase.keyTasks.map((task, tIdx) => (
                                                        <span key={tIdx} className="text-[11px] bg-white border border-gray-200 text-gray-600 px-2 py-0.5 rounded">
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
                                <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-4">
                                    <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                        <span>⚠️</span>
                                        <span>Identified Delay Factors & Recommended Mitigations</span>
                                    </h3>

                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        {effortEstimation.delayFactors.map((df, idx) => (
                                            <div
                                                key={idx}
                                                className="p-4 rounded-xl border border-gray-200 bg-amber-50/20 hover:bg-white hover:border-amber-300 transition-all space-y-2"
                                            >
                                                <div className="flex items-start justify-between gap-2">
                                                    <h4 className="text-sm font-bold text-gray-900">
                                                        {df.factorTitle || df.factorName}
                                                    </h4>
                                                    <span className={`text-[11px] px-2 py-0.5 rounded font-bold border ${delaySeverityBadge(df.severity)}`}>
                                                        {df.severity}
                                                    </span>
                                                </div>
                                                <p className="text-xs text-gray-600">
                                                    {df.explanation || df.description}
                                                </p>
                                                <div className="text-xs bg-white p-2.5 rounded-lg border border-amber-200 text-amber-900">
                                                    <strong className="block text-[11px] uppercase tracking-wider text-amber-800 mb-0.5">
                                                        Mitigation Strategy:
                                                    </strong>
                                                    {df.mitigationTip || df.mitigationSuggestion}
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                </div>
                            )}

                            {/* Assumptions & Methodology Box */}
                            {effortEstimation.assumptions && effortEstimation.assumptions.length > 0 && (
                                <div className="bg-slate-50 rounded-xl p-5 border border-slate-200 text-xs text-slate-700 space-y-2">
                                    <h4 className="font-bold text-slate-900 uppercase tracking-wider text-[11px]">
                                        Estimation Assumptions & Transparent Logic:
                                    </h4>
                                    {Array.isArray(effortEstimation.assumptions) ? (
                                        <ul className="list-disc pl-5 space-y-1">
                                            {effortEstimation.assumptions.map((assump, i) => (
                                                <li key={i}>{assump}</li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="leading-relaxed">{effortEstimation.assumptions}</p>
                                    )}
                                </div>
                            )}
                        </>
                    ) : (
                        <div className="bg-white rounded-xl p-12 text-center border border-gray-200 shadow-sm space-y-4">
                            <span className="text-4xl">⏱️</span>
                            <h3 className="text-lg font-bold text-gray-800">
                                No Effort Estimation Calculated Yet
                            </h3>
                            <p className="text-sm text-gray-500 max-w-md mx-auto">
                                Calculate realistic effort hours, lifecycle phases, and project completion dates tailored to your available hours and project features.
                            </p>
                            <button
                                onClick={handleCalculateEffort}
                                disabled={actionLoading || !selectedProjectId}
                                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow transition-colors"
                            >
                                {actionLoading ? 'Calculating...' : 'Calculate Effort Estimation'}
                            </button>
                        </div>
                    )}
                </div>
            )}

            {/* ─── TAB 3: PERSONALIZED ROADMAP (PHASE 15) ─── */}
            {activeTab === 'roadmap' && (
                <div className="space-y-6">
                    {/* Action & Control Bar */}
                    <div className="bg-white rounded-xl p-5 border border-gray-200 shadow-sm flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
                        <div>
                            <h2 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                                <span>🗺️</span>
                                <span>Roadmap — Personalized Schedule & Execution</span>
                            </h2>
                            <p className="text-xs text-gray-500 mt-1">
                                Granular engineering milestones and actionable tasks mapped directly into Execution tracking. Log effort and update statuses in real-time.
                            </p>
                        </div>

                        <div className="flex flex-wrap items-center gap-2">
                            <button
                                onClick={handleRecalculateRoadmap}
                                disabled={actionLoading || !selectedProjectId || !roadmap}
                                className="px-3.5 py-2 bg-amber-500 hover:bg-amber-600 disabled:bg-gray-200 text-white text-xs font-semibold rounded-lg shadow-sm transition-colors flex items-center gap-1.5 whitespace-nowrap"
                            >
                                <span>🔄</span>
                                <span>Recalculate Schedule</span>
                            </button>
                            <button
                                onClick={handleGenerateRoadmap}
                                disabled={actionLoading || !selectedProjectId}
                                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-xs font-semibold rounded-lg shadow-sm transition-colors flex items-center gap-1.5 whitespace-nowrap"
                            >
                                <span>⚡</span>
                                <span>{roadmap ? 'Re-Generate Roadmap' : 'Generate Fresh Roadmap'}</span>
                            </button>
                        </div>
                    </div>

                    {roadmap ? (
                        <>
                            {/* Roadmap Status Banner */}
                            <div className="bg-white rounded-xl p-6 border border-gray-200 shadow-sm space-y-4">
                                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                                    <div className="flex items-center gap-3">
                                        {(() => {
                                            const badge = roadmapStatusBadge(roadmap.overallStatus);
                                            return (
                                                <div className={`px-4 py-1.5 rounded-xl font-extrabold text-sm flex items-center gap-2 shadow-sm ${badge.bg}`}>
                                                    <span>{badge.icon}</span>
                                                    <span>{badge.label}</span>
                                                </div>
                                            );
                                        })()}
                                        <div className="text-xs text-gray-500">
                                            Target Completion: <strong className="text-gray-800">{roadmap.projectedCompletionDate || roadmap.targetCompletionDate || 'Pending'}</strong>
                                        </div>
                                    </div>

                                    <div className="flex items-center gap-4 text-xs">
                                        <div className="text-right">
                                            <span className="text-gray-400 block">Milestones</span>
                                            <span className="font-bold text-gray-800">
                                                {completedMilestonesTotal} / {totalMilestonesTotal}
                                            </span>
                                        </div>
                                        <div className="text-right">
                                            <span className="text-gray-400 block">Tasks</span>
                                            <span className="font-bold text-gray-800">
                                                {completedTasksTotal} / {totalTasksTotal}
                                            </span>
                                        </div>
                                        <div className="text-right">
                                            <span className="text-gray-400 block">Effort Logged</span>
                                            <span className="font-bold text-indigo-600">
                                                {roadmap.totalLoggedHours ?? roadmap.actualHoursSpent ?? 0}h / {roadmap.totalEstimatedHours || 0}h
                                            </span>
                                        </div>
                                    </div>
                                </div>

                                {/* Progress Bar */}
                                <div className="space-y-1">
                                    <div className="flex justify-between text-xs font-semibold">
                                        <span className="text-gray-600">Overall Roadmap Completion</span>
                                        <span className="text-indigo-600">{Math.round(roadmap.completionPercentage ?? roadmap.overallCompletionPercentage ?? 0)}%</span>
                                    </div>
                                    <div className="w-full bg-gray-100 rounded-full h-3 overflow-hidden">
                                        <div
                                            className="bg-gradient-to-r from-indigo-500 to-violet-600 h-full rounded-full transition-all duration-500"
                                            style={{ width: `${Math.min(roadmap.completionPercentage ?? roadmap.overallCompletionPercentage ?? 0, 100)}%` }}
                                        />
                                    </div>
                                </div>

                                {/* Next Actionable Task Highlight */}
                                {roadmap.nextActionableTask && (
                                    <div className="bg-gradient-to-r from-indigo-50 to-blue-50 border border-indigo-200 rounded-xl p-4 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
                                        <div>
                                            <span className="text-[11px] font-bold text-indigo-700 uppercase tracking-wider block">
                                                🎯 Next Recommended Action
                                            </span>
                                            <h4 className="text-sm font-bold text-gray-900 mt-0.5">
                                                {roadmap.nextActionableTask.title}
                                            </h4>
                                            <p className="text-xs text-gray-600 mt-0.5">
                                                {roadmap.nextActionableTask.description}
                                            </p>
                                        </div>
                                        <div className="flex items-center gap-2">
                                            <button
                                                onClick={() => handleOpenStatusModal(roadmap.nextActionableTask)}
                                                className="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg shadow-sm whitespace-nowrap"
                                            >
                                                Update Status
                                            </button>
                                            <button
                                                onClick={() => handleOpenEffortModal(roadmap.nextActionableTask)}
                                                className="px-3 py-1.5 bg-white border border-gray-300 hover:border-indigo-400 text-gray-700 hover:text-indigo-700 text-xs font-semibold rounded-lg shadow-sm whitespace-nowrap"
                                            >
                                                Log Effort
                                            </button>
                                        </div>
                                    </div>
                                )}
                            </div>

                            {/* 6 Milestone Cards with Granular Tasks */}
                            <div className="space-y-4">
                                {roadmap.milestones?.map((milestone, mIdx) => {
                                    const isExpanded = expandedMilestones[milestone.id];
                                    const tasks = milestone.tasks || [];
                                    const completedTasks = tasks.filter(t => t.status === 'COMPLETED').length;
                                    const progressPercent = tasks.length > 0 ? Math.round((completedTasks / tasks.length) * 100) : 0;

                                    return (
                                        <div
                                            key={milestone.id || mIdx}
                                            className="bg-white rounded-xl border border-gray-200 shadow-sm overflow-hidden transition-all"
                                        >
                                            {/* Milestone Header */}
                                            <div
                                                onClick={() => toggleMilestoneExpand(milestone.id)}
                                                className="p-5 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 cursor-pointer hover:bg-gray-50/80 transition-colors"
                                            >
                                                <div className="flex items-start gap-3">
                                                    <span className="w-8 h-8 rounded-xl bg-indigo-50 border border-indigo-200 text-indigo-700 flex items-center justify-center text-sm font-extrabold flex-shrink-0 mt-0.5">
                                                        M{mIdx + 1}
                                                    </span>
                                                    <div>
                                                        <div className="flex items-center gap-2">
                                                            <h3 className="text-base font-bold text-gray-900">
                                                                {milestone.title}
                                                            </h3>
                                                            <span className={`text-[11px] px-2.5 py-0.5 rounded-full font-bold border ${taskStatusBadge(milestone.status)}`}>
                                                                {milestone.status}
                                                            </span>
                                                        </div>
                                                        <p className="text-xs text-gray-500 mt-1 max-w-2xl">
                                                            {milestone.description || milestone.deliverables}
                                                        </p>
                                                    </div>
                                                </div>

                                                <div className="flex items-center gap-4 text-xs flex-shrink-0">
                                                    <div className="text-right">
                                                        <span className="text-gray-400 block text-[11px]">Due Date</span>
                                                        <span className="font-semibold text-gray-700">{milestone.dueDate || '—'}</span>
                                                    </div>
                                                    <div className="text-right">
                                                        <span className="text-gray-400 block text-[11px]">Progress</span>
                                                        <span className="font-bold text-indigo-600">{progressPercent}%</span>
                                                    </div>
                                                    <span className="text-gray-400 text-sm">
                                                        {isExpanded ? '▲' : '▼'}
                                                    </span>
                                                </div>
                                            </div>

                                            {/* Tasks List (Collapsible) */}
                                            {isExpanded && (
                                                <div className="border-t border-gray-100 bg-gray-50/40 p-5 space-y-3">
                                                    <div className="flex justify-between items-center text-xs font-semibold text-gray-500 uppercase tracking-wider pb-1">
                                                        <span>Granular Engineering Tasks ({tasks.length})</span>
                                                        <span>Execution Task</span>
                                                    </div>

                                                    {tasks.length > 0 ? (
                                                        <div className="space-y-2.5">
                                                            {tasks.map((task) => (
                                                                <div
                                                                    key={task.id}
                                                                    className="bg-white p-4 rounded-xl border border-gray-200 hover:border-indigo-300 transition-all shadow-xs flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3"
                                                                >
                                                                    <div className="space-y-1.5 flex-1">
                                                                        <div className="flex flex-wrap items-center gap-2">
                                                                            <h4 className="text-sm font-bold text-gray-900">
                                                                                {task.title}
                                                                            </h4>
                                                                            <span className={`text-[11px] px-2 py-0.5 rounded font-bold border ${taskStatusBadge(task.status)}`}>
                                                                                {task.status}
                                                                            </span>
                                                                            <span className={`text-[11px] px-2 py-0.5 rounded font-semibold border ${priorityBadge(task.priority)}`}>
                                                                                {task.priority}
                                                                            </span>
                                                                            {task.phaseCategory && (
                                                                                <span className="text-[11px] bg-slate-100 text-slate-700 px-2 py-0.5 rounded border border-slate-200 font-medium">
                                                                                    {task.phaseCategory}
                                                                                </span>
                                                                            )}
                                                                            {task.isBlocked && (
                                                                                <span className="text-[11px] bg-rose-100 text-rose-800 px-2 py-0.5 rounded border border-rose-300 font-bold flex items-center gap-1">
                                                                                    <span>⛔ Blocked</span>
                                                                                </span>
                                                                            )}
                                                                        </div>

                                                                        <p className="text-xs text-gray-600">
                                                                            {task.description}
                                                                        </p>

                                                                        {task.isBlocked && task.blockerReason && (
                                                                            <div className="text-xs bg-rose-50 text-rose-700 p-2 rounded border border-rose-200">
                                                                                <strong>Blocker:</strong> {task.blockerReason}
                                                                            </div>
                                                                        )}

                                                                        <div className="flex flex-wrap items-center gap-3 text-xs text-gray-500 pt-1">
                                                                            <span>Due: <strong className="text-gray-700">{task.dueDate || '—'}</strong></span>
                                                                            <span>Est: <strong className="text-gray-700">{task.estimatedHours || 0}h</strong></span>
                                                                            <span>Logged: <strong className="text-indigo-600">{task.actualHours || 0}h</strong></span>

                                                                            {task.requiredSkills && (
                                                                                <div className="flex items-center gap-1">
                                                                                    <span className="text-gray-400">Skills:</span>
                                                                                    <span className="text-indigo-700 bg-indigo-50 px-1.5 py-0.5 rounded text-[11px] font-medium">
                                                                                        {task.requiredSkills}
                                                                                    </span>
                                                                                </div>
                                                                            )}
                                                                        </div>
                                                                    </div>

                                                                    {/* Action Buttons for Task */}
                                                                    <div className="flex sm:flex-col items-center gap-2 flex-shrink-0 self-end sm:self-center">
                                                                        <button
                                                                            onClick={() => handleOpenStatusModal(task)}
                                                                            className="px-3 py-1 bg-white hover:bg-gray-50 text-indigo-600 border border-indigo-200 hover:border-indigo-400 text-xs font-semibold rounded-lg shadow-2xs transition-colors"
                                                                        >
                                                                            Status
                                                                        </button>
                                                                        <button
                                                                            onClick={() => handleOpenEffortModal(task)}
                                                                            className="px-3 py-1 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 border border-indigo-200 text-xs font-semibold rounded-lg shadow-2xs transition-colors"
                                                                        >
                                                                            + Log Hours
                                                                        </button>
                                                                    </div>
                                                                </div>
                                                            ))}
                                                        </div>
                                                    ) : (
                                                        <div className="text-xs text-gray-400 text-center py-4 bg-white rounded-lg border border-dashed border-gray-200">
                                                            No tasks generated under this milestone yet.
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
                        <div className="bg-white rounded-xl p-12 text-center border border-gray-200 shadow-sm space-y-4">
                            <span className="text-4xl">🗺️</span>
                            <h3 className="text-lg font-bold text-gray-800">
                                No Engineering Roadmap Generated Yet
                            </h3>
                            <p className="text-sm text-gray-500 max-w-md mx-auto">
                                Generate your personalized engineering roadmap to break down your project into 6 standard milestones and granular tasks, integrated with Execution and Risk Center scoring.
                            </p>
                            <button
                                onClick={handleGenerateRoadmap}
                                disabled={actionLoading || !selectedProjectId}
                                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow transition-colors"
                            >
                                {actionLoading ? 'Generating...' : 'Generate Roadmap Now'}
                            </button>
                        </div>
                    )}
                </div>
            )}

            {/* ─── TAB 4: INTEGRATED ARCHITECTURE VIEW ─── */}
            {activeTab === 'pipeline_view' && (
                <div className="bg-white rounded-xl p-6 md:p-8 border border-gray-200 shadow-sm space-y-6">
                    <div>
                        <h2 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                            <span>⚡</span>
                            <span>Integrated ProjectGuard Engineering Intelligence Pipeline</span>
                        </h2>
                        <p className="text-xs text-gray-500 mt-1">
                            How Phase 13, Phase 14, and Phase 15 connect with Phase 9–12 authentic datasets, machine learning feasibility, and Phase 11 execution tracking.
                        </p>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                        {/* Step 1 */}
                        <div className="p-5 rounded-xl border border-indigo-100 bg-indigo-50/30 space-y-3">
                            <div className="w-8 h-8 rounded-lg bg-indigo-600 text-white font-bold flex items-center justify-center text-sm">
                                13
                            </div>
                            <h3 className="text-sm font-bold text-gray-900">
                                Phase 13: Tech Stack Validation
                            </h3>
                            <p className="text-xs text-gray-600 leading-relaxed">
                                Evaluates every chosen framework against student assessment scores and profile skills. Discovers layer gaps (e.g. missing database or frontend) and produces learning curve buffers (H_learning).
                            </p>
                            <div className="text-xs text-indigo-700 font-semibold bg-white p-2 rounded border border-indigo-100">
                                Output: Compatibility Score & Learning Hours
                            </div>
                        </div>

                        {/* Step 2 */}
                        <div className="p-5 rounded-xl border border-blue-100 bg-blue-50/30 space-y-3">
                            <div className="w-8 h-8 rounded-lg bg-blue-600 text-white font-bold flex items-center justify-center text-sm">
                                14
                            </div>
                            <h3 className="text-sm font-bold text-gray-900">
                                Phase 14: Effort & Time Estimation
                            </h3>
                            <p className="text-xs text-gray-600 leading-relaxed">
                                Merges feature requirements, complexity multipliers (M_complexity), and Phase 13 learning hours with Brooks' law team capacity (T^0.85). Generates transparent 7-phase breakdown.
                            </p>
                            <div className="text-xs text-blue-700 font-semibold bg-white p-2 rounded border border-blue-100">
                                Output: Total Hours, Duration & Delay Factors
                            </div>
                        </div>

                        {/* Step 3 */}
                        <div className="p-5 rounded-xl border border-violet-100 bg-violet-50/30 space-y-3">
                            <div className="w-8 h-8 rounded-lg bg-violet-600 text-white font-bold flex items-center justify-center text-sm">
                                15
                            </div>
                            <h3 className="text-sm font-bold text-gray-900">
                                Phase 15: Personalized Roadmap
                            </h3>
                            <p className="text-xs text-gray-600 leading-relaxed">
                                Dynamically instantiates authentic Phase 11 `project_milestones` and `project_tasks` records. Logging effort or reporting delays immediately updates Phase 11's 5D Risk scoring engine.
                            </p>
                            <div className="text-xs text-violet-700 font-semibold bg-white p-2 rounded border border-violet-100">
                                Output: 6 Milestones, Execution & Schedule Recalc
                            </div>
                        </div>
                    </div>

                    {/* Multi-User Security & Integrity Invariants */}
                    <div className="p-5 rounded-xl border border-emerald-100 bg-emerald-50/40 text-xs text-emerald-900 space-y-2">
                        <h4 className="font-bold uppercase tracking-wider text-[11px] text-emerald-800">
                            🛡️ Security & Integrity Invariants:
                        </h4>
                        <ul className="list-disc pl-5 space-y-1">
                            <li><strong>Multi-User Ownership:</strong> Students can only view, validate, calculate, and modify projects owned by their authenticated profile.</li>
                            <li><strong>Zero Mock Data:</strong> Milestones and tasks are saved directly into the database schema and power genuine execution metrics.</li>
                            <li><strong>Separation of Engines:</strong> The Phase 14 estimation engine is deterministic and algorithmic; it does not replace or distort the Phase 10 binary feasibility ML classifier.</li>
                        </ul>
                    </div>
                </div>
            )}

            {/* ─── MODAL: LOG EFFORT (PHASE 11 INTEGRATION) ─── */}
            {showEffortModal && selectedTaskForEffort && (
                <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
                        <div className="flex items-start justify-between">
                            <div>
                                <span className="text-[11px] font-bold text-indigo-600 uppercase tracking-wider">
                                    Execution
                                </span>
                                <h3 className="text-base font-bold text-gray-900">
                                    Log Effort: {selectedTaskForEffort.title}
                                </h3>
                            </div>
                            <button
                                onClick={() => setShowEffortModal(false)}
                                className="text-gray-400 hover:text-gray-600 font-bold"
                            >
                                ✕
                            </button>
                        </div>

                        <form onSubmit={handleSubmitEffort} className="space-y-4">
                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Hours Spent:
                                </label>
                                <input
                                    type="number"
                                    min="0.25"
                                    max="24"
                                    step="0.25"
                                    required
                                    value={effortLogForm.hoursSpent}
                                    onChange={(e) => setEffortLogForm({ ...effortLogForm, hoursSpent: parseFloat(e.target.value) })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Date:
                                </label>
                                <input
                                    type="date"
                                    required
                                    value={effortLogForm.logDate}
                                    onChange={(e) => setEffortLogForm({ ...effortLogForm, logDate: e.target.value })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Work Description:
                                </label>
                                <textarea
                                    rows="3"
                                    required
                                    value={effortLogForm.description}
                                    onChange={(e) => setEffortLogForm({ ...effortLogForm, description: e.target.value })}
                                    placeholder="Describe the engineering progress achieved..."
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                />
                            </div>

                            <div className="flex justify-end gap-2 pt-2">
                                <button
                                    type="button"
                                    onClick={() => setShowEffortModal(false)}
                                    className="px-4 py-2 border border-gray-300 text-gray-700 text-sm font-semibold rounded-lg hover:bg-gray-50"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={actionLoading}
                                    className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow-sm"
                                >
                                    {actionLoading ? 'Saving...' : 'Save Effort Log'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* ─── MODAL: UPDATE TASK STATUS (PHASE 11 INTEGRATION) ─── */}
            {showStatusModal && selectedTaskForStatus && (
                <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4">
                    <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
                        <div className="flex items-start justify-between">
                            <div>
                                <span className="text-[11px] font-bold text-indigo-600 uppercase tracking-wider">
                                    Execution
                                </span>
                                <h3 className="text-base font-bold text-gray-900">
                                    Update Status: {selectedTaskForStatus.title}
                                </h3>
                            </div>
                            <button
                                onClick={() => setShowStatusModal(false)}
                                className="text-gray-400 hover:text-gray-600 font-bold"
                            >
                                ✕
                            </button>
                        </div>

                        <form onSubmit={handleSubmitStatus} className="space-y-4">
                            <div>
                                <label className="block text-xs font-semibold text-gray-700 mb-1">
                                    Execution Status:
                                </label>
                                <select
                                    value={statusUpdateForm.status}
                                    onChange={(e) => setStatusUpdateForm({ ...statusUpdateForm, status: e.target.value })}
                                    className="w-full bg-white border border-gray-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-indigo-500"
                                >
                                    <option value="NOT_STARTED">NOT_STARTED</option>
                                    <option value="IN_PROGRESS">IN_PROGRESS</option>
                                    <option value="COMPLETED">COMPLETED</option>
                                    <option value="BLOCKED">BLOCKED</option>
                                </select>
                            </div>

                            <div className="flex items-center gap-2 pt-1">
                                <input
                                    type="checkbox"
                                    id="isBlockedCheckbox"
                                    checked={statusUpdateForm.isBlocked}
                                    onChange={(e) => setStatusUpdateForm({ ...statusUpdateForm, isBlocked: e.target.checked })}
                                    className="w-4 h-4 text-rose-600 border-gray-300 rounded focus:ring-rose-500"
                                />
                                <label htmlFor="isBlockedCheckbox" className="text-xs font-semibold text-gray-700">
                                    Mark as Blocked (Feeds Risk Scoring)
                                </label>
                            </div>

                            {statusUpdateForm.isBlocked && (
                                <div>
                                    <label className="block text-xs font-semibold text-rose-700 mb-1">
                                        Blocker Reason:
                                    </label>
                                    <textarea
                                        rows="2"
                                        required
                                        value={statusUpdateForm.blockerReason}
                                        onChange={(e) => setStatusUpdateForm({ ...statusUpdateForm, blockerReason: e.target.value })}
                                        placeholder="Explain the impediment or technical bottleneck..."
                                        className="w-full bg-white border border-rose-300 rounded-lg px-3 py-2 text-sm text-gray-900 focus:ring-2 focus:ring-rose-500"
                                    />
                                </div>
                            )}

                            <div className="flex justify-end gap-2 pt-2">
                                <button
                                    type="button"
                                    onClick={() => setShowStatusModal(false)}
                                    className="px-4 py-2 border border-gray-300 text-gray-700 text-sm font-semibold rounded-lg hover:bg-gray-50"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={actionLoading}
                                    className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:bg-gray-300 text-white text-sm font-semibold rounded-lg shadow-sm"
                                >
                                    {actionLoading ? 'Updating...' : 'Update Task Status'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Next Step Journey Card */}
            <div className="mt-8 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Step</p>
                    <h3 className="text-base font-bold text-gray-900 mt-0.5">Execute tasks and monitor risks</h3>
                    <p className="text-xs text-gray-600 mt-0.5">
                        Manage milestones, update task progress, log hours, and track project risk mitigation actions.
                    </p>
                </div>
                <Link
                    to={selectedProjectId ? `/risks/${selectedProjectId}` : '/risks'}
                    className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
                >
                    <span>Next: Execution &amp; Risks</span>
                    <span>→</span>
                </Link>
            </div>
        </div>
    );
};

export default ProjectPlanningRoadmap;
