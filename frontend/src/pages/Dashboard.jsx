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

// ─── Helpers ──────────────────────────────────────────────────────────────────

const levelColor = (level) => {
    if (level === 'ADVANCED')     return 'bg-green-100 text-green-700 border-green-200';
    if (level === 'INTERMEDIATE') return 'bg-blue-100 text-blue-700 border-blue-200';
    return 'bg-gray-100 text-gray-600 border-gray-200';
};

const profColor = {
    BEGINNER:     'bg-slate-100 text-slate-700',
    INTERMEDIATE: 'bg-blue-100 text-blue-700',
    ADVANCED:     'bg-indigo-100 text-indigo-700',
    EXPERT:       'bg-violet-100 text-violet-700',
};

// ─── Skeleton ─────────────────────────────────────────────────────────────────

const Skeleton = ({ className = '' }) => (
    <div className={`animate-pulse bg-gray-200 rounded-lg ${className}`} />
);

// ─── Stat Card ────────────────────────────────────────────────────────────────

const StatCard = ({ label, value, sub, color = 'indigo', icon }) => {
    const colors = {
        indigo: 'from-indigo-500 to-indigo-600',
        violet: 'from-violet-500 to-violet-600',
        emerald: 'from-emerald-500 to-emerald-600',
        amber:   'from-amber-400 to-amber-500',
    };

    return (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 flex items-center gap-4 hover:shadow-md transition-shadow">
            <div className={`h-12 w-12 rounded-xl bg-gradient-to-br ${colors[color]} flex items-center justify-center shrink-0 shadow-sm`}>
                <span className="text-white text-xl">{icon}</span>
            </div>
            <div className="min-w-0">
                <p className="text-2xl font-bold text-gray-900 leading-tight">{value}</p>
                <p className="text-sm font-medium text-gray-500 truncate">{label}</p>
                {sub && <p className="text-xs text-gray-400 mt-0.5">{sub}</p>}
            </div>
        </div>
    );
};

// ─── Section Card ─────────────────────────────────────────────────────────────

const SectionCard = ({ title, icon, action, children }) => (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
        <div className="px-6 py-4 border-b border-gray-50 flex items-center justify-between">
            <div className="flex items-center gap-2">
                <span className="text-lg">{icon}</span>
                <h2 className="text-base font-semibold text-gray-800">{title}</h2>
            </div>
            {action}
        </div>
        <div className="p-6">{children}</div>
    </div>
);

// ─── Profile Completion ───────────────────────────────────────────────────────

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

// ─── Main Dashboard ───────────────────────────────────────────────────────────

