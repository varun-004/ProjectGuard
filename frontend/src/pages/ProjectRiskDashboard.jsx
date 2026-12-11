import React, { useState, useEffect, useContext } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import projectRiskService from '../services/projectRiskService';

// ─── Helpers ──────────────────────────────────────────────────────────────────

const severityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL':
            return 'bg-red-100 text-red-800 border-red-200';
        case 'HIGH':
            return 'bg-orange-100 text-orange-800 border-orange-200';
        case 'MEDIUM':
            return 'bg-amber-100 text-amber-800 border-amber-200';
        case 'LOW':
            return 'bg-emerald-100 text-emerald-800 border-emerald-200';
        default:
            return 'bg-gray-100 text-gray-700 border-gray-200';
    }
};

const statusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'COMPLETED':
            return 'bg-emerald-100 text-emerald-800 border-emerald-200';
        case 'IN_PROGRESS':
            return 'bg-blue-100 text-blue-800 border-blue-200';
        case 'DELAYED':
        case 'BLOCKED':
            return 'bg-rose-100 text-rose-800 border-rose-200';
        case 'UPCOMING':
        case 'NOT_STARTED':
            return 'bg-slate-100 text-slate-700 border-slate-200';
        default:
            return 'bg-gray-100 text-gray-700 border-gray-200';
    }
};

const priorityBadge = (priority) => {
    switch (priority?.toUpperCase()) {
        case 'CRITICAL':
        case 'URGENT':
            return 'bg-red-50 text-red-700 border-red-200';
        case 'HIGH':
            return 'bg-orange-50 text-orange-700 border-orange-200';
        case 'MEDIUM':
            return 'bg-blue-50 text-blue-700 border-blue-200';
        default:
            return 'bg-gray-50 text-gray-600 border-gray-200';
    }
};

const categoryIcon = (category) => {
    switch (category?.toUpperCase()) {
        case 'TECHNICAL': return '⚙️';
        case 'SCHEDULE': return '⏱️';
        case 'RESOURCE': return '👥';
        case 'REQUIREMENT': return '📋';
        case 'QUALITY': return '🧪';
        default: return '⚠️';
    }
};

