import React, { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import ProjectPlanningRoadmap from './ProjectPlanningRoadmap';
import LearningAssistant from './LearningAssistant';
import assessmentService from '../services/assessmentService';
import {
    Badge,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ChartWrapper,
    Icon,
    KpiCard,
    PageHeader,
    Tabs,
    UnavailableState,
    buttonClasses,
} from '../components/ui';

const PLAN_TABS = [
    { key: 'tech', label: 'Tech Stack Validation', icon: 'wrench' },
    { key: 'skill-gap', label: 'Skill Gap', icon: 'target' },
    { key: 'effort', label: 'Effort Estimation', icon: 'clock' },
    { key: 'roadmap', label: 'Roadmap', icon: 'map' },
    { key: 'learning', label: 'Learning Assistant', icon: 'bookOpen' },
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
    const [hasAssessmentHistory, setHasAssessmentHistory] = useState(null);

    useEffect(() => {
        if (activeTab !== 'skill-gap') return;
        let cancelled = false;
        assessmentService.getMyResults(0, 1)
            .then((res) => {
                if (cancelled) return;
                const total = res.data?.totalElements ?? (Array.isArray(res.data?.content) ? res.data.content.length : 0);
                setHasAssessmentHistory(total > 0);
            })
            .catch(() => {
                if (!cancelled) setHasAssessmentHistory(null);
            });
        return () => { cancelled = true; };
    }, [activeTab, activeProjectId]);

    const rawSkillFitPts = currentProject?.scoreBreakdown?.skillFitScore;
    const hasTopLevelSkillFit = currentProject?.skillFitScore != null;
    const assessedMatches = Array.isArray(currentProject?.assessedSkillsMatch) ? currentProject.assessedSkillsMatch : [];
    const hasVerifiedSkillMatch = assessedMatches.some((m) => m.assessed === true || m.isAssessed === true);
    const awaitingAssessmentForScore =
        !hasTopLevelSkillFit &&
        (rawSkillFitPts == null || (hasAssessmentHistory === false && !hasVerifiedSkillMatch));
    const computedSkillFitPct = hasTopLevelSkillFit
        ? Math.round(currentProject.skillFitScore)
        : rawSkillFitPts != null
            ? Math.min(100, Math.round((Number(rawSkillFitPts) / 25) * 100))
            : null;

    const mappedRoadmapTab = activeTab === 'effort'
        ? 'effort_estimation'
        : activeTab === 'roadmap'
            ? 'roadmap'
            : 'tech_validation';

    return (
        <div className="space-y-6 pb-12">
            <PageHeader
                eyebrow="Planning Stage Workspace"
                icon="map"
                title="Tech Validation, Effort, Roadmap & Learning"
                description="Validate your technology stack, inspect skill gaps, estimate realistic effort, generate your roadmap, and close skill gaps before execution."
                actions={
                    <div className="bg-surface-secondary rounded-card p-3.5 border border-border min-w-[260px]">
                        <ProjectPicker
                            label="Active Project"
                            value={activeProjectId}
                            onChange={(pid) => setActiveProjectId(pid)}
                        />
                    </div>
                }
            />

            <Tabs
                tabs={PLAN_TABS}
                activeKey={activeTab}
                onChange={handleTabSelect}
                ariaLabel="Planning stage workspace sections"
            />

            {(activeTab === 'tech' || activeTab === 'effort' || activeTab === 'roadmap') && (
                <ProjectPlanningRoadmap embedded forcedTab={mappedRoadmapTab} />
            )}

            {activeTab === 'skill-gap' && (
                !activeProjectId && !loadingProjects ? (
                    <EmptyProjectState />
                ) : (
                    <Card>
                        <CardHeader
                            actions={
                                <div className="flex flex-wrap gap-2">
                                    <Link to="/assessments" className={buttonClasses({ variant: 'outline', size: 'md', className: 'min-h-[44px]' })}>
                                        Retake Skill Assessments
                                    </Link>
                                    <button
                                        type="button"
                                        onClick={() => handleTabSelect('learning')}
                                        className={buttonClasses({ variant: 'primary', size: 'md', className: 'min-h-[44px]' })}
                                    >
                                        <span>Open Learning Assistant</span>
                                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                    </button>
                                </div>
                            }
                        >
                            <CardTitle>Skill Gap &amp; Compatibility Analysis</CardTitle>
                            <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                                Derived from your selected project requirements, latest skill assessments, and recommendation profile match.
                            </p>
                        </CardHeader>

                        <CardBody className="space-y-6">
                            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                                    <div className="min-w-0 space-y-1">
                                        <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                            <Icon name="target" className="w-3.5 h-3.5 text-accent" />
                                            <span>Profile &amp; Assessment Fit</span>
                                        </span>
                                        <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words mt-1.5">
                                            {currentProject?.title || currentProject?.projectTitle || `Project #${activeProjectId}`}
                                        </h2>
                                        <p className="text-xs sm:text-sm text-ink-secondary-on-dark">
                                            {awaitingAssessmentForScore
                                                ? 'Complete a domain skill assessment to unlock verified skill fit telemetry.'
                                                : `Skill compatibility backed by ${hasVerifiedSkillMatch ? 'verified skill assessments' : 'your academic profile snapshot'}.`}
                                        </p>
                                    </div>
                                    <div className="shrink-0 bg-sidebar-hover border border-white/10 rounded-card px-4 py-3 min-w-[170px]">
                                        <span className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark font-semibold block">
                                            Skill Fit Score
                                        </span>
                                        <div className="text-2xl font-extrabold text-ink-on-dark mt-0.5 tabular-nums">
                                            {awaitingAssessmentForScore
                                                ? <span className="text-sm font-semibold text-warning">Complete the skill assessment to see this score</span>
                                                : computedSkillFitPct != null
                                                    ? `${computedSkillFitPct}%`
                                                    : 'Complete the skill assessment to see this score'}
                                        </div>
                                        {!awaitingAssessmentForScore && rawSkillFitPts != null && (
                                            <div className="text-[11px] text-ink-secondary-on-dark mt-0.5">
                                                {Number(rawSkillFitPts).toFixed(1)} / 25.0 pts ({hasVerifiedSkillMatch ? 'assessment-verified' : 'profile & assessment match'})
                                            </div>
                                        )}
                                    </div>
                                </div>
                            </section>

                            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                                <KpiCard
                                    icon="sparkles"
                                    label="Match Score"
                                    value={currentProject?.matchScore != null ? `${Math.round(currentProject.matchScore)}%` : 'Not available'}
                                    sub="Candidate suitability"
                                    tone="primary"
                                />
                                <KpiCard
                                    icon="alertTriangle"
                                    label="Identified Gaps"
                                    value={Array.isArray(currentProject?.identifiedGaps) ? currentProject.identifiedGaps.length : 'Not available'}
                                    sub="Disclosed skill gaps"
                                    tone="warning"
                                />
                                <KpiCard
                                    icon="layers"
                                    label="Required Skills"
                                    value={Array.isArray(currentProject?.requiredSkills) ? currentProject.requiredSkills.length : 0}
                                    sub={`${assessedMatches.filter((m) => Boolean(m.assessed || m.isAssessed)).length} quiz-verified`}
                                    tone="info"
                                />
                            </div>

                            {assessedMatches.length > 0 && (
                                <ChartWrapper
                                    title="Assessed Skill Match Telemetry"
                                    subtitle="Verified quiz accuracy compared against unassessed required skills"
                                    items={assessedMatches.slice(0, 8).map((m) => {
                                        const verified = Boolean(m.assessed || m.isAssessed);
                                        const val = verified ? Math.max(0, Math.min(100, Math.round(m.assessedPercentage ?? 0))) : 0;
                                        return {
                                            label: m.skillName,
                                            value: val,
                                            text: verified ? `${val}% verified` : 'Unverified',
                                            tone: verified ? (val >= 70 ? 'success' : 'primary') : 'warning',
                                        };
                                    })}
                                    valueSuffix="%"
                                    ariaLabel="Assessed skill match distribution"
                                />
                            )}

                            {Array.isArray(currentProject?.requiredSkills) && currentProject.requiredSkills.length > 0 && (
                                <div>
                                    <h3 className="text-sm font-semibold text-ink-primary mb-2">Project Required Skills</h3>
                                    <div className="flex flex-wrap gap-2">
                                        {currentProject.requiredSkills.map((sk, idx) => (
                                            <Badge key={idx} variant="primary" size="md">{sk}</Badge>
                                        ))}
                                    </div>
                                </div>
                            )}

                            {assessedMatches.length > 0 && (
                                <div>
                                    <h3 className="text-sm font-semibold text-ink-primary mb-2">Assessment Verification Status</h3>
                                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                                        {assessedMatches.map((m, idx) => {
                                            const verified = Boolean(m.assessed || m.isAssessed);
                                            return (
                                                <div key={idx} className="flex items-center justify-between gap-2 px-3 py-2 rounded-control bg-surface-secondary border border-border text-xs">
                                                    <span className="font-semibold text-ink-primary">{m.skillName}</span>
                                                    <Badge size="sm" variant={verified ? 'success' : 'warning'}>
                                                        {verified
                                                            ? `Verified (${Math.round(m.assessedPercentage ?? 0)}%)`
                                                            : 'Unverified — take assessment'}
                                                    </Badge>
                                                </div>
                                            );
                                        })}
                                    </div>
                                </div>
                            )}

                            {Array.isArray(currentProject?.identifiedGaps) && currentProject.identifiedGaps.length > 0 ? (
                                <div className="p-4 rounded-card bg-warning-bg/75 border border-warning/30 space-y-2">
                                    <h3 className="text-sm font-bold text-warning-fg flex items-center gap-1.5">
                                        <Icon name="alertTriangle" className="w-4 h-4 text-warning-fg" />
                                        <span>Disclosed Technical Skill Gaps</span>
                                    </h3>
                                    <ul className="list-disc list-inside text-sm sm:text-xs text-ink-primary space-y-1">
                                        {currentProject.identifiedGaps.map((gap, i) => (
                                            <li key={i}>{gap}</li>
                                        ))}
                                    </ul>
                                </div>
                            ) : (
                                <UnavailableState
                                    title={currentProject ? 'No unresolved skill gaps recorded' : 'Project selection needed'}
                                    message={
                                        currentProject
                                            ? 'No unresolved skill gaps recorded on your recommendation snapshot. Run Tech Stack Validation for deeper technology checks.'
                                            : 'Select a project from Recommendations to inspect detailed skill gaps.'
                                    }
                                />
                            )}
                        </CardBody>
                    </Card>
                )
            )}

            {activeTab === 'learning' && <LearningAssistant embedded />}

            <Card padding="md" className="bg-accent-soft/75 border-primary/20 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-sm sm:text-xs font-bold uppercase tracking-wider text-primary">Next Stage: Build</p>
                    <h3 className="text-base font-bold text-ink-primary mt-0.5">Open Active Project Workspace or Execution &amp; Risks</h3>
                    <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                        Review live project execution status, track tasks and effort, manage your team, and monitor project risks.
                    </p>
                </div>
                <div className="flex flex-wrap gap-2 shrink-0">
                    <Link to="/workspace" className={buttonClasses({ variant: 'outline', size: 'md', className: 'min-h-[44px]' })}>
                        Active Project Workspace
                    </Link>
                    <Link
                        to={activeProjectId ? `/risks/${activeProjectId}` : '/risks'}
                        className={buttonClasses({ variant: 'primary', size: 'md', className: 'min-h-[44px]' })}
                    >
                        <span>Go to Execution &amp; Risks</span>
                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                    </Link>
                </div>
            </Card>
        </div>
    );
}
