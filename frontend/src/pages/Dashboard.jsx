import React, { useContext, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import studentService from '../services/studentService';
import assessmentService from '../services/assessmentService';
import roadmapService from '../services/roadmapService';
import projectRiskService from '../services/projectRiskService';
import traceabilityService from '../services/traceabilityService';
import qualityService from '../services/qualityService';
import readinessService from '../services/readinessService';
import {
    Badge,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    EmptyState,
    ErrorState,
    Icon,
    KpiCard,
    PageHeader,
    Skeleton,
    SkeletonCard,
    StatusIndicator,
    ChartWrapper,
    buttonClasses,
} from '../components/ui';

const levelVariant = (level) => {
    if (level === 'ADVANCED') return 'success';
    if (level === 'INTERMEDIATE') return 'info';
    return 'neutral';
};

const profBadgeVariant = {
    BEGINNER: 'neutral',
    INTERMEDIATE: 'info',
    ADVANCED: 'primary',
    EXPERT: 'primary',
};

const getProfileCompletion = (profile) => {
    if (!profile) return 0;
    const checks = [
        Boolean(profile.branchId || profile.branch),
        Boolean(profile.domainId || profile.domain),
        Boolean(profile.previousExperience),
        Boolean(profile.interests),
        Boolean(profile.photoUrl),
        (profile.skills?.length || 0) > 0,
    ];
    return Math.round((checks.filter(Boolean).length / checks.length) * 100);
};

const Dashboard = () => {
    const { user } = useContext(AuthContext);
    const isAdmin = user?.role === 'ADMIN' || user?.role === 'ROLE_ADMIN';
    const activeProjectCtx = useActiveProject();
    const activeProjectId = activeProjectCtx?.activeProjectId ?? null;
    const activeProjects = activeProjectCtx?.projects ?? [];
    const activeProjectLoading = activeProjectCtx?.loading ?? false;

    const [profile, setProfile] = useState(null);
    const [recentResults, setRecentResults] = useState([]);
    const [assessmentTotal, setAssessmentTotal] = useState(null);
    const [profileLoading, setProfileLoading] = useState(true);
    const [assessLoading, setAssessLoading] = useState(true);
    const [hasProfile, setHasProfile] = useState(null);
    const [profileError, setProfileError] = useState(null);
    const [assessError, setAssessError] = useState(null);

    const [journeyLoading, setJourneyLoading] = useState(false);
    const [journeyData, setJourneyData] = useState({
        plan: 'unknown',
        build: 'unknown',
        control: 'unknown',
        verify: 'unknown',
        defend: 'unknown',
        latestReadiness: null,
    });

    const loadDashboardInitialData = React.useCallback((isCancelled = () => false) => {
        if (!user || isAdmin) {
            setProfileLoading(false);
            setAssessLoading(false);
            return;
        }
        setProfileLoading(true);
        setAssessLoading(true);
        setProfileError(null);
        setAssessError(null);

        studentService.getMyProfile()
            .then(res => {
                if (isCancelled()) return;
                setProfile(res.data);
                setHasProfile(true);
            })
            .catch(err => {
                if (isCancelled()) return;
                if (err.response?.status === 400 || err.response?.status === 404) {
                    setHasProfile(false);
                } else {
                    setProfileError(err.response?.data?.message || err.message || 'Failed to load profile.');
                }
            })
            .finally(() => {
                if (!isCancelled()) setProfileLoading(false);
            });

        assessmentService.getMyResults(0, 3)
            .then(res => {
                if (isCancelled()) return;
                const data = res.data || {};
                const list = Array.isArray(data.content) ? data.content : [];
                setRecentResults(list);
                setAssessmentTotal(typeof data.totalElements === 'number' ? data.totalElements : list.length);
            })
            .catch(err => {
                if (isCancelled()) return;
                setRecentResults([]);
                setAssessmentTotal(null);
                setAssessError(err.response?.data?.message || err.message || 'Failed to load assessment history.');
            })
            .finally(() => {
                if (!isCancelled()) setAssessLoading(false);
            });
    }, [user?.role, isAdmin]);

    useEffect(() => {
        let cancelled = false;
        loadDashboardInitialData(() => cancelled);
        return () => { cancelled = true; };
    }, [loadDashboardInitialData]);

    useEffect(() => {
        if (!user || user.role !== 'STUDENT' || !activeProjectId) {
            setJourneyData({
                plan: activeProjectId ? 'unknown' : 'pending',
                build: activeProjectId ? 'unknown' : 'pending',
                control: activeProjectId ? 'unknown' : 'pending',
                verify: activeProjectId ? 'unknown' : 'pending',
                defend: activeProjectId ? 'unknown' : 'pending',
                latestReadiness: null,
            });
            setJourneyLoading(false);
            return;
        }

        let cancelled = false;
        setJourneyLoading(true);

        Promise.allSettled([
            roadmapService.getRoadmap(activeProjectId),
            projectRiskService.getProjectProgress(activeProjectId),
            traceabilityService.getSummary(activeProjectId),
            qualityService.getQualityAudit(activeProjectId),
            qualityService.getQualityHistory(activeProjectId),
            readinessService.getHistory(activeProjectId),
        ]).then(([roadRes, progRes, traceRes, auditRes, evalHistRes, readyRes]) => {
            if (cancelled) return;

            let planStatus = 'unknown';
            if (roadRes.status === 'fulfilled') {
                const rm = roadRes.value;
                const mCount = rm?.totalMilestones ?? rm?.milestones?.length ?? 0;
                planStatus = mCount > 0 ? 'done' : 'pending';
            } else if (roadRes.reason?.response?.status === 404) {
                planStatus = 'pending';
            }

            let buildStatus = 'unknown';
            if (progRes.status === 'fulfilled') {
                const pg = progRes.value?.data;
                if (pg) {
                    if (pg.totalTasks > 0 && (pg.completionPercentage >= 100 || pg.completedTasks === pg.totalTasks)) {
                        buildStatus = 'done';
                    } else if (pg.totalTasks > 0 || pg.actualEffortHours > 0 || pg.completedTasks > 0) {
                        buildStatus = 'in_progress';
                    } else {
                        buildStatus = 'pending';
                    }
                }
            } else if (progRes.reason?.response?.status === 404) {
                buildStatus = 'pending';
            }

            let controlStatus = 'unknown';
            if (traceRes.status === 'fulfilled') {
                const tr = traceRes.value?.data;
                if (tr) {
                    const reqCount = tr.totalRequirementsCount ?? 0;
                    const tracedCount = tr.fullyTracedRequirementsCount ?? 0;
                    if (reqCount > 0 && tracedCount === reqCount) {
                        controlStatus = 'done';
                    } else if (reqCount > 0) {
                        controlStatus = 'in_progress';
                    } else {
                        controlStatus = 'pending';
                    }
                }
            } else if (traceRes.reason?.response?.status === 404) {
                controlStatus = 'pending';
            }

            let verifyStatus = 'unknown';
            const auditOk = auditRes.status === 'fulfilled' && auditRes.value?.data;
            const evalOk = evalHistRes.status === 'fulfilled' && Array.isArray(evalHistRes.value?.data) && evalHistRes.value.data.length > 0;
            if (auditOk || evalOk) {
                const auditScore = auditRes.value?.data?.overallReadinessScore;
                const evalScore = evalOk ? evalHistRes.value.data[0]?.overallQualityScore : null;
                if ((auditScore != null && auditScore >= 80) || (evalScore != null && evalScore >= 80)) {
                    verifyStatus = 'done';
                } else {
                    verifyStatus = 'in_progress';
                }
            } else if (auditRes.reason?.response?.status === 404) {
                verifyStatus = 'pending';
            }

            const readinessHist = readyRes.status === 'fulfilled' && Array.isArray(readyRes.value?.data) ? readyRes.value.data : null;
            const latestReadiness = readinessHist && readinessHist.length > 0 ? readinessHist[0] : null;
            let defendStatus = 'unknown';
            if (readyRes.status === 'fulfilled') {
                if (latestReadiness?.finalVerdict === 'PROJECT_READY') {
                    defendStatus = 'done';
                } else if (latestReadiness) {
                    defendStatus = 'in_progress';
                } else {
                    defendStatus = 'pending';
                }
            } else if (readyRes.reason?.response?.status === 404) {
                defendStatus = 'pending';
            }

            setJourneyData({
                plan: planStatus,
                build: buildStatus,
                control: controlStatus,
                verify: verifyStatus,
                defend: defendStatus,
                latestReadiness,
            });
        }).finally(() => {
            if (!cancelled) setJourneyLoading(false);
        });

        return () => {
            cancelled = true;
        };
    }, [user?.role, activeProjectId]);

    const completion = getProfileCompletion(profile);

    if (isAdmin) {
        return <Navigate to="/admin" replace />;
    }

    const hour = new Date().getHours();
    const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';

    // Real analytics series derived strictly from API responses
    const assessmentScoreItems = recentResults.slice(0, 5).map((r, idx) => {
        const pct = Math.max(0, Math.min(100, Math.round(Number(r.percentage) || 0)));
        const firstSkill = r.skillResults?.[0]?.skillName || `Attempt #${r.id || idx + 1}`;
        const label = r.skillResults?.length > 1 ? `${firstSkill} +${r.skillResults.length - 1}` : firstSkill;
        return {
            label,
            value: pct,
            text: `${pct}% (${r.level || 'Recorded'})`,
            tone: pct >= 75 ? 'success' : pct >= 50 ? 'primary' : 'warning',
        };
    });

    const skillLevelOrder = ['EXPERT', 'ADVANCED', 'INTERMEDIATE', 'BEGINNER'];
    const totalRegisteredSkills = profile?.skills?.length || 0;
    const skillMixItems = totalRegisteredSkills > 0
        ? skillLevelOrder
            .map((lvl) => {
                const count = profile.skills.filter((s) => (s.proficiencyLevel || 'BEGINNER') === lvl).length;
                if (count === 0) return null;
                return {
                    label: lvl.charAt(0) + lvl.slice(1).toLowerCase(),
                    value: Math.round((count / totalRegisteredSkills) * 100),
                    text: `${count} skill${count === 1 ? '' : 's'}`,
                    tone: lvl === 'EXPERT' || lvl === 'ADVANCED' ? 'success' : lvl === 'INTERMEDIATE' ? 'info' : 'neutral',
                };
            })
            .filter(Boolean)
        : [];

    const setupStatus = (profileLoading || assessLoading)
        ? 'unknown'
        : (hasProfile === true && (assessmentTotal ?? 0) > 0)
            ? 'done'
            : (hasProfile === false || assessmentTotal === 0)
                ? 'pending'
                : 'unknown';

    const chooseStatus = activeProjectLoading
        ? 'unknown'
        : activeProjectId
            ? 'done'
            : 'pending';

    const stages = [
        {
            key: 'setup',
            title: 'Set up',
            to: hasProfile === false ? '/profile' : '/assessments',
            status: setupStatus,
            desc: 'Profile & assessments',
        },
        {
            key: 'choose',
            title: 'Choose',
            to: '/recommendations',
            status: chooseStatus,
            desc: 'Pick a recommended project',
        },
        {
            key: 'plan',
            title: 'Plan',
            to: activeProjectId ? `/roadmap/${activeProjectId}` : '/roadmap',
            status: journeyLoading ? 'unknown' : journeyData.plan,
            desc: 'Tech check, effort & roadmap',
        },
        {
            key: 'build',
            title: 'Build',
            to: activeProjectId ? `/risks/${activeProjectId}` : '/risks',
            status: journeyLoading ? 'unknown' : journeyData.build,
            desc: 'Tasks, effort & risks',
        },
        {
            key: 'control',
            title: 'Control',
            to: '/traceability',
            status: journeyLoading ? 'unknown' : journeyData.control,
            desc: 'Changes & traceability',
        },
        {
            key: 'verify',
            title: 'Verify',
            to: '/quality',
            status: journeyLoading ? 'unknown' : journeyData.verify,
            desc: 'Quality checks & score',
        },
        {
            key: 'defend',
            title: 'Defend',
            to: '/readiness',
            status: journeyLoading ? 'unknown' : journeyData.defend,
            desc: 'Viva & final readiness',
        },
    ];

    const currentStage = stages.find((s) => s.status !== 'done') || stages[stages.length - 1];
    const activeProjObj = activeProjects.find((p) => Number(p.projectId || p.id) === Number(activeProjectId));
    const latestR = journeyData.latestReadiness;
    const missingDimsCount = latestR
        ? (Array.isArray(latestR.missingEvidence)
            ? latestR.missingEvidence.length
            : (latestR.totalDimensionsCount != null && latestR.evaluatedDimensionsCount != null
                ? Math.max(0, latestR.totalDimensionsCount - latestR.evaluatedDimensionsCount)
                : 0))
        : null;
    const doneCount = stages.filter((s) => s.status === 'done').length;

    const statusVariant = (st) => {
        if (st === 'done') return 'success';
        if (st === 'in_progress') return 'primary';
        if (st === 'pending') return 'neutral';
        return 'warning';
    };

    const statusLabel = (st) => {
        if (st === 'done') return 'Done';
        if (st === 'in_progress') return 'In progress';
        if (st === 'pending') return 'Pending';
        return 'Unknown';
    };

    const stageChartItems = stages.map((st, idx) => ({
        label: `0${idx + 1} · ${st.title}`,
        value: st.status === 'done' ? 100 : st.status === 'in_progress' ? 50 : 0,
        text: statusLabel(st.status),
        tone: st.status === 'done' ? 'success' : st.status === 'in_progress' ? 'primary' : 'warning',
    }));

    return (
        <div className="max-w-6xl mx-auto space-y-6">
            <PageHeader
                eyebrow={greeting}
                icon="dashboard"
                title={user?.username || 'Student Dashboard'}
                description={
                    hasProfile === false
                        ? 'Set up your profile to get started with assessments and project matching.'
                        : profile
                            ? `${profile.branchName || profile.branch?.name || 'No branch'} · ${profile.domainName || profile.domain?.name || 'No domain'}`
                            : 'Loading your profile...'
                }
                actions={
                    <div className="flex flex-wrap gap-2.5">
                        <Link to="/profile" className={buttonClasses({ variant: 'outline', size: 'md' })}>
                            <Icon name="user" className="w-4 h-4" />
                            <span>{hasProfile === false ? 'Create Profile' : 'My Profile'}</span>
                        </Link>
                        <Link to="/recommendations" className={buttonClasses({ variant: 'primary', size: 'md' })}>
                            <Icon name="sparkles" className="w-4 h-4" />
                            <span>Recommendations</span>
                        </Link>
                    </div>
                }
            />

            {/* Enterprise Workspace Command Strip */}
            <section
                aria-label="Active workspace summary"
                className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6"
            >
                <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-5">
                    <div className="min-w-0 space-y-2">
                        <div className="flex flex-wrap items-center gap-2">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                <Icon name="compass" className="w-3.5 h-3.5 text-accent" />
                                <span>Workspace Telemetry</span>
                            </span>
                            <span className="text-xs font-medium text-ink-secondary-on-dark">
                                {doneCount} of {stages.length} stages completed
                            </span>
                        </div>
                        <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words">
                            {activeProjectLoading
                                ? 'Loading active project...'
                                : activeProjObj
                                    ? (activeProjObj.title || activeProjObj.projectTitle)
                                    : 'No active project selected yet'}
                        </h2>
                        <p className="text-sm text-ink-secondary-on-dark max-w-2xl">
                            {activeProjObj
                                ? `Current stage: ${currentStage.title} (${currentStage.desc}). ${latestR ? `Latest readiness verdict: ${latestR.finalVerdict}.` : 'Readiness report pending.'}`
                                : 'Complete your academic profile and select a recommended project to activate planning, execution, and readiness tracking.'}
                        </p>
                    </div>

                    <div className="flex flex-col sm:flex-row sm:items-center gap-3 shrink-0">
                        <div className="grid grid-cols-2 gap-3 px-4 py-3 rounded-card bg-sidebar-hover border border-white/10">
                            <div>
                                <p className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark font-semibold">Profile</p>
                                <p className="text-base font-bold text-ink-on-dark tabular-nums">
                                    {profileLoading ? '—' : hasProfile ? `${completion}%` : '0%'}
                                </p>
                            </div>
                            <div>
                                <p className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark font-semibold">Readiness</p>
                                <p className="text-base font-bold text-ink-on-dark truncate max-w-[120px]">
                                    {latestR ? latestR.finalVerdict : 'Pending'}
                                </p>
                            </div>
                        </div>
                        <div className="flex flex-wrap gap-2.5">
                            <Link
                                to={currentStage.to}
                                className="inline-flex items-center justify-center gap-2 min-h-[44px] px-4 py-2 rounded-control bg-primary hover:bg-primary-hover text-ink-on-dark text-sm font-semibold transition-colors"
                            >
                                <span>Continue: {currentStage.title}</span>
                                <Icon name="arrowRight" className="w-4 h-4" />
                            </Link>
                            <Link
                                to="/predict"
                                className="inline-flex items-center justify-center gap-2 min-h-[44px] px-4 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm font-medium transition-colors"
                            >
                                <Icon name="barChart" className="w-4 h-4" />
                                <span>Feasibility</span>
                            </Link>
                        </div>
                    </div>
                </div>
            </section>

            {/* Stats Row */}
            {profileLoading ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    {[...Array(4)].map((_, i) => <SkeletonCard key={i} lines={1} />)}
                </div>
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    <KpiCard
                        icon="graduationCap"
                        label="Skills"
                        value={profile?.skills?.length ?? 'Not available'}
                        sub="registered skills"
                        tone="primary"
                    />
                    <KpiCard
                        icon="clipboardCheck"
                        label="Assessments"
                        value={assessLoading ? '—' : (assessmentTotal ?? recentResults.length)}
                        sub="completed assessments"
                        tone="info"
                    />
                    <KpiCard
                        icon="clock"
                        label="Dev Time"
                        value={profile?.availableTimeWeeks ? `${profile.availableTimeWeeks}w` : 'Not available'}
                        sub="available timeline"
                        tone="success"
                    />
                    <KpiCard
                        icon="users"
                        label="Team Size"
                        value={profile?.teamSize ?? 'Not available'}
                        sub="preferred size"
                        tone="warning"
                    />
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                {/* Profile Summary Card */}
                <div className="lg:col-span-1">
                    <Card className="h-full flex flex-col">
                        <CardHeader
                            actions={
                                <Link
                                    to="/profile"
                                    className="inline-flex items-center justify-center sm:justify-start gap-1 min-h-[44px] min-w-[44px] sm:min-h-0 sm:min-w-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:text-primary-hover"
                                >
                                    <span>Edit</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            }
                        >
                            <CardTitle className="flex items-center gap-2">
                                <Icon name="user" className="w-4 h-4 text-primary" />
                                <span>Profile</span>
                            </CardTitle>
                        </CardHeader>
                        <CardBody className="flex-1">
                            {profileLoading ? (
                                <div className="space-y-3">
                                    <Skeleton className="h-4 w-3/4" />
                                    <Skeleton className="h-4 w-1/2" />
                                    <Skeleton className="h-2 w-full mt-4" />
                                </div>
                            ) : profileError ? (
                                <ErrorState
                                    title="Profile error"
                                    message={profileError}
                                    onRetry={() => loadDashboardInitialData()}
                                />
                            ) : hasProfile === false ? (
                                <EmptyState
                                    icon="user"
                                    title="No profile yet"
                                    description="Create your academic profile to unlock skill assessments and project matching."
                                    actionLabel="Create Profile"
                                    actionTo="/profile"
                                />
                            ) : profile ? (
                                <div className="space-y-4">
                                    <div className="flex items-center gap-3">
                                        <div className="h-12 w-12 rounded-full bg-accent-soft border border-primary/20 flex items-center justify-center overflow-hidden shrink-0">
                                            {profile.photoUrl
                                                ? <img src={profile.photoUrl} alt={user?.username} className="h-full w-full object-cover" />
                                                : <span className="text-primary text-lg font-bold uppercase">{user?.username?.charAt(0)}</span>
                                            }
                                        </div>
                                        <div className="min-w-0">
                                            <p className="font-semibold text-ink-primary truncate">{user?.username}</p>
                                            <p className="text-sm sm:text-xs text-ink-secondary truncate">{profile.branchName || 'Not specified'}</p>
                                        </div>
                                    </div>

                                    <div className="space-y-2 text-sm border-t border-divider pt-3">
                                        <div className="flex justify-between gap-2">
                                            <span className="text-ink-secondary">Domain</span>
                                            <span className="font-medium text-ink-primary text-right truncate">{profile.domainName || 'Not specified'}</span>
                                        </div>
                                        <div className="flex justify-between gap-2">
                                            <span className="text-ink-secondary">Level</span>
                                            <span className="font-medium text-ink-primary">{profile.academicLevel || 'Not specified'}</span>
                                        </div>
                                    </div>

                                    <div>
                                        <div className="flex justify-between text-xs mb-1.5">
                                            <span className="text-ink-secondary font-medium">Profile Completion</span>
                                            <span className={`font-bold ${completion === 100 ? 'text-success-fg' : 'text-primary'}`}>{completion}%</span>
                                        </div>
                                        <div className="h-2 bg-surface-subtle rounded-full overflow-hidden">
                                            <div
                                                className={`h-full rounded-full transition-all ${completion === 100 ? 'bg-success' : 'bg-primary'}`}
                                                style={{ width: `${completion}%` }}
                                            />
                                        </div>
                                    </div>

                                    {profile.skills?.length > 0 && (
                                        <div>
                                            <p className="text-sm sm:text-xs font-semibold text-ink-secondary mb-2">Skills</p>
                                            <div className="flex flex-wrap gap-1.5">
                                                {profile.skills.slice(0, 6).map((s, i) => (
                                                    <Badge key={i} size="sm" variant={profBadgeVariant[s.proficiencyLevel] || 'neutral'}>
                                                        {s.skillName}
                                                    </Badge>
                                                ))}
                                                {profile.skills.length > 6 && (
                                                    <Badge size="sm" variant="neutral">
                                                        +{profile.skills.length - 6} more
                                                    </Badge>
                                                )}
                                            </div>
                                        </div>
                                    )}
                                </div>
                            ) : null}
                        </CardBody>
                    </Card>
                </div>

                {/* Recent Assessments Card */}
                <div className="lg:col-span-2">
                    <Card className="h-full flex flex-col">
                        <CardHeader
                            actions={
                                <Link
                                    to="/assessments"
                                    className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-0 px-2 py-1 text-sm sm:text-xs font-semibold text-primary hover:text-primary-hover"
                                >
                                    <span>View all</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            }
                        >
                            <CardTitle className="flex items-center gap-2">
                                <Icon name="clipboardCheck" className="w-4 h-4 text-primary" />
                                <span>Recent Assessments</span>
                            </CardTitle>
                        </CardHeader>
                        <CardBody className="flex-1">
                            {assessLoading ? (
                                <div className="space-y-3">
                                    {[...Array(3)].map((_, i) => <Skeleton key={i} className="h-16" />)}
                                </div>
                            ) : assessError ? (
                                <ErrorState
                                    title="Assessments error"
                                    message={assessError}
                                    onRetry={() => loadDashboardInitialData()}
                                />
                            ) : recentResults.length === 0 ? (
                                <EmptyState
                                    icon="target"
                                    title="No assessments taken yet"
                                    description="Complete a skill assessment to record verified technical proficiency scores."
                                    actionLabel="Start an Assessment"
                                    actionTo="/assessments"
                                />
                            ) : (
                                <div className="space-y-3">
                                    {recentResults.map((r) => (
                                        <div
                                            key={r.id}
                                            className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-4 rounded-card bg-surface-secondary border border-border hover:border-primary/40 transition-colors"
                                        >
                                            <div className="min-w-0">
                                                <p className="text-sm font-semibold text-ink-primary truncate">
                                                    Domain Quiz — {r.skillResults?.map(s => s.skillName).join(', ') || 'Multiple skills'}
                                                </p>
                                                <p className="text-sm sm:text-xs text-ink-muted-text mt-0.5">
                                                    {r.createdAt ? new Date(r.createdAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : 'Date unavailable'}
                                                </p>
                                            </div>
                                            <div className="flex items-center gap-3 shrink-0">
                                                <span className="text-sm font-bold text-ink-primary">
                                                    {Number(r.percentage).toFixed(0)}%
                                                </span>
                                                <Badge size="sm" variant={levelVariant(r.level)}>
                                                    {r.level}
                                                </Badge>
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            )}
                        </CardBody>
                    </Card>
                </div>
            </div>

            {/* Analytics Telemetry Row */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <ChartWrapper
                    title="Recent Assessment Performance"
                    subtitle="Scores recorded from your submitted domain quizzes"
                    items={assessmentScoreItems}
                    valueSuffix="%"
                    empty={!assessLoading && assessmentScoreItems.length === 0}
                    emptyTitle="No assessment results yet"
                    emptyDescription="Take a domain skill assessment to chart your verified scores here."
                    ariaLabel="Recent assessment score bars"
                />
                <ChartWrapper
                    title="Registered Skill Mix"
                    subtitle={totalRegisteredSkills > 0 ? `Distribution across ${totalRegisteredSkills} profile skills` : 'Add technical skills in your profile'}
                    items={skillMixItems}
                    valueSuffix="%"
                    empty={!profileLoading && skillMixItems.length === 0}
                    emptyTitle="No skills registered yet"
                    emptyDescription="Add your technical stack and proficiency levels in Student Profile."
                    ariaLabel="Registered skill proficiency mix"
                />
            </div>

            {/* Your Project Journey (7 Stages) */}
            <Card>
                <CardHeader
                    actions={
                        <Link
                            to={currentStage.to}
                            className={buttonClasses({ variant: 'primary', size: 'sm' })}
                        >
                            <span>Continue: {currentStage.title}</span>
                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                        </Link>
                    }
                >
                    <CardTitle className="flex items-center gap-2">
                        <Icon name="compass" className="w-4 h-4 text-primary" />
                        <span>Your Project Journey</span>
                    </CardTitle>
                </CardHeader>
                <CardBody className="space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                        {activeProjObj ? (
                            <p className="text-sm sm:text-xs text-ink-secondary">
                                Active project: <span className="font-semibold text-ink-primary">{activeProjObj.title || activeProjObj.projectTitle}</span>
                            </p>
                        ) : (
                            <p className="text-sm sm:text-xs text-ink-secondary">
                                Select a project from recommendations to unlock planning and execution tracking.
                            </p>
                        )}
                        <StatusIndicator
                            status={doneCount === stages.length ? 'success' : doneCount > 0 ? 'info' : 'neutral'}
                            label={`${doneCount} of ${stages.length} stages completed`}
                            size="sm"
                        />
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-2.5">
                        {stages.map((stage, idx) => {
                            const isCurrent = stage.key === currentStage.key;
                            return (
                                <Link
                                    key={stage.key}
                                    to={stage.to}
                                    className={`p-3 min-h-[44px] rounded-card border transition-colors flex flex-col justify-between gap-2 ${
                                        isCurrent
                                            ? 'border-primary bg-accent-soft ring-1 ring-primary/30'
                                            : 'border-border bg-surface hover:border-primary/40 hover:bg-surface-secondary'
                                    }`}
                                >
                                    <div className="flex items-center justify-between gap-1">
                                        <span className="text-xs font-bold text-ink-muted-text">0{idx + 1}</span>
                                        <Badge size="sm" variant={statusVariant(stage.status)}>
                                            {statusLabel(stage.status)}
                                        </Badge>
                                    </div>
                                    <div>
                                        <p className={`text-sm font-bold ${isCurrent ? 'text-primary' : 'text-ink-primary'}`}>
                                            {stage.title}
                                        </p>
                                        <p className="text-sm sm:text-xs text-ink-secondary leading-tight mt-0.5">{stage.desc}</p>
                                    </div>
                                </Link>
                            );
                        })}
                    </div>

                    <div className="pt-2 border-t border-divider">
                        <ChartWrapper
                            title="Stage Readiness Overview"
                            subtitle="Status derived directly from your recorded profile, roadmap, tasks, traceability, quality, and readiness records"
                            items={stageChartItems}
                        />
                    </div>

                    <div className="pt-3 border-t border-divider flex flex-wrap items-center justify-between gap-2 text-sm sm:text-xs">
                        <span className="text-ink-secondary">
                            {latestR ? (
                                <>
                                    Readiness verdict: <strong className="text-ink-primary">{latestR.finalVerdict}</strong>
                                    {missingDimsCount != null && ` · ${missingDimsCount} missing dimension${missingDimsCount === 1 ? '' : 's'}`}
                                </>
                            ) : (
                                'No readiness report yet'
                            )}
                        </span>
                        <Link
                            to="/readiness"
                            className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-[36px] px-2 py-1 text-primary hover:text-primary-hover font-semibold"
                        >
                            <span>View Readiness Report</span>
                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                        </Link>
                    </div>
                </CardBody>
            </Card>
        </div>
    );
};

export default Dashboard;
