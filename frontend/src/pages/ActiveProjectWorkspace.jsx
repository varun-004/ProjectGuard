import React, { useState, useEffect, useContext, useCallback } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import projectRiskService from '../services/projectRiskService';
import roadmapService from '../services/roadmapService';
import effortEstimationService from '../services/effortEstimationService';
import teamService from '../services/teamService';
import learningService from '../services/learningService';
import {
    Badge,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ChartWrapper,
    ErrorState,
    Icon,
    PageHeader,
    SkeletonCard,
    UnavailableState,
    buttonClasses,
} from '../components/ui';

const formatOrUnavailable = (value, suffix = '') =>
    value != null && value !== '' ? `${value}${suffix}` : 'Not available';

export default function ActiveProjectWorkspace() {
    const { projectId: urlProjectId } = useParams();
    const { user } = useContext(AuthContext);
    const { activeProjectId, setActiveProjectId, projects, loading: loadingProjects } = useActiveProject();

    const numericUrlId = urlProjectId ? Number(urlProjectId) : null;
    useEffect(() => {
        if (numericUrlId && numericUrlId !== activeProjectId) {
            setActiveProjectId(numericUrlId);
        }
    }, [numericUrlId, activeProjectId, setActiveProjectId]);

    const selectedProjectId = numericUrlId || activeProjectId;
    const currentProject = projects.find((p) => Number(p.projectId || p.id) === Number(selectedProjectId)) || null;

    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [progress, setProgress] = useState(null);
    const [assessment, setAssessment] = useState(null);
    const [roadmap, setRoadmap] = useState(null);
    const [effort, setEffort] = useState(null);
    const [teamDashboard, setTeamDashboard] = useState(null);
    const [learningPaths, setLearningPaths] = useState([]);

    const loadWorkspace = useCallback(async (pid) => {
        if (!pid) return;
        setLoading(true);
        setError('');
        try {
            const [progRes, riskRes, msRes, mapRes, effRes, teamsRes, learnRes] = await Promise.allSettled([
                projectRiskService.getProjectProgress(pid),
                projectRiskService.getLatestRiskScore(pid),
                projectRiskService.getMilestones(pid),
                roadmapService.getRoadmap(pid),
                effortEstimationService.getLatestEffort(pid),
                teamService.getMyTeams(),
                learningService.getMyLearningPaths(),
            ]);

            const progData = progRes.status === 'fulfilled' && progRes.value?.data
                ? { ...progRes.value.data }
                : null;
            const msList = msRes.status === 'fulfilled' && Array.isArray(msRes.value?.data)
                ? msRes.value.data
                : null;
            if (progData && msList) {
                progData.milestones = msList;
                setProgress(progData);
            } else if (progData) {
                setProgress(progData);
            } else if (msList) {
                setProgress({
                    milestones: msList,
                    totalTasks: msList.reduce((sum, m) => sum + (m.tasks?.length || 0), 0),
                });
            } else {
                setProgress(null);
            }

            setAssessment(riskRes.status === 'fulfilled' ? (riskRes.value?.data || null) : null);
            setRoadmap(mapRes.status === 'fulfilled' ? (mapRes.value || null) : null);
            setEffort(effRes.status === 'fulfilled' ? (effRes.value || null) : null);
            setLearningPaths(
                learnRes.status === 'fulfilled' && Array.isArray(learnRes.value?.data)
                    ? learnRes.value.data
                    : []
            );

            const fatal = [progRes, riskRes, msRes, mapRes, effRes, teamsRes, learnRes].find(
                (r) => r.status === 'rejected' && (!r.reason?.response || r.reason.response.status >= 500)
            );
            if (fatal) {
                setError(fatal.reason?.response?.data?.message || fatal.reason?.message || 'Some project data could not be loaded from the server.');
            }

            if (teamsRes.status === 'fulfilled' && Array.isArray(teamsRes.value?.data)) {
                const matchingTeam = teamsRes.value.data.find(
                    (t) => Number(t.projectId) === Number(pid) && t.currentUserInviteStatus === 'ACTIVE'
                );
                if (matchingTeam) {
                    try {
                        const tdRes = await teamService.getTeamDashboard(matchingTeam.id);
                        setTeamDashboard(tdRes.data || null);
                    } catch (tdErr) {
                        if (!tdErr.response || tdErr.response.status >= 500) {
                            setError(tdErr.response?.data?.message || 'Unable to load team collaboration summary.');
                        }
                        setTeamDashboard(null);
                    }
                } else {
                    setTeamDashboard(null);
                }
            } else {
                setTeamDashboard(null);
            }
        } catch (err) {
            setError(err.response?.data?.message || err.message || 'Failed to load workspace telemetry.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        if (selectedProjectId) {
            loadWorkspace(selectedProjectId);
        } else {
            setProgress(null);
            setAssessment(null);
            setRoadmap(null);
            setEffort(null);
            setTeamDashboard(null);
            setLearningPaths([]);
        }
    }, [selectedProjectId, loadWorkspace]);

    const allMilestones = Array.isArray(progress?.milestones)
        ? progress.milestones
        : Array.isArray(roadmap?.milestones)
            ? roadmap.milestones
            : [];
    const upcomingMilestones = allMilestones.filter((m) => m.status !== 'COMPLETED');
    const allTasks = allMilestones.flatMap((m) => (Array.isArray(m.tasks) ? m.tasks : []));
    const pendingTasks = allTasks.filter((t) => t.status !== 'COMPLETED');

    const projectLearningPaths = learningPaths.filter(
        (lp) => !lp.projectId || Number(lp.projectId) === Number(selectedProjectId)
    );

    const activeRisks = Array.isArray(assessment?.identifiedRisks) ? assessment.identifiedRisks : [];
    const completionPct = progress?.metrics?.taskCompletionRate;
    const plannedHours = effort?.totalEstimatedHours ?? progress?.plannedEffortHours ?? null;
    const actualHours = progress?.actualEffortHours ?? null;

    return (
        <div className="space-y-6 pb-12">
            <PageHeader
                eyebrow="Read-Only Overview · Build Stage"
                icon="folderKanban"
                title="Active Project Workspace"
                description="Unified real-time snapshot across roadmap progress, tasks, effort, risks, team, and learning paths."
                actions={
                    <div className="bg-surface-secondary rounded-card p-3.5 border border-border min-w-0 w-full">
                        <ProjectPicker
                            label="Active Project"
                            value={activeProjectId}
                            onChange={(pid) => setActiveProjectId(pid)}
                        />
                    </div>
                }
            />

            {error && (
                <ErrorState
                    message={error}
                    onRetry={selectedProjectId ? () => loadWorkspace(selectedProjectId) : undefined}
                />
            )}

            {!selectedProjectId && !loadingProjects ? (
                user?.role === 'STUDENT' ? (
                    <EmptyProjectState />
                ) : (
                    <UnavailableState
                        title="Student account required"
                        message="Switch to a student account to view the active project workspace."
                    />
                )
            ) : loading ? (
                <div className="space-y-6">
                    <SkeletonCard lines={3} />
                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                        <SkeletonCard lines={4} />
                        <SkeletonCard lines={4} />
                    </div>
                </div>
            ) : (
                <div className="space-y-6">
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6 space-y-5">
                        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                            <div className="min-w-0 space-y-1.5">
                                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                    <Icon name="folderKanban" className="w-3.5 h-3.5 text-accent" />
                                    <span>Active Execution Telemetry</span>
                                </span>
                                <h2 className="text-xl sm:text-2xl font-bold text-ink-on-dark break-words">
                                    {currentProject?.title || `Project #${selectedProjectId}`}
                                </h2>
                                <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                                    Domain: {formatOrUnavailable(currentProject?.domain)} · Complexity:{' '}
                                    {formatOrUnavailable(currentProject?.complexityLevel || currentProject?.complexity)}
                                </p>
                            </div>
                            <div className="flex flex-wrap gap-2 shrink-0">
                                <Link
                                    to="/recommendations"
                                    className="inline-flex items-center justify-center min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm sm:text-xs font-semibold transition-colors"
                                >
                                    Project Details
                                </Link>
                                <Link
                                    to="/plan?tab=roadmap"
                                    className="inline-flex items-center justify-center min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm sm:text-xs font-semibold transition-colors"
                                >
                                    Open Plan Workspace
                                </Link>
                                <Link
                                    to={`/risks/${selectedProjectId}`}
                                    className="inline-flex items-center justify-center gap-1.5 min-h-[44px] px-4 py-2 rounded-control bg-primary hover:bg-primary-hover text-ink-on-dark text-sm sm:text-xs font-semibold transition-colors"
                                >
                                    <span>Execution &amp; Risks</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            </div>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
                            <div className="p-4 rounded-card bg-sidebar-hover border border-white/10">
                                <div className="text-xs text-ink-secondary-on-dark">Task Progress</div>
                                <div className="text-2xl font-bold text-ink-on-dark mt-1 tabular-nums">
                                    {completionPct != null ? `${Math.round(completionPct)}%` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-ink-secondary-on-dark mt-0.5">
                                    {allTasks.length > 0 ? `${allTasks.length - pendingTasks.length}/${allTasks.length} tasks done` : 'No tasks tracked'}
                                </div>
                            </div>

                            <div className="p-4 rounded-card bg-sidebar-hover border border-white/10">
                                <div className="text-xs text-ink-secondary-on-dark">Planned vs Actual Effort</div>
                                <div className="text-2xl font-bold text-ink-on-dark mt-1 tabular-nums">
                                    {plannedHours != null ? `${Math.round(plannedHours)}h` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-ink-secondary-on-dark mt-0.5">
                                    Actual logged: {actualHours != null ? `${actualHours}h` : 'Not available'}
                                    {effort?.teamSize != null && effort?.weeklyAvailabilityHours != null
                                        ? ` · Team ${effort.teamSize} (${effort.weeklyAvailabilityHours}h/wk)`
                                        : ''}
                                </div>
                                {effort?.totalEstimatedHours != null && roadmap?.totalEstimatedHours != null && Math.abs(effort.totalEstimatedHours - roadmap.totalEstimatedHours) > 0.5 && (
                                    <div className="text-[11px] text-warning mt-1">
                                        Roadmap tasks total {roadmap.totalEstimatedHours}h (re-sync roadmap in Plan to align)
                                    </div>
                                )}
                            </div>

                            <div className="p-4 rounded-card bg-sidebar-hover border border-white/10">
                                <div className="text-xs text-ink-secondary-on-dark">Risk Health</div>
                                <div className="text-2xl font-bold text-ink-on-dark mt-1 break-words">
                                    {assessment?.overallRiskScore != null ? `${assessment.overallRiskScore} (${assessment.riskLevel || 'MEASURED'})` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-ink-secondary-on-dark mt-0.5">
                                    Active risks: {assessment ? activeRisks.length : 'Not available'}
                                </div>
                            </div>

                            <div className="p-4 rounded-card bg-sidebar-hover border border-white/10">
                                <div className="text-xs text-ink-secondary-on-dark">Roadmap Status</div>
                                <div className="text-2xl font-bold text-ink-on-dark mt-1 break-words">
                                    {roadmap?.status || 'Not available'}
                                </div>
                                <div className="text-[11px] text-ink-secondary-on-dark mt-0.5">
                                    Milestones: {allMilestones.length > 0 ? allMilestones.length : 'Not available'}
                                </div>
                            </div>
                        </div>
                    </section>

                    <ChartWrapper
                        title="Milestone Completion Snapshot"
                        subtitle="Completion telemetry across tracked project milestones"
                        items={allMilestones.slice(0, 6).map((m, idx) => ({
                            label: `M${idx + 1} · ${m.title}`,
                            value: Math.max(0, Math.min(100, Math.round(m.completionPercentage ?? (m.status === 'COMPLETED' ? 100 : 0)))),
                            text: `${Math.round(m.completionPercentage ?? (m.status === 'COMPLETED' ? 100 : 0))}% (${m.status})`,
                            tone: m.status === 'COMPLETED' ? 'success' : m.status === 'DELAYED' ? 'danger' : 'primary',
                        }))}
                        valueSuffix="%"
                        empty={allMilestones.length === 0}
                        emptyTitle="No milestone telemetry available"
                        emptyDescription="Generate a project roadmap or add milestones in Execution & Risks."
                        ariaLabel="Milestone progress bar chart"
                    />

                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                        <Card>
                            <CardHeader
                                actions={
                                    <Link to={`/risks/${selectedProjectId}`} className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:underline">
                                        <span>Manage Milestones</span>
                                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                    </Link>
                                }
                            >
                                <CardTitle>Upcoming Milestones</CardTitle>
                            </CardHeader>
                            <CardBody>
                                {allMilestones.length === 0 ? (
                                    <p className="text-sm sm:text-xs text-ink-secondary">Not available — generate a roadmap or add milestones first.</p>
                                ) : upcomingMilestones.length === 0 ? (
                                    <p className="text-sm sm:text-xs text-success-fg font-medium">All {allMilestones.length} milestones completed.</p>
                                ) : (
                                    <ul className="space-y-2">
                                        {upcomingMilestones.slice(0, 5).map((m) => (
                                            <li key={m.id} className="p-3 rounded-control bg-surface-secondary border border-border flex items-center justify-between gap-2 text-xs">
                                                <div className="min-w-0">
                                                    <div className="font-semibold text-ink-primary break-words">{m.title}</div>
                                                    <div className="text-ink-muted-text">Due: {m.dueDate || 'No due date'}</div>
                                                </div>
                                                <Badge size="sm" variant="primary" className="shrink-0">{m.status}</Badge>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </CardBody>
                        </Card>

                        <Card>
                            <CardHeader
                                actions={
                                    <Link to={`/risks/${selectedProjectId}`} className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:underline">
                                        <span>Track Execution</span>
                                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                    </Link>
                                }
                            >
                                <CardTitle>Pending Tasks</CardTitle>
                            </CardHeader>
                            <CardBody>
                                {allTasks.length === 0 ? (
                                    <p className="text-sm sm:text-xs text-ink-secondary">Not available — no tasks created yet.</p>
                                ) : pendingTasks.length === 0 ? (
                                    <p className="text-sm sm:text-xs text-success-fg font-medium">All {allTasks.length} tasks completed.</p>
                                ) : (
                                    <ul className="space-y-2">
                                        {pendingTasks.slice(0, 5).map((t) => (
                                            <li key={t.id} className="p-3 rounded-control bg-surface-secondary border border-border flex items-center justify-between gap-2 text-xs">
                                                <div className="min-w-0">
                                                    <div className="font-semibold text-ink-primary break-words">{t.title}</div>
                                                    <div className="text-ink-muted-text">Priority: {t.priority || 'MEDIUM'} · Due: {t.dueDate || 'No due date'}</div>
                                                </div>
                                                <Badge size="sm" variant={t.isBlocked ? 'danger' : 'neutral'} className="shrink-0">
                                                    {t.isBlocked ? 'BLOCKED' : t.status}
                                                </Badge>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </CardBody>
                        </Card>

                        <Card>
                            <CardHeader
                                actions={
                                    <Link to="/teams" className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:underline">
                                        <span>Open Team Page</span>
                                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                    </Link>
                                }
                            >
                                <CardTitle>Team Collaboration</CardTitle>
                            </CardHeader>
                            <CardBody>
                                {!teamDashboard?.team ? (
                                    <p className="text-sm sm:text-xs text-ink-secondary">Not available — no active team linked to this project.</p>
                                ) : (
                                    <div className="space-y-2 text-xs">
                                        <div className="font-semibold text-ink-primary">{teamDashboard.team.name}</div>
                                        <div className="text-ink-secondary">
                                            Members ({teamDashboard.members?.length ?? 0}):{' '}
                                            {Array.isArray(teamDashboard.members) && teamDashboard.members.length > 0
                                                ? teamDashboard.members.map((m) => `${m.username || m.name} (${m.teamRole})`).join(', ')
                                                : 'Not available'}
                                        </div>
                                    </div>
                                )}
                            </CardBody>
                        </Card>

                        <Card>
                            <CardBody className="space-y-4">
                                <div className="space-y-2">
                                    <div className="flex items-center justify-between">
                                        <h3 className="text-sm font-bold text-ink-primary">Active Risks</h3>
                                        <Link to={`/risks/${selectedProjectId}`} className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:underline">
                                            <span>Risk Dashboard</span>
                                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                        </Link>
                                    </div>
                                    {!assessment ? (
                                        <p className="text-sm sm:text-xs text-ink-secondary">Not available — run risk analysis on the Risks page.</p>
                                    ) : activeRisks.length === 0 ? (
                                        <p className="text-sm sm:text-xs text-success-fg font-medium">Zero active risks detected in latest scan.</p>
                                    ) : (
                                        <ul className="space-y-1.5 text-xs">
                                            {activeRisks.slice(0, 3).map((r) => (
                                                <li key={r.id} className="flex items-center justify-between gap-2 p-2.5 rounded-control bg-warning-bg/75 border border-warning/30">
                                                    <span className="font-medium text-warning-fg">{r.title}</span>
                                                    <Badge size="sm" variant="warning">{r.severity}</Badge>
                                                </li>
                                            ))}
                                        </ul>
                                    )}
                                </div>

                                <div className="pt-3 border-t border-divider space-y-2">
                                    <div className="flex items-center justify-between">
                                        <h3 className="text-sm font-bold text-ink-primary">Learning Progress</h3>
                                        <Link to="/plan?tab=learning" className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:underline">
                                            <span>Learning Assistant</span>
                                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                        </Link>
                                    </div>
                                    {projectLearningPaths.length === 0 ? (
                                        <p className="text-sm sm:text-xs text-ink-secondary">Not available — no learning paths created yet.</p>
                                    ) : (
                                        <ul className="space-y-1.5 text-xs">
                                            {projectLearningPaths.slice(0, 3).map((lp) => (
                                                <li key={lp.id} className="flex items-center justify-between p-2.5 rounded-control bg-surface-secondary border border-border">
                                                    <span className="font-medium text-ink-primary truncate">{lp.title || `Learning Path #${lp.id}`}</span>
                                                    <span className="font-bold text-primary shrink-0 ml-2">{lp.completionPercentage ?? 0}%</span>
                                                </li>
                                            ))}
                                        </ul>
                                    )}
                                </div>
                            </CardBody>
                        </Card>
                    </div>
                </div>
            )}
        </div>
    );
}
