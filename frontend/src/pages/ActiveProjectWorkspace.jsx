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
            const [progRes, riskRes, mapRes, effRes, teamsRes, learnRes] = await Promise.allSettled([
                projectRiskService.getProjectProgress(pid),
                projectRiskService.getLatestAssessment(pid),
                roadmapService.getRoadmap(pid),
                effortEstimationService.getLatestEffort(pid),
                teamService.getMyTeams(),
                learningService.getMyLearningPaths(),
            ]);

            setProgress(progRes.status === 'fulfilled' ? progRes.value : null);
            setAssessment(riskRes.status === 'fulfilled' ? riskRes.value : null);
            setRoadmap(mapRes.status === 'fulfilled' ? mapRes.value : null);
            setEffort(effRes.status === 'fulfilled' ? effRes.value : null);
            setLearningPaths(
                learnRes.status === 'fulfilled' && Array.isArray(learnRes.value?.data)
                    ? learnRes.value.data
                    : []
            );

            // Fail loudly only on genuine unexpected server errors (>=500)
            const fatal = [progRes, riskRes, mapRes, effRes, teamsRes, learnRes].find(
                (r) => r.status === 'rejected' && r.reason?.response?.status >= 500
            );
            if (fatal) {
                setError(fatal.reason?.response?.data?.message || 'Some project data could not be loaded from the server.');
            }

            if (teamsRes.status === 'fulfilled' && Array.isArray(teamsRes.value?.data)) {
                const matchingTeam = teamsRes.value.data.find(
                    (t) => Number(t.projectId) === Number(pid) && t.currentUserInviteStatus === 'ACTIVE'
                );
                if (matchingTeam) {
                    try {
                        const tdRes = await teamService.getTeamDashboard(matchingTeam.id);
                        setTeamDashboard(tdRes.data || null);
                    } catch {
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
            {/* Header & Project Picker */}
            <div className="bg-gradient-to-r from-indigo-900 via-slate-900 to-indigo-950 rounded-2xl p-6 text-white shadow-lg">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div>
                        <span className="inline-block px-2.5 py-0.5 rounded-full bg-white/10 text-indigo-200 text-xs font-semibold uppercase tracking-wider mb-2">
                            Read-Only Overview · Build Stage
                        </span>
                        <h1 className="text-2xl font-extrabold tracking-tight">Active Project Workspace</h1>
                        <p className="text-indigo-200 text-sm mt-1">
                            Unified real-time snapshot across roadmap progress, tasks, effort, risks, team, and learning paths.
                        </p>
                    </div>
                    <div className="bg-white/10 backdrop-blur-md rounded-xl p-3.5 border border-white/15 min-w-[260px]">
                        <ProjectPicker
                            variant="dark"
                            label="Active Project"
                            value={activeProjectId}
                            onChange={(pid) => setActiveProjectId(pid)}
                        />
                    </div>
                </div>
            </div>

            {error && (
                <div className="p-4 bg-red-50 border border-red-200 text-red-700 rounded-xl text-sm">
                    {error}
                </div>
            )}

            {!selectedProjectId && !loadingProjects ? (
                user?.role === 'STUDENT' ? (
                    <EmptyProjectState />
                ) : (
                    <div className="bg-white rounded-2xl border border-gray-200 p-8 text-center text-sm text-gray-600">
                        Switch to a student account to view the active project workspace.
                    </div>
                )
            ) : loading ? (
                <div className="bg-white rounded-2xl border border-gray-200 p-10 text-center text-sm text-gray-500 animate-pulse">
                    Loading live project telemetry...
                </div>
            ) : (
                <div className="space-y-6">
                    {/* Project Info Banner */}
                    <section className="bg-white rounded-2xl border border-gray-200 shadow-sm p-6">
                        <div className="flex flex-wrap items-start justify-between gap-4 border-b border-gray-100 pb-4">
                            <div>
                                <h2 className="text-lg font-bold text-gray-900">
                                    {currentProject?.title || `Project #${selectedProjectId}`}
                                </h2>
                                <p className="text-xs text-gray-500 mt-1">
                                    Domain: {formatOrUnavailable(currentProject?.domain)} · Complexity: {formatOrUnavailable(currentProject?.complexityLevel || currentProject?.complexity)}
                                </p>
                            </div>
                            <div className="flex flex-wrap gap-2">
                                <Link to="/recommendations" className="px-3 py-1.5 rounded-lg border border-gray-200 text-xs font-semibold text-gray-700 hover:bg-gray-50">
                                    Project Details
                                </Link>
                                <Link to="/plan?tab=roadmap" className="px-3 py-1.5 rounded-lg bg-indigo-50 text-xs font-semibold text-indigo-700 hover:bg-indigo-100">
                                    Open Plan Workspace
                                </Link>
                                <Link to={`/risks/${selectedProjectId}`} className="px-3 py-1.5 rounded-lg bg-indigo-600 text-xs font-semibold text-white hover:bg-indigo-700">
                                    Execution & Risks
                                </Link>
                            </div>
                        </div>

                        {/* Top Telemetry Strip */}
                        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 pt-4">
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Task Progress</div>
                                <div className="text-2xl font-bold text-indigo-700 mt-1">
                                    {completionPct != null ? `${Math.round(completionPct)}%` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-gray-400 mt-0.5">
                                    {allTasks.length > 0 ? `${allTasks.length - pendingTasks.length}/${allTasks.length} tasks done` : 'No tasks tracked'}
                                </div>
                            </div>
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Planned vs Actual Effort</div>
                                <div className="text-2xl font-bold text-gray-900 mt-1">
                                    {plannedHours != null ? `${Math.round(plannedHours)}h` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-gray-400 mt-0.5">
                                    Actual logged: {actualHours != null ? `${actualHours}h` : 'Not available'}
                                </div>
                            </div>
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Risk Health</div>
                                <div className="text-2xl font-bold text-amber-700 mt-1">
                                    {assessment?.overallRiskScore != null ? `${assessment.overallRiskScore} (${assessment.riskLevel || 'MEASURED'})` : 'Not available'}
                                </div>
                                <div className="text-[11px] text-gray-400 mt-0.5">
                                    Active risks: {assessment ? activeRisks.length : 'Not available'}
                                </div>
                            </div>
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Roadmap Status</div>
                                <div className="text-2xl font-bold text-emerald-700 mt-1">
                                    {roadmap?.status || 'Not available'}
                                </div>
                                <div className="text-[11px] text-gray-400 mt-0.5">
                                    Milestones: {allMilestones.length > 0 ? allMilestones.length : 'Not available'}
                                </div>
                            </div>
                        </div>
                    </section>

                    {/* Detailed Read-Only Sections */}
                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                        {/* Upcoming Milestones */}
                        <section className="bg-white rounded-2xl border border-gray-200 shadow-sm p-5 space-y-3">
                            <div className="flex items-center justify-between">
                                <h3 className="text-sm font-bold text-gray-900">Upcoming Milestones</h3>
                                <Link to={`/risks/${selectedProjectId}`} className="text-xs font-semibold text-indigo-600 hover:underline">
                                    Manage Milestones →
                                </Link>
                            </div>
                            {allMilestones.length === 0 ? (
                                <p className="text-xs text-gray-500 italic">Not available — generate a roadmap or add milestones first.</p>
                            ) : upcomingMilestones.length === 0 ? (
                                <p className="text-xs text-emerald-700 font-medium">All {allMilestones.length} milestones completed.</p>
                            ) : (
                                <ul className="space-y-2">
                                    {upcomingMilestones.slice(0, 5).map((m) => (
                                        <li key={m.id} className="p-3 rounded-xl bg-gray-50 border border-gray-100 flex items-center justify-between gap-2 text-xs">
                                            <div>
                                                <div className="font-semibold text-gray-900">{m.title}</div>
                                                <div className="text-gray-400">Due: {m.dueDate || 'No due date'}</div>
                                            </div>
                                            <span className="px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-semibold">{m.status}</span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>

                        {/* Pending Tasks */}
                        <section className="bg-white rounded-2xl border border-gray-200 shadow-sm p-5 space-y-3">
                            <div className="flex items-center justify-between">
                                <h3 className="text-sm font-bold text-gray-900">Pending Tasks</h3>
                                <Link to={`/risks/${selectedProjectId}`} className="text-xs font-semibold text-indigo-600 hover:underline">
                                    Track Execution →
                                </Link>
                            </div>
                            {allTasks.length === 0 ? (
                                <p className="text-xs text-gray-500 italic">Not available — no tasks created yet.</p>
                            ) : pendingTasks.length === 0 ? (
                                <p className="text-xs text-emerald-700 font-medium">All {allTasks.length} tasks completed.</p>
                            ) : (
                                <ul className="space-y-2">
                                    {pendingTasks.slice(0, 5).map((t) => (
                                        <li key={t.id} className="p-3 rounded-xl bg-gray-50 border border-gray-100 flex items-center justify-between gap-2 text-xs">
                                            <div>
                                                <div className="font-semibold text-gray-900">{t.title}</div>
                                                <div className="text-gray-400">Priority: {t.priority || 'MEDIUM'} · Due: {t.dueDate || 'No due date'}</div>
                                            </div>
                                            <span className={`px-2 py-0.5 rounded font-semibold ${t.isBlocked ? 'bg-red-100 text-red-700' : 'bg-slate-100 text-slate-700'}`}>
                                                {t.isBlocked ? 'BLOCKED' : t.status}
                                            </span>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>

                        {/* Team Collaboration */}
                        <section className="bg-white rounded-2xl border border-gray-200 shadow-sm p-5 space-y-3">
                            <div className="flex items-center justify-between">
                                <h3 className="text-sm font-bold text-gray-900">Team Collaboration</h3>
                                <Link to="/teams" className="text-xs font-semibold text-indigo-600 hover:underline">
                                    Open Team Page →
                                </Link>
                            </div>
                            {!teamDashboard?.team ? (
                                <p className="text-xs text-gray-500 italic">Not available — no active team linked to this project.</p>
                            ) : (
                                <div className="space-y-2 text-xs">
                                    <div className="font-semibold text-gray-900">{teamDashboard.team.name}</div>
                                    <div className="text-gray-500">
                                        Members ({teamDashboard.members?.length ?? 0}):{' '}
                                        {Array.isArray(teamDashboard.members) && teamDashboard.members.length > 0
                                            ? teamDashboard.members.map((m) => `${m.username || m.name} (${m.teamRole})`).join(', ')
                                            : 'Not available'}
                                    </div>
                                </div>
                            )}
                        </section>

                        {/* Active Risks & Learning Progress */}
                        <section className="bg-white rounded-2xl border border-gray-200 shadow-sm p-5 space-y-4">
                            <div className="space-y-2">
                                <div className="flex items-center justify-between">
                                    <h3 className="text-sm font-bold text-gray-900">Active Risks</h3>
                                    <Link to={`/risks/${selectedProjectId}`} className="text-xs font-semibold text-indigo-600 hover:underline">
                                        Risk Dashboard →
                                    </Link>
                                </div>
                                {!assessment ? (
                                    <p className="text-xs text-gray-500 italic">Not available — run risk analysis on the Risks page.</p>
                                ) : activeRisks.length === 0 ? (
                                    <p className="text-xs text-emerald-700 font-medium">Zero active risks detected in latest scan.</p>
                                ) : (
                                    <ul className="space-y-1.5 text-xs">
                                        {activeRisks.slice(0, 3).map((r) => (
                                            <li key={r.id} className="flex items-center justify-between gap-2 p-2 rounded-lg bg-amber-50/70 border border-amber-200">
                                                <span className="font-medium text-amber-950">{r.title}</span>
                                                <span className="px-2 py-0.5 rounded bg-amber-100 text-amber-800 font-bold text-[10px]">{r.severity}</span>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>

                            <div className="pt-3 border-t border-gray-100 space-y-2">
                                <div className="flex items-center justify-between">
                                    <h3 className="text-sm font-bold text-gray-900">Learning Progress</h3>
                                    <Link to="/plan?tab=learning" className="text-xs font-semibold text-indigo-600 hover:underline">
                                        Learning Assistant →
                                    </Link>
                                </div>
                                {projectLearningPaths.length === 0 ? (
                                    <p className="text-xs text-gray-500 italic">Not available — no learning paths created yet.</p>
                                ) : (
                                    <ul className="space-y-1.5 text-xs">
                                        {projectLearningPaths.slice(0, 3).map((lp) => (
                                            <li key={lp.id} className="flex items-center justify-between p-2 rounded-lg bg-gray-50 border border-gray-100">
                                                <span className="font-medium text-gray-800 truncate">{lp.title || `Learning Path #${lp.id}`}</span>
                                                <span className="font-bold text-indigo-700 shrink-0 ml-2">{lp.completionPercentage ?? 0}%</span>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        </section>
                    </div>
                </div>
            )}
        </div>
    );
}
