import React, { useEffect, useState, useContext } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import adminService from '../services/adminService';
import { Icon, PageHeader, Button, Card, KpiCard, ChartWrapper, ErrorState, Skeleton } from '../components/ui';

// ─── Helpers ──────────────────────────────────────────────────────────────────

const fmt = (n) => (n ?? 0).toLocaleString();

// ─── Section Header ────────────────────────────────────────────────────────────

const SectionHeader = ({ icon, title, subtitle }) => (
    <div className="flex items-center gap-3 mb-5">
        <div className="h-10 w-10 rounded-control bg-accent-soft border border-primary/20 text-primary flex items-center justify-center shrink-0">
            <Icon name={icon} className="w-5 h-5" />
        </div>
        <div className="min-w-0">
            <h2 className="text-base font-bold text-ink-primary">{title}</h2>
            {subtitle && <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">{subtitle}</p>}
        </div>
    </div>
);

// ─── Metric Row ───────────────────────────────────────────────────────────────

const MetricRow = ({ label, value, total, color = 'primary' }) => {
    const pct = total > 0 ? Math.round((value / total) * 100) : 0;
    const barColors = {
        primary: 'bg-primary',
        success: 'bg-success',
        violet: 'bg-accent',
        warning: 'bg-warning',
        danger: 'bg-danger',
        info: 'bg-info',
    };
    return (
        <div className="flex flex-wrap sm:flex-nowrap items-center gap-2 sm:gap-4 min-w-0">
            <p className="text-sm font-medium text-ink-secondary w-full sm:w-44 min-w-0 sm:shrink-0">{label}</p>
            <div className="flex-1 min-w-0 h-2 bg-surface-secondary rounded-full overflow-hidden">
                <div
                    className={`h-full ${barColors[color] || 'bg-primary'} rounded-full transition-all duration-700`}
                    style={{ width: `${pct}%` }}
                />
            </div>
            <p className="text-sm font-bold text-ink-primary min-w-[3rem] text-right shrink-0 tabular-nums">{fmt(value)}</p>
            <p className="text-sm sm:text-xs text-ink-muted-text min-w-[2.5rem] text-right shrink-0 tabular-nums">{pct}%</p>
        </div>
    );
};

// ─── Main Component ───────────────────────────────────────────────────────────

const AdminDashboard = () => {
    const { user } = useContext(AuthContext);
    const [stats, setStats] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    // Guard: only ADMIN role can see this page
    if (user && user.role !== 'ROLE_ADMIN' && user.role !== 'ADMIN') {
        return <Navigate to="/dashboard" replace />;
    }

    useEffect(() => {
        let isMounted = true;
        const fetchStats = async () => {
            setLoading(true);
            setError('');
            try {
                const res = await adminService.getStats();
                if (isMounted) setStats(res.data);
            } catch (err) {
                if (isMounted) {
                    setError(
                        err?.response?.status === 403
                            ? 'Access denied. Admin role required.'
                            : err?.response?.data?.message || 'Failed to load admin statistics.'
                    );
                }
            } finally {
                if (isMounted) setLoading(false);
            }
        };
        fetchStats();
        return () => { isMounted = false; };
    }, []);

    const refreshStats = () => {
        setLoading(true);
        setStats(null);
        adminService.getStats()
            .then(res => setStats(res.data))
            .catch(err => setError(err?.response?.data?.message || 'Failed to refresh.'))
            .finally(() => setLoading(false));
    };

    return (
        <div className="space-y-6 pb-10">
            <PageHeader
                eyebrow="Admin Console"
                icon="lock"
                title="Platform Overview"
                description={`Real-time statistics across students, projects, assessments, and AI-assisted projects. Signed in as ${user?.username || 'admin'}.`}
                actions={
                    <Button
                        variant="primary"
                        onClick={refreshStats}
                        disabled={loading}
                        loading={loading}
                        icon="refresh"
                    >
                        {loading ? 'Loading…' : 'Refresh Stats'}
                    </Button>
                }
            />

            {/* ─── Error State ────────────────────────────────────────────── */}
            {error && (
                <ErrorState
                    title="Unable to Load Statistics"
                    message={`${error} Make sure the backend is running and your account has the ADMIN role.`}
                    onRetry={refreshStats}
                />
            )}

            {/* ─── Enterprise Admin Navy Telemetry Bar ───────────────────── */}
            {!loading && stats && (
                <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                    <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-5">
                        <div className="min-w-0 space-y-1.5">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                <Icon name="lock" className="w-3.5 h-3.5 text-accent" />
                                <span>Institution Governance Telemetry</span>
                            </span>
                            <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark">
                                Platform Operations &amp; ML Readiness
                            </h2>
                            <p className="text-xs sm:text-sm text-ink-secondary-on-dark">
                                {fmt(stats.totalStudents)} student(s) · {fmt(stats.totalProjects)} project(s) · {fmt(stats.trainingReadyRecords)} / 50 verified ML outcome record(s)
                            </p>
                        </div>
                        <div className="flex flex-wrap gap-2.5 shrink-0">
                            <Link
                                to="/admin/risks"
                                className="inline-flex items-center gap-1.5 min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active border border-white/15 text-ink-on-dark text-xs font-semibold transition-colors"
                            >
                                <Icon name="shield" className="w-4 h-4 text-warning" />
                                <span>Risk Center</span>
                            </Link>
                            <Link
                                to="/admin/ml-dataset"
                                className="inline-flex items-center gap-1.5 min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active border border-white/15 text-ink-on-dark text-xs font-semibold transition-colors"
                            >
                                <Icon name="database" className="w-4 h-4 text-accent" />
                                <span>ML Dataset</span>
                            </Link>
                            <Link
                                to="/admin/platform"
                                className="inline-flex items-center gap-1.5 min-h-[44px] px-4 py-2 rounded-control bg-primary hover:bg-primary-hover text-ink-on-dark text-xs font-semibold transition-colors"
                            >
                                <Icon name="server" className="w-4 h-4" />
                                <span>Platform Health</span>
                            </Link>
                        </div>
                    </div>
                </section>
            )}

            {/* ─── KPI Grid ───────────────────────────────────────────────── */}
            {loading ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    {Array.from({ length: 8 }).map((_, i) => (
                        <Skeleton key={i} className="h-28 rounded-card" />
                    ))}
                </div>
            ) : stats && (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    <KpiCard
                        label="Total Users"
                        value={fmt(stats.totalUsers)}
                        subtitle="All registered accounts"
                        icon="users"
                        tone="primary"
                    />
                    <KpiCard
                        label="Students"
                        value={fmt(stats.totalStudents)}
                        subtitle={`${stats.totalAdmins} admin(s)`}
                        icon="graduationCap"
                        tone="primary"
                    />
                    <KpiCard
                        label="Total Projects"
                        value={fmt(stats.totalProjects)}
                        subtitle={`${stats.catalogProjects} in catalog`}
                        icon="folderOpen"
                        tone="success"
                    />
                    <KpiCard
                        label="Approved Projects"
                        value={fmt(stats.approvedProjects)}
                        subtitle="Passed quality checks"
                        icon="checkCircle"
                        tone="success"
                    />
                    <KpiCard
                        label="AI-Generated Projects"
                        value={fmt(stats.aiGeneratedProjects)}
                        subtitle="AI-assisted syntheses"
                        icon="cpu"
                        tone="violet"
                    />
                    <KpiCard
                        label="Assessment Attempts"
                        value={fmt(stats.totalAssessmentAttempts)}
                        subtitle="Quiz sessions taken"
                        icon="clipboardCheck"
                        tone="warning"
                    />
                    <KpiCard
                        label="Skill Results"
                        value={fmt(stats.totalAssessmentResults)}
                        subtitle="Individual skill scores"
                        icon="target"
                        tone="primary"
                    />
                    <KpiCard
                        label="Technologies"
                        value={fmt(stats.totalTechnologies)}
                        subtitle={`${stats.totalSkills} skills · ${stats.totalDomains} domains`}
                        icon="wrench"
                        tone="neutral"
                    />
                </div>
            )}

            {/* ─── Detailed Breakdown ─────────────────────────────────────── */}
            {!loading && stats && (
                <div className="space-y-6">
                <ChartWrapper
                    title="Platform Ratios &amp; ML Gate Progress"
                    subtitle="Live institutional telemetry derived strictly from database record counts"
                    items={[
                        {
                            label: 'Project Quality Approval',
                            value: stats.totalProjects > 0 ? Math.round((stats.approvedProjects / stats.totalProjects) * 100) : 0,
                            text: `${fmt(stats.approvedProjects)}/${fmt(stats.totalProjects)} approved`,
                            tone: 'success',
                        },
                        {
                            label: 'ML Gate Readiness (Target 50)',
                            value: Math.min(100, Math.round(((stats.trainingReadyRecords || 0) / 50) * 100)),
                            text: `${fmt(stats.trainingReadyRecords)}/50 validated`,
                            tone: (stats.trainingReadyRecords || 0) >= 50 ? 'success' : 'warning',
                        },
                        {
                            label: 'Catalog Coverage',
                            value: stats.totalProjects > 0 ? Math.round((stats.catalogProjects / stats.totalProjects) * 100) : 0,
                            text: `${fmt(stats.catalogProjects)} catalog projects`,
                            tone: 'primary',
                        },
                    ]}
                    valueSuffix="%"
                    ariaLabel="Platform telemetry ratios"
                />
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">

                    {/* User Breakdown */}
                    <Card>
                        <SectionHeader
                            icon="user"
                            title="User Breakdown"
                            subtitle="Registered accounts by role"
                        />
                        <div className="space-y-4">
                            <MetricRow
                                label="Students"
                                value={stats.totalStudents}
                                total={stats.totalUsers}
                                color="primary"
                            />
                            <MetricRow
                                label="Administrators"
                                value={stats.totalAdmins}
                                total={stats.totalUsers}
                                color="danger"
                            />
                        </div>
                        <div className="mt-6 pt-4 border-t border-divider flex items-center justify-between text-xs text-ink-secondary">
                            <span>Total registered: <strong className="text-ink-primary">{fmt(stats.totalUsers)}</strong></span>
                        </div>
                    </Card>

                    {/* Project Breakdown */}
                    <Card>
                        <SectionHeader
                            icon="folderKanban"
                            title="Project Catalog Breakdown"
                            subtitle="Distribution by source and quality checks"
                        />
                        <div className="space-y-4">
                            <MetricRow
                                label="Catalog Projects"
                                value={stats.catalogProjects}
                                total={stats.totalProjects}
                                color="success"
                            />
                            <MetricRow
                                label="Quality Approved"
                                value={stats.approvedProjects}
                                total={stats.totalProjects}
                                color="info"
                            />
                            <MetricRow
                                label="AI-Generated Projects"
                                value={stats.aiGeneratedProjects}
                                total={stats.totalProjects}
                                color="violet"
                            />
                        </div>
                        <div className="mt-6 pt-4 border-t border-divider flex items-center justify-between text-xs text-ink-secondary">
                            <span>Total projects: <strong className="text-ink-primary">{fmt(stats.totalProjects)}</strong></span>
                            <span>
                                Approval rate:{' '}
                                <strong className="text-success-fg">
                                    {stats.totalProjects > 0
                                        ? Math.round((stats.approvedProjects / stats.totalProjects) * 100)
                                        : 0}%
                                </strong>
                            </span>
                        </div>
                    </Card>

                    {/* Assessment Activity */}
                    <Card>
                        <SectionHeader
                            icon="trendingUp"
                            title="Assessment Activity"
                            subtitle="Quiz attempts and skill evaluation results"
                        />
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                            <div className="bg-warning-bg border border-warning/30 rounded-card p-4 text-center">
                                <p className="text-3xl font-bold text-warning-fg tabular-nums">{fmt(stats.totalAssessmentAttempts)}</p>
                                <p className="text-xs font-semibold text-warning-fg mt-1">Total Quiz Attempts</p>
                            </div>
                            <div className="bg-info-bg border border-info/30 rounded-card p-4 text-center">
                                <p className="text-3xl font-bold text-info-fg tabular-nums">{fmt(stats.totalAssessmentResults)}</p>
                                <p className="text-xs font-semibold text-info-fg mt-1">Skill Results Recorded</p>
                            </div>
                        </div>
                        <div className="mt-4 bg-surface-secondary border border-border rounded-control p-4 text-xs text-ink-secondary leading-relaxed">
                            <strong className="text-ink-primary">Avg results per attempt:</strong>{' '}
                            {stats.totalAssessmentAttempts > 0
                                ? (stats.totalAssessmentResults / stats.totalAssessmentAttempts).toFixed(1)
                                : '—'}{' '}
                            skills evaluated per session.
                        </div>
                    </Card>

                    {/* Reference Data */}
                    <Card>
                        <SectionHeader
                            icon="layers"
                            title="Reference Data"
                            subtitle="Branches, domains, technologies, and skills seeded in DB"
                        />
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            {[
                                { label: 'Branches', value: stats.totalBranches, icon: 'layers', color: 'bg-success-bg border-success/30 text-success-fg' },
                                { label: 'Domains', value: stats.totalDomains, icon: 'target', color: 'bg-accent-soft border-primary/20 text-primary' },
                                { label: 'Technologies', value: stats.totalTechnologies, icon: 'wrench', color: 'bg-surface-secondary border-border text-ink-primary' },
                                { label: 'Skills', value: stats.totalSkills, icon: 'sparkles', color: 'bg-warning-bg border-warning/30 text-warning-fg' },
                            ].map(({ label, value, icon, color }) => (
                                <div key={label} className={`border rounded-card p-4 flex items-center gap-3 ${color}`}>
                                    <Icon name={icon} className="w-6 h-6 shrink-0" />
                                    <div>
                                        <p className="text-2xl font-bold leading-none tabular-nums">{fmt(value)}</p>
                                        <p className="text-xs font-semibold mt-1">{label}</p>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </Card>

                    {/* ML Dataset Pipeline */}
                    <Card className="lg:col-span-2">
                        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 mb-6">
                            <SectionHeader
                                icon="cpu"
                                title="ML Dataset Pipeline"
                                subtitle="Student-project feasibility dataset collection, verification, and preparation"
                            />
                            <div className="flex flex-wrap gap-2">
                                <Link
                                    to="/admin/ml-dataset"
                                    className="inline-flex items-center gap-1.5 min-h-[44px] sm:min-h-[38px] px-3.5 py-2 border border-primary/30 text-primary hover:bg-accent-soft text-xs font-semibold rounded-control transition-colors"
                                >
                                    <span>Dataset Studio</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                                <Link
                                    to="/admin/ml-model"
                                    className="inline-flex items-center gap-1.5 min-h-[44px] sm:min-h-[38px] px-3.5 py-2 bg-primary hover:bg-primary-hover text-ink-on-dark text-xs font-semibold rounded-control transition-colors"
                                >
                                    <span>ML Models</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            </div>
                        </div>
                        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                            <div className="bg-accent-soft border border-primary/20 rounded-card p-4 text-center">
                                <p className="text-3xl font-bold text-primary tabular-nums">{fmt(stats.totalMlDatasetRecords)}</p>
                                <p className="text-xs font-semibold text-primary mt-1">Total ML Records</p>
                            </div>
                            <div className="bg-warning-bg border border-warning/30 rounded-card p-4 text-center">
                                <p className="text-3xl font-bold text-warning-fg tabular-nums">{fmt(stats.pendingOutcomeRecords)}</p>
                                <p className="text-xs font-semibold text-warning-fg mt-1">Pending Actual Outcome</p>
                            </div>
                            <div className="bg-success-bg border border-success/30 rounded-card p-4 text-center">
                                <p className="text-3xl font-bold text-success-fg tabular-nums">{fmt(stats.trainingReadyRecords)}</p>
                                <p className="text-xs font-semibold text-success-fg mt-1">Training-Ready (Validated)</p>
                            </div>
                        </div>
                    </Card>
                </div>
                </div>
            )}

            {/* ─── Quick Links ────────────────────────────────────────────── */}
            <Card>
                <SectionHeader
                    icon="compass"
                    title="Quick Actions"
                    subtitle="Navigate to key administrative areas of the platform"
                />
                <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
                    {[
                        { to: '/dashboard', icon: 'dashboard', label: 'Overview', desc: 'View main dashboard', color: 'bg-accent-soft border-primary/20 text-primary' },
                        { to: '/admin/platform', icon: 'server', label: 'Platform Admin', desc: 'Health, checks, backups & users', color: 'bg-surface-secondary border-border text-ink-primary' },
                        { to: '/admin/ml-dataset', icon: 'database', label: 'ML Dataset Studio', desc: 'Outcome dataset collection', color: 'bg-accent-soft border-primary/20 text-primary' },
                        { to: '/admin/ml-model', icon: 'cpu', label: 'ML Models', desc: 'Model training & metrics', color: 'bg-surface-secondary border-border text-ink-primary' },
                        { to: '/predict', icon: 'target', label: 'Feasibility Predictor', desc: 'What-if scenario analysis', color: 'bg-violet-soft border-accent/20 text-violet-text' },
                        { to: '/admin/risks', icon: 'shield', label: 'Risk Governance', desc: 'Early warning & risk oversight', color: 'bg-warning-bg border-warning/30 text-warning-fg' },
                    ].map(({ to, icon, label, desc, color }) => (
                        <Link
                            key={to}
                            to={to}
                            className={`${color} border rounded-card p-4 flex flex-col items-center text-center gap-2 hover:shadow-card transition-shadow min-h-[112px]`}
                        >
                            <Icon name={icon} className="w-6 h-6 shrink-0" />
                            <div>
                                <p className="text-sm font-bold leading-snug">{label}</p>
                                <p className="text-xs opacity-90 mt-0.5">{desc}</p>
                            </div>
                        </Link>
                    ))}
                </div>
            </Card>

            {/* ─── System Info ────────────────────────────────────────────── */}
            <div className="bg-navy rounded-card p-6 text-ink-on-dark border border-sidebar-active">
                <div className="flex items-center gap-2 mb-4">
                    <span className="h-2 w-2 rounded-full bg-success" aria-hidden="true" />
                    <p className="text-sm font-bold text-ink-on-dark">System Status: Online</p>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 text-xs text-ink-secondary-on-dark">
                    <div>
                        <p className="text-ink-secondary-on-dark font-medium uppercase tracking-wider mb-1">Backend</p>
                        <p className="text-ink-on-dark font-semibold">Spring Boot 3.5</p>
                        <p>Port 8080</p>
                    </div>
                    <div>
                        <p className="text-ink-secondary-on-dark font-medium uppercase tracking-wider mb-1">Database</p>
                        <p className="text-ink-on-dark font-semibold">MySQL 8.x</p>
                        <p>JPA / Hibernate</p>
                    </div>
                    <div>
                        <p className="text-ink-secondary-on-dark font-medium uppercase tracking-wider mb-1">AI Integration</p>
                        <p className="text-ink-on-dark font-semibold">Provider Configured via Env</p>
                        <p>Optional external synthesis</p>
                    </div>
                    <div>
                        <p className="text-ink-secondary-on-dark font-medium uppercase tracking-wider mb-1">Frontend</p>
                        <p className="text-ink-on-dark font-semibold">React + Vite</p>
                        <p>Tailwind CSS 4</p>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default AdminDashboard;
