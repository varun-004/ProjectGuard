import React, { useEffect } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import ProjectPlanningRoadmap from './ProjectPlanningRoadmap';
import LearningAssistant from './LearningAssistant';

const PLAN_TABS = [
    { key: 'tech', label: '🛠️ Tech Stack Validation' },
    { key: 'skill-gap', label: '🎯 Skill Gap' },
    { key: 'effort', label: '⏱️ Effort Estimation' },
    { key: 'roadmap', label: '🗺️ Roadmap' },
    { key: 'learning', label: '📚 Learning Assistant' },
];

export default function PlanWorkspace({ defaultTab = 'tech' }) {
    const { projectId: urlProjectId } = useParams();
    const [searchParams, setSearchParams] = useSearchParams();
    const { activeProjectId, setActiveProjectId, projects, loading: loadingProjects } = useActiveProject();

    const numericUrlId = urlProjectId ? Number(urlProjectId) : null;
    useEffect(() => {
        if (numericUrlId && numericUrlId !== activeProjectId) {
            setActiveProjectId(numericUrlId);
        }
    }, [numericUrlId, activeProjectId, setActiveProjectId]);

    const rawTab = searchParams.get('tab') || defaultTab;
    const activeTab = PLAN_TABS.some((t) => t.key === rawTab) ? rawTab : defaultTab;

    const handleTabSelect = (key) => {
        setSearchParams({ tab: key }, { replace: true });
    };

    const currentProject = projects.find((p) => Number(p.projectId || p.id) === Number(activeProjectId)) || null;

    const mappedRoadmapTab = activeTab === 'effort'
        ? 'effort_estimation'
        : activeTab === 'roadmap'
            ? 'roadmap'
            : 'tech_validation';

    return (
        <div className="space-y-6 pb-12">
            {/* Unified Header */}
            <div className="bg-gradient-to-r from-indigo-900 via-indigo-800 to-violet-900 rounded-2xl p-6 text-white shadow-lg">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div>
                        <p className="text-xs font-semibold uppercase tracking-wider text-indigo-200 mb-1">
                            Planning Stage Workspace
                        </p>
                        <h1 className="text-2xl font-extrabold tracking-tight">
                            Tech Validation, Effort, Roadmap & Learning
                        </h1>
                        <p className="text-indigo-200 text-sm mt-1">
                            Validate your technology stack, inspect skill gaps, estimate realistic effort, generate your roadmap, and close skill gaps before execution.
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

            {/* Unified Plan Tabs */}
            <div className="flex border-b border-gray-200 overflow-x-auto gap-1 text-sm font-semibold" role="tablist">
                {PLAN_TABS.map((tab) => (
                    <button
                        key={tab.key}
                        type="button"
                        role="tab"
                        aria-selected={activeTab === tab.key}
                        onClick={() => handleTabSelect(tab.key)}
                        className={`pb-3 px-4 border-b-2 transition-colors whitespace-nowrap ${
                            activeTab === tab.key
                                ? 'border-indigo-600 text-indigo-600'
                                : 'border-transparent text-gray-500 hover:text-gray-700'
                        }`}
                    >
                        {tab.label}
                    </button>
                ))}
            </div>

            {/* Tab Views */}
            {(activeTab === 'tech' || activeTab === 'effort' || activeTab === 'roadmap') && (
                <ProjectPlanningRoadmap embedded forcedTab={mappedRoadmapTab} />
            )}

            {activeTab === 'skill-gap' && (
                !activeProjectId && !loadingProjects ? (
                    <EmptyProjectState />
                ) : (
                    <div className="bg-white rounded-2xl border border-gray-200 shadow-sm p-6 space-y-5">
                        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-gray-100 pb-4">
                            <div>
                                <h2 className="text-lg font-bold text-gray-900">Skill Gap & Compatibility Analysis</h2>
                                <p className="text-xs text-gray-500 mt-0.5">
                                    Derived from your selected project requirements, latest skill assessments, and recommendation profile match.
                                </p>
                            </div>
                            <div className="flex gap-2">
                                <Link
                                    to="/assessments"
                                    className="px-3 py-1.5 rounded-lg border border-gray-200 text-xs font-semibold text-gray-700 hover:bg-gray-50"
                                >
                                    Retake Skill Assessments
                                </Link>
                                <button
                                    type="button"
                                    onClick={() => handleTabSelect('learning')}
                                    className="px-3 py-1.5 rounded-lg bg-indigo-600 text-white text-xs font-semibold hover:bg-indigo-700"
                                >
                                    Open Learning Assistant →
                                </button>
                            </div>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Skill Fit Score</div>
                                <div className="text-2xl font-bold text-indigo-700 mt-1">
                                    {currentProject?.skillFitScore != null ? `${Math.round(currentProject.skillFitScore)}%` : 'Not available'}
                                </div>
                            </div>
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Match Score</div>
                                <div className="text-2xl font-bold text-gray-900 mt-1">
                                    {currentProject?.matchScore != null ? `${Math.round(currentProject.matchScore)}%` : 'Not available'}
                                </div>
                            </div>
                            <div className="p-4 rounded-xl bg-gray-50 border border-gray-100">
                                <div className="text-xs text-gray-500">Identified Gaps</div>
                                <div className="text-2xl font-bold text-amber-700 mt-1">
                                    {Array.isArray(currentProject?.identifiedGaps) ? currentProject.identifiedGaps.length : 'Not available'}
                                </div>
                            </div>
                        </div>

                        {Array.isArray(currentProject?.requiredSkills) && currentProject.requiredSkills.length > 0 && (
                            <div>
                                <h3 className="text-sm font-semibold text-gray-800 mb-2">Project Required Skills</h3>
                                <div className="flex flex-wrap gap-2">
                                    {currentProject.requiredSkills.map((sk, idx) => (
                                        <span key={idx} className="px-2.5 py-1 rounded-lg bg-indigo-50 text-indigo-800 border border-indigo-200 text-xs font-medium">
                                            {sk}
                                        </span>
                                    ))}
                                </div>
                            </div>
                        )}

                        {Array.isArray(currentProject?.identifiedGaps) && currentProject.identifiedGaps.length > 0 ? (
                            <div className="p-4 rounded-xl bg-amber-50/70 border border-amber-200 space-y-2">
                                <h3 className="text-sm font-bold text-amber-900">Disclosed Technical Skill Gaps</h3>
                                <ul className="list-disc list-inside text-xs text-amber-950 space-y-1">
                                    {currentProject.identifiedGaps.map((gap, i) => (
                                        <li key={i}>{gap}</li>
                                    ))}
                                </ul>
                            </div>
                        ) : (
                            <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-600">
                                {currentProject
                                    ? 'No unresolved skill gaps recorded on your recommendation snapshot. Run Tech Stack Validation for deeper technology checks.'
                                    : 'Select a project from Recommendations to inspect detailed skill gaps.'}
                            </div>
                        )}
                    </div>
                )
            )}

            {activeTab === 'learning' && (
                <LearningAssistant embedded />
            )}

            {/* Next Step Bar */}
            <div className="mt-6 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Stage: Build</p>
                    <h3 className="text-base font-bold text-gray-900 mt-0.5">Open Active Project Workspace or Execution & Risks</h3>
                    <p className="text-xs text-gray-600 mt-0.5">
                        Review live project execution status, track tasks and effort, manage your team, and monitor project risks.
                    </p>
                </div>
                <div className="flex flex-wrap gap-2 shrink-0">
                    <Link
                        to="/workspace"
                        className="inline-flex items-center gap-1.5 px-4 py-2 text-xs sm:text-sm font-semibold text-indigo-700 bg-white border border-indigo-300 hover:bg-indigo-50 rounded-xl transition-colors"
                    >
                        Active Project Workspace
                    </Link>
                    <Link
                        to={activeProjectId ? `/risks/${activeProjectId}` : '/risks'}
                        className="inline-flex items-center gap-1.5 px-4 py-2 text-xs sm:text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors"
                    >
                        <span>Go to Execution & Risks</span>
                        <span>→</span>
                    </Link>
                </div>
            </div>
        </div>
    );
}
