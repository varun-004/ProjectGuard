import React, { useState, useEffect, useContext } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import projectRiskService from '../services/projectRiskService';
import {
    Button,
    ChartWrapper,
    Icon,
    Input,
    Modal,
    Select,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
    Tabs,
    Textarea,
    buttonClasses,
} from '../components/ui';

// ─── Helpers ──────────────────────────────────────────────────────────────────

const severityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL':
        case 'HIGH':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'MEDIUM':
            return 'bg-warning-bg text-warning-fg border-warning/30';
        case 'LOW':
            return 'bg-success-bg text-success-fg border-success/30';
        default:
            return 'bg-surface-subtle text-ink-secondary border-border';
    }
};

const statusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'COMPLETED':
            return 'bg-success-bg text-success-fg border-success/30';
        case 'IN_PROGRESS':
            return 'bg-info-bg text-info-fg border-info/30';
        case 'DELAYED':
        case 'BLOCKED':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'UPCOMING':
        case 'NOT_STARTED':
            return 'bg-surface-subtle text-ink-secondary border-border';
        default:
            return 'bg-surface-subtle text-ink-secondary border-border';
    }
};

const priorityBadge = (priority) => {
    switch (priority?.toUpperCase()) {
        case 'CRITICAL':
        case 'URGENT':
        case 'HIGH':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'MEDIUM':
            return 'bg-info-bg text-info-fg border-info/30';
        default:
            return 'bg-surface-secondary text-ink-secondary border-border';
    }
};