const Dashboard = () => {
    const { user } = useContext(AuthContext);
    const isAdmin = user?.role === 'ADMIN' || user?.role === 'ROLE_ADMIN';
    const activeProjectCtx = useActiveProject();
    const activeProjectId = activeProjectCtx?.activeProjectId ?? null;
    const activeProjects = activeProjectCtx?.projects ?? [];
    const activeProjectLoading = activeProjectCtx?.loading ?? false;

    const [profile,       setProfile]       = useState(null);
    const [recentResults, setRecentResults] = useState([]);
    const [assessmentTotal, setAssessmentTotal] = useState(null);
    const [profileLoading, setProfileLoading] = useState(true);
    const [assessLoading,  setAssessLoading]  = useState(true);
    const [hasProfile,    setHasProfile]    = useState(null); // null = unknown
    const [profileError,  setProfileError]  = useState(null);
    const [assessError,   setAssessError]   = useState(null);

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

        // Load profile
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

        // Load last 3 assessment results + real totalElements count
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

    return (
        <div className="max-w-6xl mx-auto space-y-8">

            {/* ─── Hero Header ──────────────────────────────────────────────── */}
            <div className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-indigo-600 via-indigo-700 to-violet-700 p-8 text-white shadow-xl shadow-indigo-200">
                {/* Decorative blobs */}
                <div className="absolute -top-10 -right-10 h-40 w-40 rounded-full bg-white/10 blur-2xl pointer-events-none" />
                <div className="absolute bottom-0 left-1/3 h-32 w-32 rounded-full bg-violet-400/20 blur-2xl pointer-events-none" />

                <div className="relative flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6">
                    <div>
                        <p className="text-indigo-200 text-sm font-medium mb-1">{greeting} 👋</p>
                        <h1 className="text-3xl font-bold">{user?.username}</h1>
                        <p className="text-indigo-200 text-sm mt-2">
                            {hasProfile === false
                                ? 'Set up your profile to get started with assessments and project matching.'
                                : profile
                                    ? `${profile.branchName || profile.branch?.name || 'No branch'} · ${profile.domainName || profile.domain?.name || 'No domain'}`
                                    : 'Loading your profile…'}
                        </p>
                    </div>

                    <div className="flex gap-3 shrink-0">
                        <Link
                            to="/profile"
                            className="flex items-center gap-2 px-5 py-2.5 text-sm font-semibold bg-white text-indigo-700 rounded-xl hover:bg-indigo-50 shadow-md transition-colors"
                        >
                            <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
                            </svg>
                            {hasProfile === false ? 'Create Profile' : 'My Profile'}
                        </Link>
                        <Link
                            to="/recommendations"
                            className="flex items-center gap-2 px-5 py-2.5 text-sm font-semibold bg-white/20 text-white border border-white/30 rounded-xl hover:bg-white/30 transition-colors"
                        >
                            <span>✨</span>
                            Recommendations
                        </Link>
                    </div>
                </div>
            </div>

            {/* ─── Stats Row ────────────────────────────────────────────────── */}
            {profileLoading ? (
                <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                    {[...Array(4)].map((_, i) => <Skeleton key={i} className="h-24" />)}
                </div>
            ) : (
                <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                    <StatCard
                        icon="🎓"
                        label="Skills"
                        value={profile?.skills?.length ?? '—'}
                        sub="registered skills"
                        color="indigo"
                    />
                    <StatCard
                        icon="📝"
                        label="Assessments"
                        value={assessLoading ? '—' : (assessmentTotal ?? recentResults.length)}
                        sub="taken so far"
                        color="violet"
                    />
                    <StatCard
                        icon="⏱"
                        label="Dev Time"
                        value={profile?.availableTimeWeeks ? `${profile.availableTimeWeeks}w` : '—'}
                        sub="available time"
                        color="emerald"
                    />
                    <StatCard
                        icon="👥"
                        label="Team Size"
                        value={profile?.teamSize ?? '—'}
                        sub="preferred size"
                        color="amber"
                    />
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">

                {/* ─── Profile Card ─────────────────────────────────────────── */}
                <div className="lg:col-span-1">
                    <SectionCard
                        title="Profile"
                        icon="◎"
                        action={
                            <Link to="/profile" className="text-xs font-medium text-indigo-600 hover:text-indigo-800 transition-colors">
                                Edit →
                            </Link>
                        }
                    >
                        {profileLoading ? (
                            <div className="space-y-3">
                                <Skeleton className="h-4 w-3/4" />
                                <Skeleton className="h-4 w-1/2" />
                                <Skeleton className="h-2 w-full mt-4" />
                            </div>
                        ) : profileError ? (
                            <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-xs text-red-700 space-y-2">
                                <p>{profileError}</p>
                                <button
                                    type="button"
                                    onClick={() => loadDashboardInitialData()}
                                    className="px-3 py-1 rounded-lg bg-red-600 text-white font-semibold hover:bg-red-700"
                                >
                                    Retry
                                </button>
                            </div>
                        ) : hasProfile === false ? (
                            <div className="text-center py-4 space-y-3">
                                <div className="h-14 w-14 mx-auto rounded-full bg-indigo-50 border-2 border-dashed border-indigo-200 flex items-center justify-center">
                                    <span className="text-2xl">👤</span>
                                </div>
                                <p className="text-sm text-gray-500">No profile yet.</p>
                                <Link
                                    to="/profile"
                                    className="inline-block px-4 py-2 text-sm font-medium text-white bg-indigo-600 rounded-lg hover:bg-indigo-700 transition-colors"
                                >
                                    Create Profile
                                </Link>
                            </div>
                        ) : profile ? (
                            <div className="space-y-4">
                                {/* Avatar + name */}
                                <div className="flex items-center gap-3">
                                    <div className="h-12 w-12 rounded-full bg-gradient-to-br from-indigo-400 to-violet-500 flex items-center justify-center overflow-hidden shrink-0 shadow-md">
                                        {profile.photoUrl
                                            ? <img src={profile.photoUrl} alt={user?.username} className="h-full w-full object-cover" />
                                            : <span className="text-white text-lg font-bold uppercase">{user?.username?.charAt(0)}</span>
                                        }
                                    </div>
                                    <div>
                                        <p className="font-semibold text-gray-900">{user?.username}</p>
                                        <p className="text-xs text-gray-500">{profile.branchName || '—'}</p>
                                    </div>
                                </div>

                                {/* Info */}
                                <div className="space-y-1.5 text-sm">
                                    <div className="flex justify-between">
                                        <span className="text-gray-500">Domain</span>
                                        <span className="font-medium text-gray-800 text-right max-w-[160px] truncate">{profile.domainName || '—'}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-500">Level</span>
                                        <span className="font-medium text-gray-800">{profile.academicLevel || '—'}</span>
                                    </div>
                                </div>

                                {/* Completion bar */}
                                <div>
                                    <div className="flex justify-between text-xs mb-1">
                                        <span className="text-gray-500 font-medium">Profile Completion</span>
                                        <span className={`font-bold ${completion === 100 ? 'text-emerald-600' : 'text-indigo-600'}`}>{completion}%</span>
                                    </div>
                                    <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                                        <div
                                            className={`h-full rounded-full transition-all duration-700 ${completion === 100 ? 'bg-emerald-500' : 'bg-gradient-to-r from-indigo-500 to-violet-500'}`}
                                            style={{ width: `${completion}%` }}
                                        />
                                    </div>
                                </div>

                                {/* Skills preview */}
                                {profile.skills?.length > 0 && (
                                    <div>
                                        <p className="text-xs font-semibold text-gray-500 mb-2">Skills</p>
                                        <div className="flex flex-wrap gap-1.5">
                                            {profile.skills.slice(0, 6).map((s, i) => (
                                                <span key={i} className={`text-xs px-2 py-0.5 rounded-full font-medium ${profColor[s.proficiencyLevel] || 'bg-gray-100 text-gray-700'}`}>
                                                    {s.skillName}
                                                </span>
                                            ))}
                                            {profile.skills.length > 6 && (
                                                <span className="text-xs px-2 py-0.5 rounded-full bg-gray-100 text-gray-500">
                                                    +{profile.skills.length - 6} more
                                                </span>
                                            )}
                                        </div>
                                    </div>
                                )}
                            </div>
                        ) : null}
                    </SectionCard>
                </div>

                {/* ─── Assessment History ───────────────────────────────────── */}
                <div className="lg:col-span-2">
                    <SectionCard
                        title="Recent Assessments"
                        icon="📋"
                        action={
                            <Link to="/assessments" className="text-xs font-medium text-indigo-600 hover:text-indigo-800 transition-colors">
                                View all →
                            </Link>
                        }
                    >
                        {assessLoading ? (
                            <div className="space-y-3">
                                {[...Array(3)].map((_, i) => <Skeleton key={i} className="h-16" />)}
                            </div>
                        ) : assessError ? (
                            <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-xs text-red-700 space-y-2">
                                <p>{assessError}</p>
                                <button
                                    type="button"
                                    onClick={() => loadDashboardInitialData()}
                                    className="px-3 py-1 rounded-lg bg-red-600 text-white font-semibold hover:bg-red-700"
                                >
                                    Retry
                                </button>
                            </div>
                        ) : recentResults.length === 0 ? (
                            <div className="text-center py-8 space-y-3">
                                <span className="text-4xl">🎯</span>
                                <p className="text-sm text-gray-500">No assessments taken yet.</p>
                                <Link
                                    to="/assessments"
                                    className="inline-flex items-center gap-2 px-4 py-2 text-sm font-medium text-white bg-indigo-600 rounded-lg hover:bg-indigo-700 transition-colors"
                                >
                                    Start an Assessment
                                </Link>
                            </div>
                        ) : (
                            <div className="space-y-3">
                                {recentResults.map((r) => (
                                    <div key={r.id} className="flex items-center justify-between p-4 rounded-xl bg-gray-50 border border-gray-100 hover:border-indigo-100 hover:bg-indigo-50/30 transition-colors">
                                        <div className="min-w-0">
                                            <p className="text-sm font-semibold text-gray-800 truncate">
                                                Domain Quiz — {r.skillResults?.map(s => s.skillName).join(', ') || 'Multiple skills'}
                                            </p>
                                            <p className="text-xs text-gray-400 mt-0.5">
                                                {r.createdAt ? new Date(r.createdAt).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) : ''}
                                            </p>
                                        </div>
                                        <div className="flex items-center gap-3 shrink-0 ml-3">
                                            <span className="text-sm font-bold text-gray-700">
                                                {Number(r.percentage).toFixed(0)}%
                                            </span>
                                            <span className={`inline-block px-2.5 py-0.5 text-xs font-bold uppercase rounded-full border ${levelColor(r.level)}`}>
                                                {r.level}
                                            </span>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </SectionCard>
                </div>
            </div>

            {/* ─── Your Project Journey (7 Stages) ───────────────────────────── */}
            {(() => {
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

                const statusBadge = (st) => {
                    if (st === 'done') return 'bg-emerald-100 text-emerald-700 border-emerald-200';
                    if (st === 'in_progress') return 'bg-indigo-100 text-indigo-700 border-indigo-200';
                    if (st === 'pending') return 'bg-slate-100 text-slate-600 border-slate-200';
                    return 'bg-amber-50 text-amber-700 border-amber-200';
                };

                const statusLabel = (st) => {
                    if (st === 'done') return 'Done';
                    if (st === 'in_progress') return 'In progress';
                    if (st === 'pending') return 'Pending';
                    return 'Unknown';
                };

                return (
                    <SectionCard
                        title="Your Project Journey"
                        icon="🧭"
                        action={
                            <Link
                                to={currentStage.to}
                                className="inline-flex items-center gap-1.5 px-4 py-1.5 text-xs font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-lg shadow-sm transition-colors"
                            >
                                <span>Continue: {currentStage.title}</span>
                                <span>→</span>
                            </Link>
                        }
                    >
                        <div className="space-y-4">
                            {activeProjObj && (
                                <p className="text-xs text-gray-600">
                                    Active project: <span className="font-semibold text-gray-900">{activeProjObj.title || activeProjObj.projectTitle}</span>
                                </p>
                            )}

                            <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2.5">
                                {stages.map((stage, idx) => {
                                    const isCurrent = stage.key === currentStage.key;
                                    return (
                                        <Link
                                            key={stage.key}
                                            to={stage.to}
                                            className={`p-3 rounded-xl border transition-all flex flex-col justify-between gap-2 ${
                                                isCurrent
                                                    ? 'border-indigo-500 bg-indigo-50/70 ring-1 ring-indigo-300 shadow-sm'
                                                    : 'border-gray-200 bg-white hover:border-indigo-200 hover:bg-gray-50'
                                            }`}
                                        >
                                            <div className="flex items-center justify-between gap-1">
                                                <span className="text-[11px] font-bold text-gray-400">0{idx + 1}</span>
                                                <span className={`text-[10px] font-semibold px-1.5 py-0.5 rounded-full border ${statusBadge(stage.status)}`}>
                                                    {statusLabel(stage.status)}
                                                </span>
                                            </div>
                                            <div>
                                                <p className={`text-sm font-bold ${isCurrent ? 'text-indigo-800' : 'text-gray-900'}`}>
                                                    {stage.title}
                                                </p>
                                                <p className="text-[11px] text-gray-500 leading-tight mt-0.5">{stage.desc}</p>
                                            </div>
                                        </Link>
                                    );
                                })}
                            </div>

                            <div className="pt-3 border-t border-gray-100 flex flex-wrap items-center justify-between gap-2 text-xs">
                                <span className="text-gray-600">
                                    {latestR ? (
                                        <>
                                            Readiness verdict: <strong className="text-gray-900">{latestR.finalVerdict}</strong>
                                            {missingDimsCount != null && ` · ${missingDimsCount} missing dimension${missingDimsCount === 1 ? '' : 's'}`}
                                        </>
                                    ) : (
                                        'No readiness report yet'
                                    )}
                                </span>
                                <Link to="/readiness" className="text-indigo-600 hover:text-indigo-800 font-semibold">
                                    View Readiness Report →
                                </Link>
                            </div>
                        </div>
                    </SectionCard>
                );
            })()}
        </div>
    );
};

export default Dashboard;
