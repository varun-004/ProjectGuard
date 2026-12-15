import React, { useState, useEffect, useContext } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import projectRiskService from '../services/projectRiskService';
import {
    Icon,
    Input,
    PageHeader,
    Button,
    Card,
    KpiCard,
    ChartWrapper,
    EmptyState,
    ErrorState,
    Select,
    Skeleton,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
} from '../components/ui';

const severityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL': return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'HIGH': return 'bg-warning-bg text-warning-fg border-warning/30';
        case 'MEDIUM': return 'bg-warning-bg text-warning-fg border-warning/30';
        default: return 'bg-success-bg text-success-fg border-success/30';
    }
};

export function computeSeverityPercentage(count, total) {
    if (!total || total <= 0 || !count || count <= 0) return 0;
    return Math.min(100, Math.round((count / total) * 100));
}

export function formatNoDueDateSummary(milestonesCount = 0, tasksCount = 0) {
    const m = Number(milestonesCount) || 0;
    const t = Number(tasksCount) || 0;
    return `${m} milestone(s) and ${t} task(s) have no due date`;
}

const AdminRiskOverview = () => {
    const { user } = useContext(AuthContext);
    const [overview, setOverview] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [riskQuery, setRiskQuery] = useState('');
    const [severityFilter, setSeverityFilter] = useState('ALL');

    if (user && user.role !== 'ROLE_ADMIN' && user.role !== 'ADMIN') {
        return <Navigate to="/dashboard" replace />;
    }

    useEffect(() => {
        loadOverview();
    }, []);

    const loadOverview = async () => {
        setLoading(true);
        setError(null);
        try {
            const res = await projectRiskService.getAdminRiskOverview();
            setOverview(res.data);
        } catch (err) {
            console.error('Failed to load admin risk overview', err);
            setError(err.response?.data?.message || 'Failed to fetch admin risk overview.');
        } finally {
            setLoading(false);
        }
    };

    if (loading) {
        return (
            <div className="space-y-6">
                <Skeleton className="h-28 w-full rounded-panel" />
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    {[1, 2, 3, 4].map((i) => <Skeleton key={i} className="h-28 rounded-card" />)}
                </div>
                <Skeleton className="h-72 w-full rounded-card" />
            </div>
        );
    }

    const totalActiveRisks = overview?.totalActiveRisks || 0;
    const categoryChartData = ['SCHEDULE', 'TECHNICAL', 'RESOURCE', 'REQUIREMENT', 'QUALITY'].map((cat) => {
        const count = overview?.risksByCategory?.[cat] || 0;
        const pct = computeSeverityPercentage(count, totalActiveRisks);
        return { label: `${cat} (${pct}%)`, value: count, pct };
    });

    return (
        <div className="space-y-6">
            <PageHeader
                eyebrow="Admin Console"
                icon="shield"
                title="System Risk Analysis & Governance"
                description="Institution-wide oversight of student project execution risks, schedule delays, and early warning indicators."
                actions={
                    <Button
                        variant="primary"
                        onClick={loadOverview}
                        icon="refresh"
                    >
                        Refresh Risk State
                    </Button>
                }
            />

            {error && (
                <ErrorState
                    title="Unable to Load Risk Overview"
                    message={error}
                    onRetry={loadOverview}
                />
            )}

            {/* High-Level Stat Cards */}
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <KpiCard
                    label="Projects Tracked"
                    value={overview?.totalProjectsTracked || 0}
                    sub="Active student projects"
                    icon="folderKanban"
                    tone="primary"
                />
                <KpiCard
                    label="Active Risks"
                    value={totalActiveRisks}
                    subtitle="Across 5 risk dimensions"
                    icon="alertTriangle"
                    tone={totalActiveRisks > 0 ? 'warning' : 'neutral'}
                />
                <KpiCard
                    label="Critical Warnings"
                    value={overview?.totalCriticalWarnings || 0}
                    subtitle="Unresolved imminent hazards"
                    icon="shield"
                    tone={overview?.totalCriticalWarnings > 0 ? 'danger' : 'neutral'}
                />
                <KpiCard
                    label="Delayed Milestones"
                    value={overview?.totalDelayedMilestones || 0}
                    subtitle="Past target deadline"
                    icon="clock"
                    tone={overview?.totalDelayedMilestones > 0 ? 'danger' : 'neutral'}
                />
            </div>

            {/* Category Breakdown & Severity Distribution */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <ChartWrapper
                    title="Active Risks by Category"
                    subtitle={`${totalActiveRisks} total active risk(s) across 5 dimensions`}
                    data={categoryChartData}
                    valueSuffix=" risk(s)"
                    unavailable={!overview}
                    unavailableTitle="Risk category breakdown unavailable"
                    className="h-full"
                />

                <Card>
                    <h2 className="text-base font-bold text-ink-primary flex items-center gap-2 mb-4">
                        <Icon name="target" className="w-4 h-4 text-primary" />
                        <span>Severity Distribution</span>
                    </h2>
                    <div className="grid grid-cols-2 gap-3 pt-1">
                        <div className="p-4 bg-danger-bg border border-danger/30 rounded-card text-center">
                            <span className="text-xs font-bold text-danger-fg uppercase tracking-wider block">CRITICAL</span>
                            <span className="text-2xl font-bold text-danger-fg mt-1 block tabular-nums">
                                {overview?.risksBySeverity?.CRITICAL || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-warning-bg border border-warning/30 rounded-card text-center">
                            <span className="text-xs font-bold text-warning-fg uppercase tracking-wider block">HIGH</span>
                            <span className="text-2xl font-bold text-warning-fg mt-1 block tabular-nums">
                                {overview?.risksBySeverity?.HIGH || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-warning-bg border border-warning/30 rounded-card text-center">
                            <span className="text-xs font-bold text-warning-fg uppercase tracking-wider block">MEDIUM</span>
                            <span className="text-2xl font-bold text-warning-fg mt-1 block tabular-nums">
                                {overview?.risksBySeverity?.MEDIUM || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-success-bg border border-success/30 rounded-card text-center">
                            <span className="text-xs font-bold text-success-fg uppercase tracking-wider block">LOW</span>
                            <span className="text-2xl font-bold text-success-fg mt-1 block tabular-nums">
                                {overview?.risksBySeverity?.LOW || 0}
                            </span>
                        </div>
                    </div>
                </Card>
            </div>

            {/* High-Risk Student Projects Summary Table */}
            <Card padding="p-0" className="overflow-hidden">
                <div className="p-5 sm:p-6 border-b border-border flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                    <div>
                        <h2 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="alertTriangle" className="w-4 h-4 text-danger-fg" />
                            <span>High-Risk Projects Requiring Intervention</span>
                        </h2>
                        <p className="text-sm text-ink-secondary mt-0.5">
                            Projects with risk score ≥ 45.0 or delayed deliverables.
                        </p>
                    </div>
                    {(overview?.highRiskProjects?.length || 0) > 0 && (
                        <div className="flex flex-col sm:flex-row gap-2 w-full lg:w-auto">
                            <Input
                                aria-label="Search high-risk projects"
                                type="search"
                                placeholder="Filter project or student..."
                                value={riskQuery}
                                onChange={(e) => setRiskQuery(e.target.value)}
                                containerClassName="w-full sm:w-52"
                            />
                            <Select
                                aria-label="Filter by risk level"
                                value={severityFilter}
                                onChange={(e) => setSeverityFilter(e.target.value)}
                                containerClassName="w-full sm:w-40"
                            >
                                <option value="ALL">All Severities</option>
                                <option value="CRITICAL">CRITICAL</option>
                                <option value="HIGH">HIGH</option>
                                <option value="MEDIUM">MEDIUM</option>
                                <option value="LOW">LOW</option>
                            </Select>
                        </div>
                    )}
                </div>

                {overview?.statusMessage && (
                    <div className="px-5 sm:px-6 py-2.5 bg-surface-secondary border-b border-border text-xs text-ink-secondary flex flex-wrap items-center justify-between gap-2">
                        <span>{overview.statusMessage}</span>
                        {(overview.totalNoDueDateMilestones > 0 || overview.totalNoDueDateTasks > 0) && (
                            <span className="font-semibold text-warning-fg">
                                {formatNoDueDateSummary(overview.totalNoDueDateMilestones, overview.totalNoDueDateTasks)}
                            </span>
                        )}
                    </div>
                )}

                {(() => {
                    const list = overview?.highRiskProjects || [];
                    const normQ = riskQuery.trim().toLowerCase();
                    const filtered = list.filter((p) => {
                        if (severityFilter !== 'ALL' && p.riskLevel !== severityFilter) return false;
                        if (normQ && !(p.projectTitle || '').toLowerCase().includes(normQ) && !(p.studentName || '').toLowerCase().includes(normQ)) return false;
                        return true;
                    });
                    if (list.length === 0) {
                        return (
                            <EmptyState
                                icon="checkCircle"
                                title="Zero High-Risk Projects"
                                description={overview?.statusMessage || 'All monitored student projects are tracking within safe limits.'}
                            />
                        );
                    }
                    if (filtered.length === 0) {
                        return (
                            <EmptyState
                                icon="search"
                                title="No Matching High-Risk Projects"
                                description="Clear search or severity filter to view all flagged projects."
                                actionLabel="Reset Filters"
                                onAction={() => { setRiskQuery(''); setSeverityFilter('ALL'); }}
                            />
                        );
                    }
                    return (
                    <div className="p-4">
                        <Table stackOnMobile ariaLabel="High-risk student projects">
                            <TableHead>
                                <TableRow>
                                    <TableHeader>Project Title</TableHeader>
                                    <TableHeader>Student</TableHeader>
                                    <TableHeader>Risk Score</TableHeader>
                                    <TableHeader>Delayed Milestones</TableHeader>
                                    <TableHeader>Overdue Tasks</TableHeader>
                                    <TableHeader>No Due Date</TableHeader>
                                    <TableHeader className="text-right">Action</TableHeader>
                                </TableRow>
                            </TableHead>
                            <TableBody>
                                {filtered.map((p) => (
                                    <TableRow key={p.projectId} className="text-sm sm:text-xs">
                                        <TableCell label="Project Title" className="font-semibold text-ink-primary max-w-xs break-words">
                                            {p.projectTitle}
                                        </TableCell>
                                        <TableCell label="Student" className="text-ink-secondary font-medium">
                                            {p.studentName}
                                        </TableCell>
                                        <TableCell label="Risk Score">
                                            <span className={`inline-flex items-center px-2 py-0.5 rounded-control text-xs font-bold border ${severityBadge(p.riskLevel)}`}>
                                                {p.overallRiskScore} ({p.riskLevel})
                                            </span>
                                        </TableCell>
                                        <TableCell label="Delayed Milestones">
                                            <span className={`font-bold tabular-nums ${p.delayedMilestonesCount > 0 ? 'text-danger-fg' : 'text-ink-muted-text'}`}>
                                                {p.delayedMilestonesCount}
                                            </span>
                                        </TableCell>
                                        <TableCell label="Overdue Tasks">
                                            <span className={`font-bold tabular-nums ${p.overdueTasksCount > 0 ? 'text-warning-fg' : 'text-ink-muted-text'}`}>
                                                {p.overdueTasksCount}
                                            </span>
                                        </TableCell>
                                        <TableCell label="No Due Date" className="text-ink-secondary">
                                            {(p.noDueDateMilestonesCount || 0) + (p.noDueDateTasksCount || 0) > 0
                                                ? `${p.noDueDateMilestonesCount || 0} MS / ${p.noDueDateTasksCount || 0} Task (no due date)`
                                                : '0'}
                                        </TableCell>
                                        <TableCell label="Action" className="text-right">
                                            <Link
                                                to={`/risks/${p.projectId}`}
                                                className="inline-flex items-center gap-1 min-h-[44px] sm:min-h-[36px] px-3 py-1.5 bg-accent-soft hover:bg-primary/15 text-primary text-xs font-semibold rounded-control transition-colors"
                                            >
                                                <span>Inspect</span>
                                                <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                            </Link>
                                        </TableCell>
                                    </TableRow>
                                ))}
                            </TableBody>
                        </Table>
                    </div>
                    );
                })()}
            </Card>
        </div>
    );
};

export default AdminRiskOverview;