const categoryIcon = (category) => {
    switch (category?.toUpperCase()) {
        case 'TECHNICAL': return 'wrench';
        case 'SCHEDULE': return 'clock';
        case 'RESOURCE': return 'users';
        case 'REQUIREMENT': return 'clipboardCheck';
        case 'QUALITY': return 'checkCircle';
        default: return 'alertTriangle';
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
    const [backlogQuery, setBacklogQuery] = useState('');
    const [backlogStatusFilter, setBacklogStatusFilter] = useState('ALL');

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
            <div className="bg-surface rounded-card border border-border shadow-card p-5 sm:p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div>
                    <div className="flex items-center gap-2">
                        <Icon name="shield" className="w-6 h-6 text-primary shrink-0" />
                        <h1 className="text-xl sm:text-2xl font-bold text-ink-primary">Project Risk Analysis &amp; Early Warning</h1>
                    </div>
                    <p className="text-sm text-ink-secondary mt-1">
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
                        className="flex flex-wrap items-center gap-2"
                    />

                    <Button
                        size="md"
                        className="min-h-[44px]"
                        onClick={handleReassess}
                        disabled={reassessing || !selectedProjectId}
                        loading={reassessing}
                    >
                        {reassessing ? 'Evaluating...' : 'Reassess Risk'}
                    </Button>
                </div>
            </div>

            {error && (
                <div role="alert" className="p-4 bg-danger-bg border border-danger/30 text-danger-fg rounded-card text-sm flex items-center justify-between gap-3">
                    <span>{error}</span>
                    <button type="button" onClick={() => setError(null)} className="min-h-[44px] min-w-[44px] px-2 text-xs font-bold underline cursor-pointer">Dismiss</button>
                </div>
            )}

            {/* Loading Indicator */}
            {loading && (
                <div className="bg-surface rounded-card border border-border p-12 text-center shadow-card flex flex-col items-center justify-center space-y-3">
                    <div className="w-10 h-10 border-4 border-brand-200 border-t-primary rounded-full animate-spin" />
                    <p className="text-sm font-semibold text-ink-primary">Loading project risk assessment & execution backlog...</p>
                    <p className="text-xs text-ink-muted-text">Fetching project-specific milestones, tasks, effort variance, and early warning signals.</p>
                </div>
            )}

            {!loading && !loadingProjects && !selectedProjectId && !error && (
                user?.role === 'STUDENT' ? (
                    <EmptyProjectState />
                ) : (
                    <div className="bg-surface rounded-card border border-border p-12 text-center shadow-card text-sm text-ink-secondary">
                        Project risk execution view requires a student project selection.
                    </div>
                )
            )}

            {!loading && (assessment || progress) && (
                <>
                    {/* Notice when risk score has not been calculated yet */}
                    {!assessment && progress && (
                        <div className="p-4 bg-warning-bg border border-warning/30 rounded-card text-xs text-warning-fg flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                            <span>
                                Risk assessment has not been generated for this project yet. You can manage milestones and log effort below, or run an initial risk calculation.
                            </span>
                            <button
                                type="button"
                                onClick={handleReassess}
                                disabled={reassessing}
                                className="px-3 py-1.5 bg-primary text-ink-on-dark font-semibold rounded-control hover:bg-primary-hover disabled:opacity-50 shrink-0 cursor-pointer"
                            >
                                {reassessing ? 'Evaluating...' : 'Reassess Risk'}
                            </button>
                        </div>
                    )}

                    {/* Insufficient Execution Data Alert */}
                    {assessment?.hasExecutionData === false && (
                        <div className="p-4 bg-warning-bg border border-warning/30 rounded-card text-xs text-warning-fg flex items-start gap-3 shadow-card">
                            <Icon name="alertTriangle" className="w-5 h-5 text-warning-fg shrink-0 mt-0.5" />
                            <div>
                                <p className="font-bold text-ink-primary">Insufficient Execution Data Detected</p>
                                <p className="mt-0.5 text-warning-fg leading-relaxed">
                                    No milestones or tasks have been established yet for <strong>{assessment.projectTitle}</strong>.
                                    The current risk score ({assessment.overallRiskScore}/100) reflects baseline specification complexity and student skill-gap estimates.
                                    Establish project milestones and assign sprint tasks in the <strong>Milestones & Tasks</strong> tab to activate real-time schedule tracking, velocity monitoring, and early warning detection.
                                </p>
                            </div>
                        </div>
                    )}

                    {/* Risk Score & Explainable Banner */}
                    {assessment && (
                    <section className="bg-navy text-ink-on-dark border border-sidebar-active rounded-panel p-6 sm:p-7 shadow-elevated">
                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-center">
                        {/* Score Gauge */}
                        <div className="flex items-center gap-6 border-b lg:border-b-0 lg:border-r border-white/10 pb-6 lg:pb-0 lg:pr-6">
                            <div className="relative flex items-center justify-center h-28 w-28 shrink-0">
                                <svg className="w-full h-full transform -rotate-90" viewBox="0 0 36 36">
                                    <path
                                        className="text-sidebar-hover"
                                        strokeWidth="3.5"
                                        stroke="currentColor"
                                        fill="none"
                                        d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
                                    />
                                    <path
                                        className={
                                            assessment.overallRiskScore >= 75 ? 'text-danger'
                                                : assessment.overallRiskScore >= 50 ? 'text-warning'
                                                : assessment.overallRiskScore >= 25 ? 'text-info'
                                                : 'text-success'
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
                                    <span className="text-2xl font-black text-ink-on-dark tabular-nums">{assessment.overallRiskScore}</span>
                                    <span className="block text-[10px] uppercase tracking-wider text-ink-secondary-on-dark">/ 100</span>
                                </div>
                            </div>

                            <div className="min-w-0">
                                <div className="flex items-center gap-2 mb-1.5">
                                    <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold uppercase tracking-wider border ${severityBadge(assessment.riskLevel)}`}>
                                        {assessment.riskLevel} RISK
                                    </span>
                                </div>
                                <h3 className="text-lg font-bold text-ink-on-dark leading-tight break-words">{assessment.projectTitle}</h3>
                                <p className="text-sm sm:text-xs text-ink-secondary-on-dark mt-1">
                                    Engine: <span className="text-ink-on-dark font-semibold">{assessment.assessmentType}</span>
                                    {assessment.mlModelVersion && ` (${assessment.mlModelVersion})`}
                                </p>
                            </div>
                        </div>

                        {/* Explainable Reasoning */}
                        <div className="lg:col-span-2 space-y-3 min-w-0">
                            <h4 className="text-xs font-bold text-ink-on-dark uppercase tracking-wider flex items-center gap-1.5">
                                <Icon name="search" className="w-3.5 h-3.5 text-accent" /> Explainable Risk Evidence
                            </h4>
                            <p className="text-sm sm:text-xs text-ink-secondary-on-dark leading-relaxed bg-sidebar-hover p-3.5 rounded-card border border-white/10 break-words">
                                {assessment.explanation}
                            </p>

                            {/* 5 Component Bars */}
                            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2.5 pt-1 text-[11px]">
                                <div>
                                    <div className="flex justify-between text-ink-secondary-on-dark font-medium mb-1">
                                        <span>Schedule (30%)</span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{assessment.scheduleRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-sidebar-hover rounded-full overflow-hidden">
                                        <div className="h-full bg-primary rounded-full" style={{ width: `${assessment.scheduleRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-ink-secondary-on-dark font-medium mb-1">
                                        <span>Technical (25%)</span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{assessment.technicalRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-sidebar-hover rounded-full overflow-hidden">
                                        <div className="h-full bg-accent rounded-full" style={{ width: `${assessment.technicalRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-ink-secondary-on-dark font-medium mb-1">
                                        <span>Resource (15%)</span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{assessment.resourceRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-sidebar-hover rounded-full overflow-hidden">
                                        <div className="h-full bg-info rounded-full" style={{ width: `${assessment.resourceRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-ink-secondary-on-dark font-medium mb-1">
                                        <span>Scope (15%)</span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{assessment.requirementRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-sidebar-hover rounded-full overflow-hidden">
                                        <div className="h-full bg-warning rounded-full" style={{ width: `${assessment.requirementRiskScore}%` }} />
                                    </div>
                                </div>

                                <div>
                                    <div className="flex justify-between text-ink-secondary-on-dark font-medium mb-1">
                                        <span>Quality (15%)</span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{assessment.qualityRiskScore}</span>
                                    </div>
                                    <div className="h-1.5 bg-sidebar-hover rounded-full overflow-hidden">
                                        <div className="h-full bg-success rounded-full" style={{ width: `${assessment.qualityRiskScore}%` }} />
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </section>
                    )}

            {/* High-Level KPI Summary Grid */}
            {progress && (
                <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-3">
                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Completion</span>
                        <span className="text-2xl font-bold text-ink-primary mt-1 block">{progress.completionPercentage}%</span>
                        <div className="h-1.5 bg-surface-subtle rounded-full mt-2 overflow-hidden">
                            <div className="h-full bg-success rounded-full" style={{ width: `${progress.completionPercentage}%` }} />
                        </div>
                    </div>

                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Active Risks</span>
                        <span className={`text-2xl font-bold mt-1 block ${assessment?.activeRisksCount > 0 ? 'text-warning-fg' : 'text-ink-primary'}`}>
                            {assessment?.activeRisksCount || 0}
                        </span>
                        <span className="text-[11px] text-ink-muted-text block mt-1">Identified across categories</span>
                    </div>

                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Critical Alerts</span>
                        <span className={`text-2xl font-bold mt-1 block ${assessment?.criticalWarningsCount > 0 ? 'text-danger-fg' : 'text-ink-primary'}`}>
                            {assessment?.criticalWarningsCount || 0}
                        </span>
                        <span className="text-[11px] text-ink-muted-text block mt-1">Requires immediate action</span>
                    </div>

                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Delayed Milestones</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.delayedMilestones > 0 ? 'text-danger-fg' : 'text-ink-primary'}`}>
                            {progress.delayedMilestones}
                        </span>
                        <span className="text-[11px] text-ink-muted-text block mt-1">of {progress.totalMilestones} total</span>
                    </div>

                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Overdue Tasks</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.overdueTasks > 0 ? 'text-warning-fg' : 'text-ink-primary'}`}>
                            {progress.overdueTasks}
                        </span>
                        <span className="text-[11px] text-ink-muted-text block mt-1">{progress.blockedTasks} currently blocked</span>
                    </div>

                    <div className="bg-surface rounded-card border border-border p-4 shadow-card">
                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wider block">Effort Variance</span>
                        <span className={`text-2xl font-bold mt-1 block ${progress.effortVarianceHours > 0 ? 'text-danger-fg' : 'text-ink-primary'}`}>
                            {progress.effortVarianceHours > 0 ? `+${progress.effortVarianceHours}` : progress.effortVarianceHours}h
                        </span>
                        <span className="text-[11px] text-ink-muted-text block mt-1">
                            {progress.actualEffortHours}h act / {progress.plannedEffortHours}h plan
                        </span>
                    </div>
                </div>
            )}

            {/* Interactive Tabs Navigation */}
            <Tabs
                tabs={[
                    { key: 'overview', label: 'Risk Overview', icon: 'trendingUp' },
                    { key: 'milestones', label: 'Milestones & Tasks', icon: 'clipboardCheck', count: progress?.totalTasks },
                    { key: 'warnings', label: 'Early Warning Center', icon: 'alertTriangle', count: assessment?.activeWarnings?.length },
                    { key: 'risks', label: 'Identified Risks', icon: 'shield', count: assessment?.activeRisksCount },
                    { key: 'mitigations', label: 'Corrective Mitigations', icon: 'sparkles', count: assessment?.recommendedMitigations?.length },
                    { key: 'timeline', label: 'Project Timeline', icon: 'clock' },
                ]}
                activeKey={activeTab}
                onChange={setActiveTab}
                ariaLabel="Risk Dashboard Navigation"
            />

            {/* Tab 1: Overview */}
            {activeTab === 'overview' && (
                <div className="space-y-6">
                {assessment && (
                    <ChartWrapper
                        title="5-Dimension Risk Weight Profile"
                        subtitle="Measured risk index across schedule, technical, resource, scope, and quality dimensions"
                        items={[
                            { label: 'Schedule (30%)', value: Math.round(assessment.scheduleRiskScore || 0), text: `${assessment.scheduleRiskScore ?? 0}/100`, tone: assessment.scheduleRiskScore >= 70 ? 'danger' : assessment.scheduleRiskScore >= 40 ? 'warning' : 'primary' },
                            { label: 'Technical (25%)', value: Math.round(assessment.technicalRiskScore || 0), text: `${assessment.technicalRiskScore ?? 0}/100`, tone: assessment.technicalRiskScore >= 70 ? 'danger' : assessment.technicalRiskScore >= 40 ? 'warning' : 'primary' },
                            { label: 'Resource (15%)', value: Math.round(assessment.resourceRiskScore || 0), text: `${assessment.resourceRiskScore ?? 0}/100`, tone: assessment.resourceRiskScore >= 70 ? 'danger' : assessment.resourceRiskScore >= 40 ? 'warning' : 'info' },
                            { label: 'Scope (15%)', value: Math.round(assessment.requirementRiskScore || 0), text: `${assessment.requirementRiskScore ?? 0}/100`, tone: assessment.requirementRiskScore >= 70 ? 'danger' : assessment.requirementRiskScore >= 40 ? 'warning' : 'info' },
                            { label: 'Quality (15%)', value: Math.round(assessment.qualityRiskScore || 0), text: `${assessment.qualityRiskScore ?? 0}/100`, tone: assessment.qualityRiskScore >= 70 ? 'danger' : assessment.qualityRiskScore >= 40 ? 'warning' : 'success' },
                        ]}
                        valueSuffix=" pts"
                        ariaLabel="Risk dimensions breakdown chart"
                    />
                )}
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                    {/* Schedule & Progress Health */}
                    <div className="bg-surface rounded-card border border-border shadow-card p-6 space-y-4">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="clock" className="w-4 h-4 text-primary" /> Schedule &amp; Progress Health
                        </h3>
                        <div className="space-y-3">
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-ink-secondary">Task Completion Rate:</span>
                                <span className="font-bold text-ink-primary">{progress?.metrics?.taskCompletionRate || 0}%</span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-ink-secondary">Remaining Effort:</span>
                                <span className="font-bold text-ink-primary">
                                    {Math.max(0, (progress?.plannedEffortHours || 0) - (progress?.actualEffortHours || 0))} hours
                                </span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-ink-secondary">Estimated Project Duration Remaining:</span>
                                <span className="font-bold text-ink-primary">{progress?.remainingDurationWeeks || 0} weeks</span>
                            </div>
                            <div className="flex justify-between items-center text-xs">
                                <span className="text-ink-secondary">Target Pace to Complete on Time:</span>
                                <span className="font-bold text-primary">{progress?.metrics?.velocityHoursPerWeek || 0} hrs/week</span>
                            </div>
                        </div>

                        <div className="mt-4 pt-4 border-t border-divider">
                            <h4 className="text-xs font-bold text-ink-primary mb-2">Milestone Completion Summary</h4>
                            <div className="space-y-2">
                                {progress?.milestones?.map((m) => (
                                    <div key={m.id} className="text-xs bg-surface-secondary border border-border p-2.5 rounded-control flex items-center justify-between">
                                        <div className="min-w-0 pr-2">
                                            <p className="text-sm sm:text-xs font-semibold text-ink-primary truncate">{m.title}</p>
                                            <p className="text-sm sm:text-xs text-ink-muted-text">Due: {m.dueDate || 'no due date'}</p>
                                        </div>
                                        <div className="flex items-center gap-2 shrink-0">
                                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold border ${statusBadge(m.status)}`}>
                                                {m.status}
                                            </span>
                                            <span className="font-bold text-ink-primary">{m.completionPercentage}%</span>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>
                    </div>

                    {/* Top Recommended Corrective Actions */}
                    <div className="bg-surface rounded-card border border-border shadow-card p-6 space-y-4">
                        <div className="flex items-center justify-between">
                            <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                <Icon name="sparkles" className="w-4 h-4 text-primary" /> Top Recommended Corrective Actions
                            </h3>
                            <button
                                onClick={() => setActiveTab('mitigations')}
                                className="min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs text-primary font-semibold hover:underline cursor-pointer"
                            >
                                View all ({assessment?.recommendedMitigations?.length || 0})
                            </button>
                        </div>

                        {assessment?.recommendedMitigations?.length === 0 ? (
                            <p className="text-sm sm:text-xs text-ink-muted-text italic">No open mitigation actions required. All conditions within bounds.</p>
                        ) : (
                            <div className="space-y-3">
                                {assessment?.recommendedMitigations?.slice(0, 3).map((act) => (
                                    <div key={act.id} className="p-3.5 bg-surface-secondary rounded-card border border-border space-y-2">
                                        <div className="flex items-center justify-between gap-2">
                                            <h4 className="text-sm sm:text-xs font-bold text-ink-primary">{act.actionTitle}</h4>
                                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold border shrink-0 ${priorityBadge(act.priority)}`}>
                                                {act.priority}
                                            </span>
                                        </div>
                                        <p className="text-sm sm:text-xs text-ink-secondary">{act.description}</p>
                                        <div className="flex justify-between items-center text-sm sm:text-xs text-ink-muted-text pt-1 border-t border-divider">
                                            <span>Est. Effort: {act.estimatedHours || 0} hrs</span>
                                            <button
                                                onClick={() => handleToggleMitigationStatus(act)}
                                                className="min-h-[44px] sm:min-h-0 px-2 text-primary font-bold hover:underline cursor-pointer"
                                            >
                                                Status: {act.status} →
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>
                </div>
                </div>
            )}

            {/* Tab 2: Milestones & Tasks */}
            {activeTab === 'milestones' && (() => {
                const normQ = backlogQuery.trim().toLowerCase();
                const hasFilter = Boolean(normQ || backlogStatusFilter !== 'ALL');
                return (
                <div className="space-y-6">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <h3 className="text-base font-bold text-ink-primary">Project Execution Backlog</h3>
                        <button
                            type="button"
                            onClick={() => setShowMilestoneModal(true)}
                            className="min-h-[44px] sm:min-h-[38px] px-3.5 py-2 bg-primary text-ink-on-dark text-sm sm:text-xs font-bold rounded-control hover:bg-primary-hover transition-colors flex items-center justify-center gap-1 shadow-card cursor-pointer"
                        >
                            + Add Milestone
                        </button>
                    </div>

                    {progress?.milestones?.length > 0 && (
                        <div className="bg-surface rounded-card border border-border p-4 shadow-card grid grid-cols-1 sm:grid-cols-3 gap-3 items-end">
                            <Input
                                label="Search backlog tasks"
                                type="search"
                                placeholder="Filter tasks by title..."
                                value={backlogQuery}
                                onChange={(e) => setBacklogQuery(e.target.value)}
                                containerClassName="sm:col-span-2"
                            />
                            <Select
                                label="Status"
                                value={backlogStatusFilter}
                                onChange={(e) => setBacklogStatusFilter(e.target.value)}
                            >
                                <option value="ALL">All Statuses</option>
                                <option value="NOT_STARTED">Not Started</option>
                                <option value="IN_PROGRESS">In Progress</option>
                                <option value="BLOCKED">Blocked</option>
                                <option value="COMPLETED">Completed</option>
                            </Select>
                        </div>
                    )}

                    {progress?.milestones?.length === 0 ? (
                        <div className="bg-surface rounded-card border border-border p-12 text-center text-ink-muted-text space-y-3">
                            <div className="mx-auto w-11 h-11 rounded-full bg-surface-subtle text-ink-secondary flex items-center justify-center"><Icon name="clipboardCheck" className="w-5 h-5" /></div>
                            <p className="text-sm font-semibold text-ink-primary">No milestones established yet.</p>
                            <p className="text-xs max-w-sm mx-auto">Create project milestones and assign tasks to enable execution tracking and early warning risk signals.</p>
                            <button
                                onClick={() => setShowMilestoneModal(true)}
                                className="mt-2 px-4 py-2 bg-primary text-ink-on-dark text-xs font-bold rounded-control cursor-pointer"
                            >
                                Create First Milestone
                            </button>
                        </div>
                    ) : (
                        <div className="space-y-4">
                            {progress?.milestones?.map((m) => (
                                <div key={m.id} className="bg-surface rounded-card border border-border shadow-card overflow-hidden">
                                    {/* Milestone Header */}
                                    <div className="p-5 border-b border-divider flex flex-col md:flex-row md:items-center justify-between gap-3 bg-surface-secondary">
                                        <div>
                                            <div className="flex items-center gap-2">
                                                <h4 className="text-sm font-bold text-ink-primary">{m.title}</h4>
                                                <span className={`px-2 py-0.5 rounded text-[10px] font-bold border ${statusBadge(m.status)}`}>
                                                    {m.status}
                                                </span>
                                            </div>
                                            <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">{m.description || 'No description provided.'}</p>
                                        </div>

                                        <div className="flex items-center gap-4 text-xs">
                                            <div className="text-right">
                                                <span className="text-[10px] text-ink-muted-text uppercase font-semibold block">Due Date</span>
                                                <span className="font-bold text-ink-primary">{m.dueDate || 'no due date'}</span>
                                            </div>

                                            <div className="w-24">
                                                <span className="text-[10px] text-ink-muted-text uppercase font-semibold block text-right">{m.completionPercentage}%</span>
                                                <div className="h-1.5 bg-surface-subtle rounded-full mt-1 overflow-hidden">
                                                    <div className="h-full bg-success rounded-full" style={{ width: `${m.completionPercentage}%` }} />
                                                </div>
                                            </div>

                                            <button
                                                onClick={() => {
                                                    setSelectedMilestoneForTask(m);
                                                    setShowTaskModal(true);
                                                }}
                                                className="min-h-[44px] sm:min-h-0 px-3 py-2 sm:py-1.5 bg-surface border border-input-border rounded-control text-sm sm:text-xs font-semibold text-ink-primary hover:bg-surface-secondary shadow-card cursor-pointer"
                                            >
                                                + Add Task
                                            </button>
                                        </div>
                                    </div>

                                    {/* Tasks Table */}
                                    <div className="p-4">
                                        {(() => {
                                            const rawTasks = m.tasks || [];
                                            const filteredTasks = hasFilter
                                                ? rawTasks.filter((t) => {
                                                    if (backlogStatusFilter !== 'ALL' && t.status !== backlogStatusFilter) return false;
                                                    if (normQ && !(t.title || '').toLowerCase().includes(normQ) && !(t.description || '').toLowerCase().includes(normQ)) return false;
                                                    return true;
                                                })
                                                : rawTasks;
                                            if (filteredTasks.length === 0) {
                                                return (
                                                    <p className="text-xs text-ink-muted-text italic py-2 text-center">
                                                        {hasFilter ? 'No tasks match current search/status filters.' : 'No tasks added to this milestone yet.'}
                                                    </p>
                                                );
                                            }
                                            return (
                                            <Table stackOnMobile ariaLabel={`Tasks for ${m.title}`}>
                                                <TableHead>
                                                    <TableRow>
                                                        <TableHeader>Task</TableHeader>
                                                        <TableHeader>Priority</TableHeader>
                                                        <TableHeader>Status</TableHeader>
                                                        <TableHeader>Effort (Act/Plan)</TableHeader>
                                                        <TableHeader>Due</TableHeader>
                                                        <TableHeader>Blocker</TableHeader>
                                                        <TableHeader className="text-right">Actions</TableHeader>
                                                    </TableRow>
                                                </TableHead>
                                                <TableBody>
                                                    {filteredTasks.map((t) => (
                                                        <TableRow key={t.id} className={`text-xs ${t.isBlocked ? 'bg-danger-bg/40' : ''}`}>
                                                            <TableCell label="Task" className="font-medium text-ink-primary pr-3">
                                                                <span>{t.title}</span>
                                                                {t.isOverdue && (
                                                                    <span className="ml-2 px-1.5 py-0.5 bg-danger-bg text-danger-fg text-[10px] font-bold rounded">OVERDUE</span>
                                                                )}
                                                            </TableCell>
                                                            <TableCell label="Priority">
                                                                <span className={`px-1.5 py-0.5 rounded text-[10px] font-bold border ${priorityBadge(t.priority)}`}>
                                                                    {t.priority}
                                                                </span>
                                                            </TableCell>
                                                            <TableCell label="Status">
                                                                <select
                                                                    aria-label={`Status for ${t.title}`}
                                                                    value={t.status}
                                                                    onChange={(e) => handleUpdateTaskStatus(t, e.target.value)}
                                                                    className={`text-sm sm:text-xs font-bold px-2 py-1.5 min-h-[44px] sm:min-h-[38px] rounded border cursor-pointer ${statusBadge(t.status)}`}
                                                                >
                                                                    <option value="NOT_STARTED">NOT_STARTED</option>
                                                                    <option value="IN_PROGRESS">IN_PROGRESS</option>
                                                                    <option value="BLOCKED">BLOCKED</option>
                                                                    <option value="COMPLETED">COMPLETED</option>
                                                                </select>
                                                            </TableCell>
                                                            <TableCell label="Effort (Act/Plan)" className="text-ink-secondary font-medium">
                                                                {t.actualHours || 0}h / {t.estimatedHours || 0}h
                                                            </TableCell>
                                                            <TableCell label="Due" className="text-ink-muted-text">{t.dueDate || 'no due date'}</TableCell>
                                                            <TableCell label="Blocker">
                                                                <button
                                                                    type="button"
                                                                    onClick={() => handleToggleTaskBlocker(t)}
                                                                    className={`text-sm sm:text-xs font-bold px-2.5 py-1.5 min-h-[44px] sm:min-h-[38px] rounded border cursor-pointer ${t.isBlocked ? 'bg-danger text-ink-on-dark border-danger' : 'bg-surface-subtle text-ink-secondary border-border'}`}
                                                                >
                                                                    {t.isBlocked ? 'Blocked' : 'Clear'}
                                                                </button>
                                                            </TableCell>
                                                            <TableCell label="Actions" className="text-right">
                                                                <button
                                                                    type="button"
                                                                    onClick={() => {
                                                                        setSelectedTaskForEffort(t);
                                                                        setShowEffortModal(true);
                                                                    }}
                                                                    className="min-h-[44px] sm:min-h-[38px] px-2.5 text-primary font-semibold hover:text-violet-text hover:underline text-sm sm:text-xs cursor-pointer"
                                                                >
                                                                    Log Effort
                                                                </button>
                                                            </TableCell>
                                                        </TableRow>
                                                    ))}
                                                </TableBody>
                                            </Table>
                                            );
                                        })()}
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
                );
            })()}

            {/* Tab 3: Early Warning Center */}
            {activeTab === 'warnings' && (
                <div className="space-y-4">
                    <div className="flex justify-between items-center">
                        <h3 className="text-base font-bold text-ink-primary">Active Early Warning Signals</h3>
                        <span className="text-xs text-ink-muted-text font-medium">Auto-deduplicated proactive alerts</span>
                    </div>

                    {assessment?.activeWarnings?.length === 0 ? (
                        <div className="bg-surface rounded-card border border-border p-12 text-center text-ink-muted-text space-y-2">
                            <div className="mx-auto w-11 h-11 rounded-full bg-success-bg text-success-fg flex items-center justify-center"><Icon name="checkCircle" className="w-5 h-5" /></div>
                            <p className="text-sm font-semibold text-ink-primary">No Active Early Warnings</p>
                            <p className="text-xs">Milestones and development pace are within expected tolerances.</p>
                        </div>
                    ) : (
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                            {assessment?.activeWarnings?.map((w) => (
                                <div key={w.id} className="bg-surface rounded-card border border-border p-5 shadow-card space-y-3">
                                    <div className="flex items-center justify-between">
                                        <div className="flex items-center gap-2">
                                            <Icon name={categoryIcon(w.category)} className="w-4 h-4 text-primary" />
                                            <h4 className="text-sm font-bold text-ink-primary">{w.title}</h4>
                                        </div>
                                        <span className={`px-2.5 py-0.5 rounded text-[10px] font-bold border ${severityBadge(w.severity)}`}>
                                            {w.severity}
                                        </span>
                                    </div>

                                    <div className="space-y-1.5 text-xs">
                                        <p className="text-ink-primary font-medium bg-danger-bg/60 p-2.5 rounded-control border border-danger/25">
                                            <strong>Trigger:</strong> {w.triggerReason}
                                        </p>
                                        {w.supportingData && (
                                            <p className="text-[11px] text-ink-muted-text font-mono">
                                                {w.supportingData}
                                            </p>
                                        )}
                                        <p className="text-xs text-primary bg-accent-soft/75 p-2.5 rounded-control border border-primary/20">
                                            <strong>Recommended Action:</strong> {w.recommendedAction}
                                        </p>
                                    </div>

                                    <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-divider text-[11px]">
                                        <span className="text-ink-muted-text">Detected: {new Date(w.detectedAt).toLocaleDateString()}</span>
                                        <div className="flex flex-wrap gap-2">
                                            {!w.isAcknowledged && (
                                                <button
                                                    type="button"
                                                    onClick={() => handleAcknowledgeWarning(w.id)}
                                                    className="min-h-[44px] sm:min-h-[34px] px-3 py-1.5 bg-surface-subtle hover:bg-divider text-ink-primary font-semibold rounded text-xs sm:text-[11px] cursor-pointer"
                                                >
                                                    Acknowledge
                                                </button>
                                            )}
                                            <button
                                                type="button"
                                                onClick={() => handleResolveWarning(w.id)}
                                                className="min-h-[44px] sm:min-h-[34px] px-3 py-1.5 bg-success hover:opacity-90 text-ink-on-dark font-semibold rounded text-xs sm:text-[11px] cursor-pointer"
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
                    <h3 className="text-base font-bold text-ink-primary">Categorized Project Risks</h3>

                    {assessment?.identifiedRisks?.length === 0 ? (
                        <div className="bg-surface rounded-card border border-border p-12 text-center text-ink-muted-text">
                            <div className="mx-auto w-11 h-11 rounded-full bg-success-bg text-success-fg flex items-center justify-center"><Icon name="shield" className="w-5 h-5" /></div>
                            <p className="text-sm font-semibold text-ink-primary mt-2">Zero Active Risks Detected</p>
                        </div>
                    ) : (
                        <div className="space-y-3">
                            {assessment?.identifiedRisks?.map((r) => (
                                <div key={r.id} className="bg-surface rounded-card border border-border p-5 shadow-card space-y-2.5">
                                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                                        <div className="flex items-center gap-2">
                                            <Icon name={categoryIcon(r.category)} className="w-4 h-4 text-primary" />
                                            <h4 className="text-sm font-bold text-ink-primary">{r.title}</h4>
                                            <span className="text-[10px] text-ink-muted-text uppercase font-bold tracking-wider">({r.category})</span>
                                        </div>
                                        <div className="flex items-center gap-2">
                                            <span className="text-[10px] font-semibold text-ink-muted-text">Likelihood: {r.likelihood}</span>
                                            <span className="text-[10px] font-semibold text-ink-muted-text">Impact: {r.impact}</span>
                                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold border ${severityBadge(r.severity)}`}>
                                                {r.severity}
                                            </span>
                                        </div>
                                    </div>

                                    <p className="text-xs text-ink-secondary">{r.detectionReason}</p>

                                    {r.supportingEvidence && (
                                        <div className="text-[11px] bg-surface-secondary p-2 rounded-control text-ink-secondary">
                                            <strong>Evidence:</strong> {r.supportingEvidence}
                                        </div>
                                    )}

                                    <div className="text-[11px] text-primary bg-accent-soft/75 p-2.5 rounded-control border border-primary/20 flex items-start gap-2">
                                        <Icon name="sparkles" className="w-4 h-4 text-primary shrink-0 mt-0.5" />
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
                            <h3 className="text-base font-bold text-ink-primary">Personalized Corrective Actions</h3>
                            <p className="text-xs text-ink-secondary">Deterministic recommendations tailored to your project's bottlenecks.</p>
                        </div>
                        <button
                            type="button"
                            onClick={() => setShowCustomMitigationModal(true)}
                            className="min-h-[44px] sm:min-h-[38px] px-3.5 py-2 bg-primary text-ink-on-dark text-sm sm:text-xs font-bold rounded-control hover:bg-primary-hover shadow-card cursor-pointer shrink-0"
                        >
                            + Custom Action
                        </button>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {assessment?.recommendedMitigations?.map((m) => (
                            <div key={m.id} className="bg-surface rounded-card border border-border p-5 shadow-card space-y-3">
                                <div className="flex items-center justify-between">
                                    <h4 className="text-sm font-bold text-ink-primary">{m.actionTitle}</h4>
                                    <span className={`px-2 py-0.5 rounded text-[10px] font-bold border ${priorityBadge(m.priority)}`}>
                                        {m.priority}
                                    </span>
                                </div>

                                <p className="text-xs text-ink-secondary">{m.description}</p>

                                {m.expectedBenefit && (
                                    <div className="text-[11px] bg-success-bg text-success-fg p-2 rounded-control border border-success/25">
                                        <strong>Expected Benefit:</strong> {m.expectedBenefit}
                                    </div>
                                )}

                                <div className="flex justify-between items-center text-xs pt-2 border-t border-divider">
                                    <span className="text-[11px] text-ink-muted-text">Est. Hours: {m.estimatedHours || 0}h</span>
                                    <button
                                        type="button"
                                        onClick={() => handleToggleMitigationStatus(m)}
                                        className={`min-h-[44px] sm:min-h-[34px] px-3 py-1.5 rounded-control text-xs sm:text-[11px] font-bold border ${statusBadge(m.status)} hover:opacity-80 transition-opacity cursor-pointer`}
                                    >
                                        Status: {m.status} →
                                    </button>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            )}

            {/* Tab 6: Timeline */}
            {activeTab === 'timeline' && (
                <div className="bg-surface rounded-card border border-border p-6 shadow-card space-y-4">
                    <h3 className="text-base font-bold text-ink-primary">Project Gantt & Delivery Timeline</h3>
                    <div className="relative pl-6 border-l-2 border-brand-200 space-y-6">
                        {progress?.timeline?.map((item, idx) => (
                            <div key={idx} className="relative">
                                <div className={`absolute -left-[31px] top-1 h-4 w-4 rounded-full border-2 border-surface ${item.type === 'MILESTONE' ? 'bg-primary' : 'bg-accent'}`} />
                                <div className="bg-surface-secondary p-4 rounded-card border border-border space-y-1">
                                    <div className="flex items-center justify-between">
                                        <div className="flex items-center gap-2">
                                            <span className="text-[11px] font-bold uppercase tracking-wider text-ink-muted-text">[{item.type}]</span>
                                            <h4 className="text-xs font-bold text-ink-primary">{item.title}</h4>
                                        </div>
                                        <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${statusBadge(item.status)}`}>
                                            {item.status}
                                        </span>
                                    </div>
                                    <div className="flex justify-between text-[11px] text-ink-secondary">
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
            <Modal
                open={showMilestoneModal}
                onClose={() => setShowMilestoneModal(false)}
                title="Add Project Milestone"
                size="sm"
            >
                <form onSubmit={handleCreateMilestone} className="space-y-4">
                    <Input
                        label="Milestone Title"
                        type="text"
                        required
                        value={milestoneForm.title}
                        onChange={(e) => setMilestoneForm({ ...milestoneForm, title: e.target.value })}
                        placeholder="e.g. Data Pipeline & Baseline Ingestion"
                    />
                    <Input
                        label="Target Due Date"
                        type="date"
                        required
                        value={milestoneForm.dueDate}
                        onChange={(e) => setMilestoneForm({ ...milestoneForm, dueDate: e.target.value })}
                    />
                    <Textarea
                        label="Deliverables"
                        value={milestoneForm.deliverables}
                        onChange={(e) => setMilestoneForm({ ...milestoneForm, deliverables: e.target.value })}
                        rows={2}
                        placeholder="Key deliverables produced by this milestone"
                    />
                    <div className="flex justify-end gap-2 pt-2">
                        <Button type="button" variant="outline" size="md" onClick={() => setShowMilestoneModal(false)}>Cancel</Button>
                        <Button type="submit" size="md">Save Milestone</Button>
                    </div>
                </form>
            </Modal>

            {/* Modal: Add Task */}
            <Modal
                open={showTaskModal}
                onClose={() => setShowTaskModal(false)}
                title={`Add Task to ${selectedMilestoneForTask?.title || 'Milestone'}`}
                size="sm"
            >
                <form onSubmit={handleCreateTask} className="space-y-4">
                    <Input
                        label="Task Title"
                        type="text"
                        required
                        value={taskForm.title}
                        onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })}
                        placeholder="e.g. Implement Kafka message consumer"
                    />
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <Select
                            label="Priority"
                            value={taskForm.priority}
                            onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}
                        >
                            <option value="LOW">LOW</option>
                            <option value="MEDIUM">MEDIUM</option>
                            <option value="HIGH">HIGH</option>
                            <option value="CRITICAL">CRITICAL</option>
                        </Select>
                        <Input
                            label="Estimated Hours"
                            type="number"
                            min="1"
                            value={taskForm.estimatedHours}
                            onChange={(e) => setTaskForm({ ...taskForm, estimatedHours: Number(e.target.value) })}
                        />
                    </div>
                    <Input
                        label="Task Due Date"
                        type="date"
                        value={taskForm.dueDate}
                        onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })}
                    />
                    <div className="flex justify-end gap-2 pt-2">
                        <Button type="button" variant="outline" size="md" onClick={() => setShowTaskModal(false)}>Cancel</Button>
                        <Button type="submit" size="md">Save Task</Button>
                    </div>
                </form>
            </Modal>

            {/* Modal: Log Effort */}
            <Modal
                open={showEffortModal}
                onClose={() => setShowEffortModal(false)}
                title="Log Actual Effort Hours"
                description={selectedTaskForEffort?.title ? `For task: ${selectedTaskForEffort.title}` : undefined}
                size="sm"
            >
                <form onSubmit={handleLogEffort} className="space-y-4">
                    <Input
                        label="Hours Spent"
                        type="number"
                        step="0.5"
                        min="0.5"
                        required
                        value={effortForm.hoursSpent}
                        onChange={(e) => setEffortForm({ ...effortForm, hoursSpent: Number(e.target.value) })}
                    />
                    <Input
                        label="Work Date"
                        type="date"
                        required
                        value={effortForm.logDate}
                        onChange={(e) => setEffortForm({ ...effortForm, logDate: e.target.value })}
                    />
                    <Textarea
                        label="Work Description"
                        value={effortForm.description}
                        onChange={(e) => setEffortForm({ ...effortForm, description: e.target.value })}
                        rows={2}
                        placeholder="Brief summary of activities completed"
                    />
                    <div className="flex justify-end gap-2 pt-2">
                        <Button type="button" variant="outline" size="md" onClick={() => setShowEffortModal(false)}>Cancel</Button>
                        <Button type="submit" size="md">Record Effort</Button>
                    </div>
                </form>
            </Modal>

            {/* Modal: Custom Mitigation */}
            <Modal
                open={showCustomMitigationModal}
                onClose={() => setShowCustomMitigationModal(false)}
                title="Add Custom Mitigation Action"
                size="sm"
            >
                <form onSubmit={handleCreateCustomMitigation} className="space-y-4">
                    <Input
                        label="Action Title"
                        type="text"
                        required
                        value={mitigationForm.actionTitle}
                        onChange={(e) => setMitigationForm({ ...mitigationForm, actionTitle: e.target.value })}
                        placeholder="e.g. Schedule Peer Review on DB Indexing"
                    />
                    <Textarea
                        label="Description"
                        value={mitigationForm.description}
                        onChange={(e) => setMitigationForm({ ...mitigationForm, description: e.target.value })}
                        rows={2}
                    />
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <Select
                            label="Priority"
                            value={mitigationForm.priority}
                            onChange={(e) => setMitigationForm({ ...mitigationForm, priority: e.target.value })}
                        >
                            <option value="LOW">LOW</option>
                            <option value="MEDIUM">MEDIUM</option>
                            <option value="HIGH">HIGH</option>
                            <option value="URGENT">URGENT</option>
                        </Select>
                        <Input
                            label="Estimated Hours"
                            type="number"
                            min="1"
                            value={mitigationForm.estimatedHours}
                            onChange={(e) => setMitigationForm({ ...mitigationForm, estimatedHours: Number(e.target.value) })}
                        />
                    </div>
                    <div className="flex justify-end gap-2 pt-2">
                        <Button type="button" variant="outline" size="md" onClick={() => setShowCustomMitigationModal(false)}>Cancel</Button>
                        <Button type="submit" size="md">Save Action</Button>
                    </div>
                </form>
            </Modal>

            {/* Next Step Journey Card */}
            <div className="mt-8 bg-accent-soft/75 border border-primary/20 rounded-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-sm sm:text-xs font-bold uppercase tracking-wider text-primary">Next Step</p>
                    <h3 className="text-base font-bold text-ink-primary mt-0.5">Verify quality and prepare your defense</h3>
                    <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                        Run quality checks, record software quality metrics, and practice viva questions before your final readiness check.
                    </p>
                </div>
                <Link
                    to="/quality"
                    className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
                >
                    <span>Next: Quality &amp; Viva</span>
                    <Icon name="arrowRight" className="w-4 h-4" />
                </Link>
            </div>
        </div>
    );
};

export default ProjectRiskDashboard;