const ProjectRiskDashboard = () => {
    const { projectId: urlProjectId } = useParams();
    const navigate = useNavigate();
    const { user } = useContext(AuthContext);

    // Projects selection via shared context
    const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
    const numericUrlId = urlProjectId ? Number(urlProjectId) : null;
    const selectedProjectId = numericUrlId || activeProjectId;

    // Risk Assessment state
    const [assessment, setAssessment] = useState(null);
    const [progress, setProgress] = useState(null);
    const [loading, setLoading] = useState(false);
    const [reassessing, setReassessing] = useState(false);
    const [error, setError] = useState(null);
    const [activeTab, setActiveTab] = useState('overview'); // overview, milestones, warnings, risks, mitigations, timeline

    // Modals
    const [showMilestoneModal, setShowMilestoneModal] = useState(false);
    const [showTaskModal, setShowTaskModal] = useState(false);
    const [selectedMilestoneForTask, setSelectedMilestoneForTask] = useState(null);
    const [showEffortModal, setShowEffortModal] = useState(false);
    const [selectedTaskForEffort, setSelectedTaskForEffort] = useState(null);
    const [showCustomMitigationModal, setShowCustomMitigationModal] = useState(false);

    // Form inputs
    const [milestoneForm, setMilestoneForm] = useState({ title: '', description: '', dueDate: '', deliverables: '' });
    const [taskForm, setTaskForm] = useState({ title: '', description: '', priority: 'MEDIUM', dueDate: '', estimatedHours: 8, isBlocked: false, blockerReason: '' });
    const [effortForm, setEffortForm] = useState({ hoursSpent: 2, logDate: new Date().toISOString().split('T')[0], description: '' });
    const [mitigationForm, setMitigationForm] = useState({ actionTitle: '', description: '', priority: 'HIGH', estimatedHours: 6, expectedBenefit: '' });

    // Sync URL param into ActiveProjectContext when present
    useEffect(() => {
        if (numericUrlId && numericUrlId !== activeProjectId) {
            setActiveProjectId(numericUrlId);
        }
    }, [numericUrlId, activeProjectId, setActiveProjectId]);

    // Load Project Risk Data when selected project changes
    useEffect(() => {
        if (!selectedProjectId) {
            setAssessment(null);
            setProgress(null);
            return;
        }
        loadProjectData(selectedProjectId);
    }, [selectedProjectId]);

    const loadProjectData = async (pid) => {
        if (!pid) return;
        setLoading(true);
        setError(null);
        try {
            const [riskRes, progRes, msRes] = await Promise.allSettled([
                projectRiskService.getLatestRiskScore(pid),
                projectRiskService.getProjectProgress(pid),
                projectRiskService.getMilestones(pid),
            ]);

            if (riskRes.status === 'fulfilled') {
                setAssessment(riskRes.value.data);
            } else {
                setAssessment(null);
            }

            const msList = msRes.status === 'fulfilled' && Array.isArray(msRes.value?.data) ? msRes.value.data : null;
            if (progRes.status === 'fulfilled') {
                const progData = progRes.value.data ? { ...progRes.value.data } : {};
                if (msList) {
                    progData.milestones = msList;
                }
                setProgress(progData);
                if (riskRes.status === 'rejected') {
                    setActiveTab(prev => prev === 'overview' ? 'milestones' : prev);
                }
            } else if (msList) {
                setProgress({ milestones: msList, totalTasks: msList.reduce((s, m) => s + (m.tasks?.length || 0), 0) });
                setActiveTab(prev => prev === 'overview' ? 'milestones' : prev);
            } else {
                setProgress(null);
                const err = riskRes.status === 'rejected' ? riskRes.reason : progRes.reason;
                setError(err?.response?.data?.message || 'Failed to load project execution data.');
            }
        } catch (err) {
            console.error("Failed to load project risk data", err);
            setError(err.response?.data?.message || 'Failed to load project execution data.');
            setAssessment(null);
            setProgress(null);
        } finally {
            setLoading(false);
        }
    };

    const handleReassess = async () => {
        if (!selectedProjectId) return;
        setReassessing(true);
        setError(null);
        try {
            const res = await projectRiskService.triggerRiskAssessment(selectedProjectId);
            setAssessment(res.data);
            const progRes = await projectRiskService.getProjectProgress(selectedProjectId);
            setProgress(progRes.data);
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to execute risk reassessment.');
        } finally {
            setReassessing(false);
        }
    };

    // ─── Actions ───────────────────────────────────────────────────────────────

    const handleCreateMilestone = async (e) => {
        e.preventDefault();
        try {
            await projectRiskService.createMilestone(selectedProjectId, milestoneForm);
            setShowMilestoneModal(false);
            setMilestoneForm({ title: '', description: '', dueDate: '', deliverables: '' });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to create milestone.');
        }
    };

    const handleCreateTask = async (e) => {
        e.preventDefault();
        if (!selectedMilestoneForTask) return;
        try {
            await projectRiskService.createTask(selectedMilestoneForTask.id, taskForm);
            setShowTaskModal(false);
            setTaskForm({ title: '', description: '', priority: 'MEDIUM', dueDate: '', estimatedHours: 8, isBlocked: false, blockerReason: '' });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to create task.');
        }
    };

    const handleUpdateTaskStatus = async (task, newStatus) => {
        try {
            await projectRiskService.updateTask(task.id, {
                title: task.title,
                description: task.description,
                priority: task.priority,
                estimatedHours: task.estimatedHours,
                dueDate: task.dueDate,
                status: newStatus,
                isBlocked: task.isBlocked,
                blockerReason: task.blockerReason,
            });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to update task.');
        }
    };

    const handleToggleTaskBlocker = async (task) => {
        const newBlocked = !task.isBlocked;
        const reason = newBlocked ? prompt('Please enter blocker reason:', task.blockerReason || '') : null;
        if (newBlocked && !reason) return;

        try {
            await projectRiskService.updateTask(task.id, {
                title: task.title,
                description: task.description,
                priority: task.priority,
                estimatedHours: task.estimatedHours,
                dueDate: task.dueDate,
                status: task.status,
                isBlocked: newBlocked,
                blockerReason: reason
            });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to toggle blocker status.');
        }
    };

    const handleLogEffort = async (e) => {
        e.preventDefault();
        if (!selectedTaskForEffort) return;
        try {
            await projectRiskService.logEffort(selectedTaskForEffort.id, effortForm);
            setShowEffortModal(false);
            setEffortForm({ hoursSpent: 2, logDate: new Date().toISOString().split('T')[0], description: '' });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to log effort.');
        }
    };

    const handleAcknowledgeWarning = async (warningId) => {
        try {
            await projectRiskService.acknowledgeEarlyWarning(warningId);
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert('Failed to acknowledge warning.');
        }
    };

    const handleResolveWarning = async (warningId) => {
        try {
            await projectRiskService.resolveEarlyWarning(warningId);
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert('Failed to resolve warning.');
        }
    };

    const handleToggleMitigationStatus = async (action) => {
        const nextStatus = action.status === 'OPEN' ? 'IN_PROGRESS'
            : (action.status === 'IN_PROGRESS' ? 'COMPLETED' : 'OPEN');
        try {
            await projectRiskService.updateMitigationAction(action.id, { status: nextStatus });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert('Failed to update mitigation status.');
        }
    };

    const handleCreateCustomMitigation = async (e) => {
        e.preventDefault();
        const activeRisk = assessment?.identifiedRisks?.[0];
        if (!activeRisk) {
            alert('A risk must exist before adding a mitigation action.');
            return;
        }
        try {
            await projectRiskService.createCustomMitigationAction(activeRisk.id, mitigationForm);
            setShowCustomMitigationModal(false);
            setMitigationForm({ actionTitle: '', description: '', priority: 'HIGH', estimatedHours: 6, expectedBenefit: '' });
            await loadProjectData(selectedProjectId);
        } catch (err) {
            alert(err.response?.data?.message || 'Failed to create mitigation action.');
        }
    };

    return (
        <div className="space-y-8 pb-16">
            {/* Header & Project Selector */}
            <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div>
                    <div className="flex items-center gap-2">
                        <span className="text-2xl">🛡️</span>
                        <h1 className="text-2xl font-bold text-gray-900">Project Risk Analysis & Early Warning</h1>
                    </div>
                    <p className="text-sm text-gray-500 mt-1">
                        Continuous risk detection, schedule variance tracking, and explainable corrective mitigation.
                    </p>
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    <ProjectPicker
                        variant="compact"
                        label="Select Project:"
                        value={selectedProjectId}
                        onChange={(pid) => {
                            setActiveProjectId(pid);
                            navigate(pid ? `/risks/${pid}` : '/risks');
                        }}
                        className="flex items-center gap-2"
                    />

                    <button
                        onClick={handleReassess}
                        disabled={reassessing || !selectedProjectId}
                        className="px-4 py-2 bg-indigo-600 text-white text-xs font-semibold rounded-lg hover:bg-indigo-700 disabled:opacity-50 transition-colors flex items-center gap-1.5 shadow-sm shadow-indigo-100"
                    >
                        {reassessing ? 'Evaluating...' : '⚡ Reassess Risk'}
                    </button>
                </div>
            </div>

            {error && (
                <div className="p-4 bg-red-50 border border-red-200 text-red-700 rounded-xl text-sm flex items-center justify-between">
                    <span>{error}</span>
                    <button onClick={() => setError(null)} className="text-xs font-bold underline">Dismiss</button>
                </div>
            )}

            {/* Loading Indicator */}
            {loading && (
                <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center shadow-sm flex flex-col items-center justify-center space-y-3">
                    <div className="w-10 h-10 border-4 border-indigo-200 border-t-indigo-600 rounded-full animate-spin" />
                    <p className="text-sm font-semibold text-gray-700">Loading project risk assessment & execution backlog...</p>
                    <p className="text-xs text-gray-400">Fetching project-specific milestones, tasks, effort variance, and early warning signals.</p>
                </div>
            )}

            {!loading && !loadingProjects && !selectedProjectId && !error && (
                user?.role === 'STUDENT' ? (
                    <EmptyProjectState />
                ) : (
                    <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center shadow-sm text-sm text-gray-600">
                        Project risk execution view requires a student project selection.
                    </div>
                )
            )}

            {!loading && (assessment || progress) && (
                <>
                    {/* Notice when risk score has not been calculated yet */}
                    {!assessment && progress && (
                        <div className="p-4 bg-amber-50 border border-amber-200 rounded-2xl text-xs text-amber-900 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                            <span>
                                Risk assessment has not been generated for this project yet. You can manage milestones and log effort below, or run an initial risk calculation.
                            </span>
                            <button
                                type="button"
                                onClick={handleReassess}
                                disabled={reassessing}
                                className="px-3 py-1.5 bg-indigo-600 text-white font-semibold rounded-lg hover:bg-indigo-700 disabled:opacity-50 shrink-0"
                            >
                                {reassessing ? 'Evaluating...' : '⚡ Reassess Risk'}
                            </button>
                        </div>
                    )}

                    {/* Insufficient Execution Data Alert */}
                    {assessment?.hasExecutionData === false && (
                        <div className="p-4 bg-amber-50 border border-amber-200 rounded-2xl text-xs text-amber-900 flex items-start gap-3 shadow-xs">
                            <span className="text-xl">⚠️</span>
                            <div>
                                <p className="font-bold text-amber-950">Insufficient Execution Data Detected</p>
                                <p className="mt-0.5 text-amber-800 leading-relaxed">
                                    No milestones or tasks have been established yet for <strong>{assessment.projectTitle}</strong>.
                                    The current risk score ({assessment.overallRiskScore}/100) reflects baseline specification complexity and student skill-gap estimates.
                                    Establish project milestones and assign sprint tasks in the <strong>Milestones & Tasks</strong> tab to activate real-time schedule tracking, velocity monitoring, and early warning detection.
                                </p>
                            </div>
                        </div>
                    )}

                    {/* Risk Score & Explainable Banner */}
                    {assessment && (
                    <div className="bg-gradient-to-br from-gray-900 to-indigo-950 text-white rounded-2xl p-6 sm:p-8 shadow-xl">
                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-center">
                        {/* Score Gauge */}
                        <div className="flex items-center gap-6 border-b lg:border-b-0 lg:border-r border-gray-800 pb-6 lg:pb-0 lg:pr-6">
                            <div className="relative flex items-center justify-center h-28 w-28 shrink-0">
                                <svg className="w-full h-full transform -rotate-90" viewBox="0 0 36 36">
                                    <path
                                        className="text-gray-800"
                                        strokeWidth="3.5"
                                        stroke="currentColor"
                                        fill="none"
                                        d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
                                    />
                                    <path
                                        className={
                                            assessment.overallRiskScore >= 75 ? 'text-red-500'
                                                : assessment.overallRiskScore >= 50 ? 'text-orange-500'
                                                : assessment.overallRiskScore >= 25 ? 'text-amber-400'
                                                : 'text-emerald-400'
                                        }
                                        strokeDasharray={`${assessment.overallRiskScore}, 100`}
                                        strokeWidth="3.5"
                                        strokeLinecap="round"
                                        stroke="currentColor"
                                        fill="none"
                                        d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
                                    />
                                </svg>
                                <div className="absolute text-center">
                                    <span className="text-2xl font-black">{assessment.overallRiskScore}</span>
                                    <span className="block text-3xs uppercase tracking-wider text-gray-400">/ 100</span>
                                </div>
                            </div>

                            <div>
                                <div className="flex items-center gap-2 mb-1">
                                    <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold uppercase tracking-wider border ${severityBadge(assessment.riskLevel)}`}>
                                        {assessment.riskLevel} RISK
                                    </span>
                                </div>
                                <h3 className="text-lg font-bold text-white leading-tight">{assessment.projectTitle}</h3>
                                <p className="text-2xs text-gray-400 mt-1">
                                    Engine: <span className="text-indigo-300 font-semibold">{assessment.assessmentType}</span>
                                    {assessment.mlModelVersion && ` (${assessment.mlModelVersion})`}
                                </p>
                            </div>
                        </div>

                        {/* Explainable Reasoning */}
                        <div className="lg:col-span-2 space-y-3">
                            <h4 className="text-xs font-bold text-indigo-300 uppercase tracking-wider flex items-center gap-1.5">
                                <span>🔍</span> Explainable Risk Evidence
                            </h4>
                            <p className="text-xs text-gray-300 leading-relaxed bg-black/30 p-3.5 rounded-xl border border-white/5">
                                {assessment.explanation}
                            </p>

                            {/* 5 Component Bars */}
                            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 pt-1 text-2xs">
                                <div>
                                    <div className="flex justify-between text-gray-400 font-medium mb-1">
                                        <span>Schedule (30%)</span>
                                        <span className="font-bold text-white">{assessment.scheduleRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-gray-800 rounded-full overflow-hidden">
                                        <div className="h-full bg-indigo-500 rounded-full" style={{ width: `${assessment.scheduleRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-gray-400 font-medium mb-1">
                                        <span>Technical (25%)</span>
                                        <span className="font-bold text-white">{assessment.technicalRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-gray-800 rounded-full overflow-hidden">
                                        <div className="h-full bg-purple-500 rounded-full" style={{ width: `${assessment.technicalRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-gray-400 font-medium mb-1">
                                        <span>Resource (15%)</span>
                                        <span className="font-bold text-white">{assessment.resourceRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-gray-800 rounded-full overflow-hidden">
                                        <div className="h-full bg-blue-500 rounded-full" style={{ width: `${assessment.resourceRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-gray-400 font-medium mb-1">
                                        <span>Scope (15%)</span>
                                        <span className="font-bold text-white">{assessment.requirementRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-gray-800 rounded-full overflow-hidden">
                                        <div className="h-full bg-amber-500 rounded-full" style={{ width: `${assessment.requirementRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-gray-400 font-medium mb-1">
                                        <span>Quality (15%)</span>
                                        <span className="font-bold text-white">{assessment.qualityRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-gray-800 rounded-full overflow-hidden">
                                        <div className="h-full bg-emerald-500 rounded-full" style={{ width: `${assessment.qualityRiskScore}%` }} />
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                    )}

            {/* High-Level KPI Summary Grid */}
            {progress && (
                <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-3">
                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Completion</span>
                        <span className="text-2xl font-bold text-gray-900 mt-1 block">{progress.completionPercentage}%</span>
                        <div className="h-1.5 bg-gray-100 rounded-full mt-2 overflow-hidden">
                            <div className="h-full bg-emerald-500 rounded-full" style={{ width: `${progress.completionPercentage}%` }} />
                        </div>
                    </div>

                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Active Risks</span>
                        <span className={`text-2xl font-bold mt-1 block ${assessment?.activeRisksCount > 0 ? 'text-orange-600' : 'text-gray-900'}`}>
                            {assessment?.activeRisksCount || 0}
                        </span>
                        <span className="text-2xs text-gray-400 block mt-1">Identified across categories</span>
                    </div>

                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Critical Alerts</span>
                        <span className={`text-2xl font-bold mt-1 block ${assessment?.criticalWarningsCount > 0 ? 'text-red-600' : 'text-gray-900'}`}>
                            {assessment?.criticalWarningsCount || 0}
                        </span>
                        <span className="text-2xs text-gray-400 block mt-1">Requires immediate action</span>
                    </div>

                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Delayed Milestones</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.delayedMilestones > 0 ? 'text-red-600' : 'text-gray-900'}`}>
                            {progress.delayedMilestones}
                        </span>
                        <span className="text-2xs text-gray-400 block mt-1">of {progress.totalMilestones} total</span>
                    </div>

                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Overdue Tasks</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.overdueTasks > 0 ? 'text-amber-600' : 'text-gray-900'}`}>
                            {progress.overdueTasks}
                        </span>
                        <span className="text-2xs text-gray-400 block mt-1">{progress.blockedTasks} currently blocked</span>
                    </div>

                    <div className="bg-white rounded-xl border border-gray-100 p-4 shadow-sm">
                        <span className="text-2xs font-semibold text-gray-400 uppercase tracking-wider block">Effort Variance</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.effortVarianceHours > 0 ? 'text-rose-600' : 'text-gray-900'}`}>
                            {progress.effortVarianceHours > 0 ? `+${progress.effortVarianceHours}` : progress.effortVarianceHours}h
                        </span>
                        <span className="text-2xs text-gray-400 block mt-1">
                            {progress.actualEffortHours}h act / {progress.plannedEffortHours}h plan
                        </span>
                    </div>
                </div>
            )}

            {/* Interactive Tabs Navigation */}
            <div className="border-b border-gray-200 overflow-x-auto scrollbar-thin">
                <nav className="flex space-x-2 sm:space-x-4 text-xs sm:text-sm font-semibold min-w-max pb-1" aria-label="Risk Dashboard Navigation">
                    {[
                        { id: 'overview', label: '📊 Risk Overview', count: null },
                        { id: 'milestones', label: '📅 Milestones & Tasks', count: progress?.totalTasks },
                        { id: 'warnings', label: '🚨 Early Warning Center', count: assessment?.activeWarnings?.length },
                        { id: 'risks', label: '⚠️ Identified Risks', count: assessment?.activeRisksCount },
                        { id: 'mitigations', label: '💡 Corrective Mitigations', count: assessment?.recommendedMitigations?.length },
                        { id: 'timeline', label: '⏱️ Project Timeline', count: null },
                    ].map((tab) => (
                        <button
                            key={tab.id}
                            onClick={() => setActiveTab(tab.id)}
                            className={`pb-3.5 px-3 border-b-2 flex items-center gap-2 transition-all rounded-t-lg whitespace-nowrap ${
                                activeTab === tab.id
                                    ? 'border-indigo-600 text-indigo-600 bg-indigo-50/50 font-bold'
                                    : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300 hover:bg-gray-50/50 font-medium'
                            }`}
                        >
                            <span>{tab.label}</span>
                            {tab.count !== null && tab.count !== undefined && (
                                <span className={`px-2 py-0.5 rounded-full text-2xs ${activeTab === tab.id ? 'bg-indigo-100 text-indigo-800 font-bold' : 'bg-gray-100 text-gray-600'}`}>
                                    {tab.count}
                                </span>
                            )}
                        </button>
                    ))}
                </nav>
            </div>

            {/* Tab 1: Overview */}
            {activeTab === 'overview' && (
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                    {/* Schedule & Progress Health */}
                    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 space-y-4">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>⏱️</span> Schedule & Progress Health
                        </h3>
                        <div className="space-y-3">
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-gray-600">Task Completion Rate:</span>
                                <span className="font-bold text-gray-900">{progress?.metrics?.taskCompletionRate || 0}%</span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-gray-600">Remaining Effort:</span>
                                <span className="font-bold text-gray-900">
                                    {Math.max(0, (progress?.plannedEffortHours || 0) - (progress?.actualEffortHours || 0))} hours
                                </span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-gray-600">Estimated Project Duration Remaining:</span>
                                <span className="font-bold text-gray-900">{progress?.remainingDurationWeeks || 0} weeks</span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-gray-600">Target Pace to Complete on Time:</span>
                                <span className="font-bold text-indigo-600">{progress?.metrics?.velocityHoursPerWeek || 0} hrs/week</span>
                            </div>
                        </div>

                        <div className="mt-4 pt-4 border-t border-gray-100">
                            <h4 className="text-xs font-bold text-gray-800 mb-2">Milestone Completion Summary</h4>
                            <div className="space-y-2">
                                {progress?.milestones?.map((m) => (
                                    <div key={m.id} className="text-xs bg-gray-50 p-2.5 rounded-lg flex items-center justify-between">
                                        <div className="min-w-0 pr-2">
                                            <p className="font-semibold text-gray-800 truncate">{m.title}</p>
                                            <p className="text-3xs text-gray-400">Due: {m.dueDate || 'no due date'}</p>
                                        </div>
                                        <div className="flex items-center gap-2 shrink-0">
                                            <span className={`px-2 py-0.5 rounded text-3xs font-bold ${statusBadge(m.status)}`}>
                                                {m.status}
                                            </span>
                                            <span className="font-bold text-gray-700">{m.completionPercentage}%</span>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    </div>

                    {/* Top Recommended Corrective Actions */}
                    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 space-y-4">
                        <div className="flex items-center justify-between">
                            <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                <span>💡</span> Top Recommended Corrective Actions
                            </h3>
                            <button
                                onClick={() => setActiveTab('mitigations')}
                                className="text-xs text-indigo-600 font-semibold hover:underline"
                            >
                                View all ({assessment?.recommendedMitigations?.length || 0})
                            </button>
                        </div>

                        {assessment?.recommendedMitigations?.length === 0 ? (
                            <p className="text-xs text-gray-400 italic">No open mitigation actions required. All conditions within bounds.</p>
                        ) : (
                            <div className="space-y-3">
                                {assessment?.recommendedMitigations?.slice(0, 3).map((act) => (
                                    <div key={act.id} className="p-3.5 bg-gray-50 rounded-xl border border-gray-100 space-y-2">
                                        <div className="flex items-center justify-between">
                                            <h4 className="text-xs font-bold text-gray-900">{act.actionTitle}</h4>
                                            <span className={`px-2 py-0.5 rounded text-3xs font-bold border ${priorityBadge(act.priority)}`}>
                                                {act.priority}
                                            </span>
                                        </div>
                                        <p className="text-2xs text-gray-600">{act.description}</p>
                                        <div className="flex justify-between items-center text-3xs text-gray-400 pt-1 border-t border-gray-200/50">
                                            <span>Est. Effort: {act.estimatedHours || 0} hrs</span>
                                            <button
                                                onClick={() => handleToggleMitigationStatus(act)}
                                                className="text-indigo-600 font-bold hover:underline"
                                            >
                                                Status: {act.status} ➔
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* Tab 2: Milestones & Tasks */}
            {activeTab === 'milestones' && (
                <div className="space-y-6">
                    <div className="flex justify-between items-center">
                        <h3 className="text-base font-bold text-gray-900">Project Execution Backlog</h3>
                        <button
                            onClick={() => setShowMilestoneModal(true)}
                            className="px-3.5 py-2 bg-indigo-600 text-white text-xs font-bold rounded-lg hover:bg-indigo-700 transition-colors flex items-center gap-1 shadow-sm"
                        >
                            + Add Milestone
                        </button>
                    </div>

                    {progress?.milestones?.length === 0 ? (
                        <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center text-gray-400 space-y-3">
                            <span className="text-4xl">📅</span>
                            <p className="text-sm font-semibold text-gray-600">No milestones established yet.</p>
                            <p className="text-xs max-w-sm mx-auto">Create project milestones and assign tasks to enable execution tracking and early warning risk signals.</p>
                            <button
                                onClick={() => setShowMilestoneModal(true)}
                                className="mt-2 px-4 py-2 bg-indigo-600 text-white text-xs font-bold rounded-lg"
                            >
                                Create First Milestone
                            </button>
                        </div>
                    ) : (
                        <div className="space-y-4">
                            {progress?.milestones?.map((m) => (
                                <div key={m.id} className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                                    {/* Milestone Header */}
                                    <div className="p-5 border-b border-gray-100 flex flex-col md:flex-row md:items-center justify-between gap-3 bg-gray-50/50">
                                        <div>
                                            <div className="flex items-center gap-2">
                                                <h4 className="text-sm font-bold text-gray-900">{m.title}</h4>
                                                <span className={`px-2 py-0.5 rounded text-3xs font-bold border ${statusBadge(m.status)}`}>
                                                    {m.status}
                                                </span>
                                            </div>
                                            <p className="text-2xs text-gray-500 mt-0.5">{m.description || 'No description provided.'}</p>
                                        </div>

                                        <div className="flex items-center gap-4 text-xs">
                                            <div className="text-right">
                                                <span className="text-3xs text-gray-400 uppercase font-semibold block">Due Date</span>
                                                <span className="font-bold text-gray-800">{m.dueDate || 'no due date'}</span>
                                            </div>

                                            <div className="w-24">
                                                <span className="text-3xs text-gray-400 uppercase font-semibold block text-right">{m.completionPercentage}%</span>
                                                <div className="h-1.5 bg-gray-200 rounded-full mt-1 overflow-hidden">
                                                    <div className="h-full bg-emerald-500 rounded-full" style={{ width: `${m.completionPercentage}%` }} />
                                                </div>
                                            </div>

                                            <button
                                                onClick={() => {
                                                    setSelectedMilestoneForTask(m);
                                                    setShowTaskModal(true);
                                                }}
                                                className="px-3 py-1.5 bg-white border border-gray-200 rounded-lg text-2xs font-semibold text-gray-700 hover:bg-gray-50 shadow-2xs"
                                            >
                                                + Add Task
                                            </button>
                                        </div>
                                    </div>

                                    {/* Tasks Table */}
                                    <div className="p-4">
                                        {m.tasks?.length === 0 ? (
                                            <p className="text-xs text-gray-400 italic py-2 text-center">No tasks added to this milestone yet.</p>
                                        ) : (
                                            <div className="overflow-x-auto">
                                                <table className="w-full text-left text-xs">
                                                    <thead>
                                                        <tr className="text-3xs font-bold text-gray-400 uppercase border-b border-gray-100">
                                                            <th className="pb-2">Task</th>
                                                            <th className="pb-2">Priority</th>
                                                            <th className="pb-2">Status</th>
                                                            <th className="pb-2">Effort (Act/Plan)</th>
                                                            <th className="pb-2">Due</th>
                                                            <th className="pb-2">Blocker</th>
                                                            <th className="pb-2 text-right">Actions</th>
                                                        </tr>
                                                    </thead>
                                                    <tbody className="divide-y divide-gray-50">
                                                        {m.tasks?.map((t) => (
                                                            <tr key={t.id} className={t.isBlocked ? 'bg-red-50/40' : ''}>
                                                                <td className="py-2.5 font-medium text-gray-800 pr-3">
                                                                    <span>{t.title}</span>
                                                                    {t.isOverdue && (
                                                                        <span className="ml-2 px-1.5 py-0.2 bg-red-100 text-red-700 text-3xs font-bold rounded">OVERDUE</span>
                                                                    )}
                                                                </td>
                                                                <td className="py-2.5">
                                                                    <span className={`px-1.5 py-0.5 rounded text-3xs font-bold border ${priorityBadge(t.priority)}`}>
                                                                        {t.priority}
                                                                    </span>
                                                                </td>
                                                                <td className="py-2.5">
                                                                    <select
                                                                        value={t.status}
                                                                        onChange={(e) => handleUpdateTaskStatus(t, e.target.value)}
                                                                        className={`text-3xs font-bold px-2 py-1 rounded border ${statusBadge(t.status)}`}
                                                                    >
                                                                        <option value="NOT_STARTED">NOT_STARTED</option>
                                                                        <option value="IN_PROGRESS">IN_PROGRESS</option>
                                                                        <option value="BLOCKED">BLOCKED</option>
                                                                        <option value="COMPLETED">COMPLETED</option>
                                                                    </select>
                                                                </td>
                                                                <td className="py-2.5 text-gray-600 font-medium">
                                                                    {t.actualHours || 0}h / {t.estimatedHours || 0}h
                                                                </td>
                                                                <td className="py-2.5 text-gray-500">{t.dueDate || 'no due date'}</td>
                                                                <td className="py-2.5">
                                                                    <button
                                                                        onClick={() => handleToggleTaskBlocker(t)}
                                                                        className={`text-3xs font-bold px-2 py-0.5 rounded border ${t.isBlocked ? 'bg-red-600 text-white border-red-700' : 'bg-gray-100 text-gray-600 border-gray-200'}`}
                                                                    >
                                                                        {t.isBlocked ? '🚫 Blocked' : 'Clear'}
                                                                    </button>
                                                                </td>
                                                                <td className="py-2.5 text-right space-x-2">
                                                                    <button
                                                                        onClick={() => {
                                                                            setSelectedTaskForEffort(t);
                                                                            setShowEffortModal(true);
                                                                        }}
                                                                        className="text-indigo-600 font-semibold hover:underline text-2xs"
                                                                    >
                                                                        Log Effort
                                                                    </button>
                                                                </td>
                                                            </tr>
                                                        ))}
                                                    </tbody>
                                                </table>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* Tab 3: Early Warning Center */}
            {activeTab === 'warnings' && (
                <div className="space-y-4">
                    <div className="flex justify-between items-center">
                        <h3 className="text-base font-bold text-gray-900">Active Early Warning Signals</h3>
                        <span className="text-xs text-gray-500 font-medium">Auto-deduplicated proactive alerts</span>
                    </div>

                    {assessment?.activeWarnings?.length === 0 ? (
                        <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center text-gray-400 space-y-2">
                            <span className="text-4xl">🟢</span>
                            <p className="text-sm font-semibold text-gray-700">No Active Early Warnings</p>
                            <p className="text-xs">Milestones and development pace are within expected tolerances.</p>
                        </div>
                    ) : (
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                            {assessment?.activeWarnings?.map((w) => (
                                <div key={w.id} className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm space-y-3">
                                    <div className="flex items-center justify-between">
                                        <div className="flex items-center gap-2">
                                            <span className="text-xl">{categoryIcon(w.category)}</span>
                                            <h4 className="text-sm font-bold text-gray-900">{w.title}</h4>
                                        </div>
                                        <span className={`px-2.5 py-0.5 rounded text-3xs font-bold border ${severityBadge(w.severity)}`}>
                                            {w.severity}
                                        </span>
                                    </div>

                                    <div className="space-y-1.5 text-xs">
                                        <p className="text-gray-700 font-medium bg-red-50/50 p-2.5 rounded-lg border border-red-100/60">
                                            <strong>Trigger:</strong> {w.triggerReason}
                                        </p>
                                        {w.supportingData && (
                                            <p className="text-2xs text-gray-500 font-mono">
                                                {w.supportingData}
                                            </p>
                                        )}
                                        <p className="text-xs text-indigo-900 bg-indigo-50/50 p-2.5 rounded-lg border border-indigo-100/60">
                                            <strong>Recommended Action:</strong> {w.recommendedAction}
                                        </p>
                                    </div>

                                    <div className="flex items-center justify-between pt-2 border-t border-gray-100 text-2xs">
                                        <span className="text-gray-400">Detected: {new Date(w.detectedAt).toLocaleDateString()}</span>
                                        <div className="space-x-2">
                                            {!w.isAcknowledged && (
                                                <button
                                                    onClick={() => handleAcknowledgeWarning(w.id)}
                                                    className="px-2.5 py-1 bg-gray-100 hover:bg-gray-200 text-gray-700 font-semibold rounded text-3xs"
                                                >
                                                    Acknowledge
                                                </button>
                                            )}
                                            <button
                                                onClick={() => handleResolveWarning(w.id)}
                                                className="px-2.5 py-1 bg-emerald-600 hover:bg-emerald-700 text-white font-semibold rounded text-3xs"
                                            >
                                                Mark Resolved
                                            </button>
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* Tab 4: Identified Risks */}
            {activeTab === 'risks' && (
                <div className="space-y-4">
                    <h3 className="text-base font-bold text-gray-900">Categorized Project Risks</h3>

                    {assessment?.identifiedRisks?.length === 0 ? (
                        <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center text-gray-400">
                            <span className="text-4xl">🛡️</span>
                            <p className="text-sm font-semibold text-gray-600 mt-2">Zero Active Risks Detected</p>
                        </div>
                    ) : (
                        <div className="space-y-3">
                            {assessment?.identifiedRisks?.map((r) => (
                                <div key={r.id} className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm space-y-2.5">
                                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                                        <div className="flex items-center gap-2">
                                            <span className="text-lg">{categoryIcon(r.category)}</span>
                                            <h4 className="text-sm font-bold text-gray-900">{r.title}</h4>
                                            <span className="text-3xs text-gray-400 uppercase font-bold tracking-wider">({r.category})</span>
                                        </div>
                                        <div className="flex items-center gap-2">
                                            <span className="text-3xs font-semibold text-gray-500">Likelihood: {r.likelihood}</span>
                                            <span className="text-3xs font-semibold text-gray-500">Impact: {r.impact}</span>
                                            <span className={`px-2 py-0.5 rounded text-3xs font-bold border ${severityBadge(r.severity)}`}>
                                                {r.severity}
                                            </span>
                                        </div>
                                    </div>

                                    <p className="text-xs text-gray-700">{r.detectionReason}</p>

                                    {r.supportingEvidence && (
                                        <div className="text-2xs bg-gray-50 p-2 rounded-lg text-gray-500">
                                            <strong>Evidence:</strong> {r.supportingEvidence}
                                        </div>
                                    )}

                                    <div className="text-2xs text-indigo-800 bg-indigo-50/60 p-2.5 rounded-lg border border-indigo-100 flex items-start gap-2">
                                        <span>💡</span>
                                        <div>
                                            <strong>Mitigation:</strong> {r.recommendedMitigation}
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* Tab 5: Mitigation Recommendations */}
            {activeTab === 'mitigations' && (
                <div className="space-y-4">
                    <div className="flex justify-between items-center">
                        <div>
                            <h3 className="text-base font-bold text-gray-900">Personalized Corrective Actions</h3>
                            <p className="text-xs text-gray-500">Deterministic recommendations tailored to your project's bottlenecks.</p>
                        </div>
                        <button
                            onClick={() => setShowCustomMitigationModal(true)}
                            className="px-3.5 py-2 bg-indigo-600 text-white text-xs font-bold rounded-lg hover:bg-indigo-700 shadow-sm"
                        >
                            + Custom Action
                        </button>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {assessment?.recommendedMitigations?.map((m) => (
                            <div key={m.id} className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm space-y-3">
                                <div className="flex items-center justify-between">
                                    <h4 className="text-sm font-bold text-gray-900">{m.actionTitle}</h4>
                                    <span className={`px-2 py-0.5 rounded text-3xs font-bold border ${priorityBadge(m.priority)}`}>
                                        {m.priority}
                                    </span>
                                </div>

                                <p className="text-xs text-gray-600">{m.description}</p>

                                {m.expectedBenefit && (
                                    <div className="text-2xs bg-emerald-50 text-emerald-800 p-2 rounded-lg border border-emerald-100">
                                        <strong>Expected Benefit:</strong> {m.expectedBenefit}
                                    </div>
                                )}

                                <div className="flex justify-between items-center text-xs pt-2 border-t border-gray-100">
                                    <span className="text-2xs text-gray-400">Est. Hours: {m.estimatedHours || 0}h</span>
                                    <button
                                        onClick={() => handleToggleMitigationStatus(m)}
                                        className={`px-3 py-1 rounded-lg text-2xs font-bold border ${statusBadge(m.status)} hover:opacity-80 transition-opacity`}
                                    >
                                        Status: {m.status} ➔
                                    </button>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            )}

            {/* Tab 6: Timeline */}
            {activeTab === 'timeline' && (
                <div className="bg-white rounded-2xl border border-gray-100 p-6 shadow-sm space-y-4">
                    <h3 className="text-base font-bold text-gray-900">Project Gantt & Delivery Timeline</h3>
                    <div className="relative pl-6 border-l-2 border-indigo-200 space-y-6">
                        {progress?.timeline?.map((item, idx) => (
                            <div key={idx} className="relative">
                                <div className={`absolute -left-[31px] top-1 h-4 w-4 rounded-full border-2 border-white ${item.type === 'MILESTONE' ? 'bg-indigo-600' : 'bg-blue-400'}`} />
                                <div className="bg-gray-50 p-4 rounded-xl border border-gray-100 space-y-1">
                                    <div className="flex items-center justify-between">
                                        <div className="flex items-center gap-2">
                                            <span className="text-2xs font-bold uppercase tracking-wider text-gray-400">[{item.type}]</span>
                                            <h4 className="text-xs font-bold text-gray-800">{item.title}</h4>
                                        </div>
                                        <span className={`px-2 py-0.5 rounded text-3xs font-bold ${statusBadge(item.status)}`}>
                                            {item.status}
                                        </span>
                                    </div>
                                    <div className="flex justify-between text-2xs text-gray-500">
                                        <span>Target Due: {item.dueDate || 'Unscheduled'}</span>
                                        <span>Progress: {item.completionPercentage}%</span>
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            )}
                </>
            )}

            {/* Modal: Add Milestone */}
            {showMilestoneModal && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
                    <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
                        <h3 className="text-base font-bold text-gray-900">Add Project Milestone</h3>
                        <form onSubmit={handleCreateMilestone} className="space-y-3 text-xs">
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Milestone Title</label>
                                <input
                                    type="text"
                                    required
                                    value={milestoneForm.title}
                                    onChange={(e) => setMilestoneForm({ ...milestoneForm, title: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    placeholder="e.g. Data Pipeline & Baseline Ingestion"
                                />
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Target Due Date</label>
                                <input
                                    type="date"
                                    required
                                    value={milestoneForm.dueDate}
                                    onChange={(e) => setMilestoneForm({ ...milestoneForm, dueDate: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                />
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Deliverables</label>
                                <textarea
                                    value={milestoneForm.deliverables}
                                    onChange={(e) => setMilestoneForm({ ...milestoneForm, deliverables: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    rows="2"
                                    placeholder="Key deliverables produced by this milestone"
                                />
                            </div>
                            <div className="flex justify-end gap-2 pt-2">
                                <button type="button" onClick={() => setShowMilestoneModal(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
                                <button type="submit" className="px-4 py-1.5 bg-indigo-600 text-white rounded-lg font-bold">Save Milestone</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Modal: Add Task */}
            {showTaskModal && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
                    <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
                        <h3 className="text-base font-bold text-gray-900">Add Task to {selectedMilestoneForTask?.title}</h3>
                        <form onSubmit={handleCreateTask} className="space-y-3 text-xs">
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Task Title</label>
                                <input
                                    type="text"
                                    required
                                    value={taskForm.title}
                                    onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    placeholder="e.g. Implement Kafka message consumer"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-gray-700 font-semibold mb-1">Priority</label>
                                    <select
                                        value={taskForm.priority}
                                        onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}
                                        className="w-full border border-gray-300 rounded-lg p-2"
                                    >
                                        <option value="LOW">LOW</option>
                                        <option value="MEDIUM">MEDIUM</option>
                                        <option value="HIGH">HIGH</option>
                                        <option value="CRITICAL">CRITICAL</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-gray-700 font-semibold mb-1">Estimated Hours</label>
                                    <input
                                        type="number"
                                        min="1"
                                        value={taskForm.estimatedHours}
                                        onChange={(e) => setTaskForm({ ...taskForm, estimatedHours: Number(e.target.value) })}
                                        className="w-full border border-gray-300 rounded-lg p-2"
                                    />
                                </div>
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Task Due Date</label>
                                <input
                                    type="date"
                                    value={taskForm.dueDate}
                                    onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                />
                            </div>
                            <div className="flex justify-end gap-2 pt-2">
                                <button type="button" onClick={() => setShowTaskModal(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
                                <button type="submit" className="px-4 py-1.5 bg-indigo-600 text-white rounded-lg font-bold">Save Task</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Modal: Log Effort */}
            {showEffortModal && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
                    <div className="bg-white rounded-2xl max-w-sm w-full p-6 shadow-2xl space-y-4">
                        <h3 className="text-base font-bold text-gray-900">Log Actual Effort Hours</h3>
                        <p className="text-xs text-gray-500">For task: <strong>{selectedTaskForEffort?.title}</strong></p>
                        <form onSubmit={handleLogEffort} className="space-y-3 text-xs">
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Hours Spent</label>
                                <input
                                    type="number"
                                    step="0.5"
                                    min="0.5"
                                    required
                                    value={effortForm.hoursSpent}
                                    onChange={(e) => setEffortForm({ ...effortForm, hoursSpent: Number(e.target.value) })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                />
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Work Date</label>
                                <input
                                    type="date"
                                    required
                                    value={effortForm.logDate}
                                    onChange={(e) => setEffortForm({ ...effortForm, logDate: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                />
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Work Description</label>
                                <textarea
                                    value={effortForm.description}
                                    onChange={(e) => setEffortForm({ ...effortForm, description: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    rows="2"
                                    placeholder="Brief summary of activities completed"
                                />
                            </div>
                            <div className="flex justify-end gap-2 pt-2">
                                <button type="button" onClick={() => setShowEffortModal(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
                                <button type="submit" className="px-4 py-1.5 bg-indigo-600 text-white rounded-lg font-bold">Record Effort</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Modal: Custom Mitigation */}
            {showCustomMitigationModal && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
                    <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
                        <h3 className="text-base font-bold text-gray-900">Add Custom Mitigation Action</h3>
                        <form onSubmit={handleCreateCustomMitigation} className="space-y-3 text-xs">
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Action Title</label>
                                <input
                                    type="text"
                                    required
                                    value={mitigationForm.actionTitle}
                                    onChange={(e) => setMitigationForm({ ...mitigationForm, actionTitle: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    placeholder="e.g. Schedule Peer Review on DB Indexing"
                                />
                            </div>
                            <div>
                                <label className="block text-gray-700 font-semibold mb-1">Description</label>
                                <textarea
                                    value={mitigationForm.description}
                                    onChange={(e) => setMitigationForm({ ...mitigationForm, description: e.target.value })}
                                    className="w-full border border-gray-300 rounded-lg p-2"
                                    rows="2"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-gray-700 font-semibold mb-1">Priority</label>
                                    <select
                                        value={mitigationForm.priority}
                                        onChange={(e) => setMitigationForm({ ...mitigationForm, priority: e.target.value })}
                                        className="w-full border border-gray-300 rounded-lg p-2"
                                    >
                                        <option value="LOW">LOW</option>
                                        <option value="MEDIUM">MEDIUM</option>
                                        <option value="HIGH">HIGH</option>
                                        <option value="URGENT">URGENT</option>
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-gray-700 font-semibold mb-1">Estimated Hours</label>
                                    <input
                                        type="number"
                                        min="1"
                                        value={mitigationForm.estimatedHours}
                                        onChange={(e) => setMitigationForm({ ...mitigationForm, estimatedHours: Number(e.target.value) })}
                                        className="w-full border border-gray-300 rounded-lg p-2"
                                    />
                                </div>
                            </div>
                            <div className="flex justify-end gap-2 pt-2">
                                <button type="button" onClick={() => setShowCustomMitigationModal(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
                                <button type="submit" className="px-4 py-1.5 bg-indigo-600 text-white rounded-lg font-bold">Save Action</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}

            {/* Next Step Journey Card */}
            <div className="mt-8 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Step</p>
                    <h3 className="text-base font-bold text-gray-900 mt-0.5">Verify quality and prepare your defense</h3>
                    <p className="text-xs text-gray-600 mt-0.5">
                        Run quality checks, record software quality metrics, and practice viva questions before your final readiness check.
                    </p>
                </div>
                <Link
                    to="/quality"
                    className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
                >
                    <span>Next: Quality &amp; Viva</span>
                    <span>→</span>
                </Link>
            </div>
        </div>
    );
};

export default ProjectRiskDashboard;

