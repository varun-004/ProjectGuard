import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import projectRiskService from '../services/projectRiskService';

const severityBadge = (severity) => {
    switch (severity?.toUpperCase()) {
        case 'CRITICAL': return 'bg-red-100 text-red-800 border-red-200';
        case 'HIGH': return 'bg-orange-100 text-orange-800 border-orange-200';
        case 'MEDIUM': return 'bg-amber-100 text-amber-800 border-amber-200';
        default: return 'bg-emerald-100 text-emerald-800 border-emerald-200';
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
    const [overview, setOverview] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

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
            <div className="flex items-center justify-center min-h-[400px]">
                <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-600" />
            </div>
        );
    }

    return (
        <div className="space-y-8">
            {/* Header */}
            <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div>
                    <div className="flex items-center gap-2">
                        <span className="text-2xl">🔐</span>
                        <h1 className="text-2xl font-bold text-gray-900">System Risk Analysis & Governance</h1>
                    </div>
                    <p className="text-sm text-gray-500 mt-1">
                        Institution-wide oversight of student project execution risks, schedule delays, and early warning indicators.
                    </p>
                </div>

                <button
                    onClick={loadOverview}
                    className="px-4 py-2 bg-indigo-600 text-white text-xs font-semibold rounded-lg hover:bg-indigo-700 transition-colors shadow-sm"
                >
                    ↻ Refresh Risk State
                </button>
            </div>

            {error && (
                <div className="p-4 bg-red-50 border border-red-200 text-red-700 rounded-xl text-sm">
                    {error}
                </div>
            )}

            {/* High-Level Stat Cards */}
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <div className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm">
                    <span className="text-3xs uppercase tracking-wider text-gray-400 font-bold block">Projects Tracked</span>
                    <span className="text-3xl font-black text-gray-900 mt-1 block">{overview?.totalProjectsTracked || 0}</span>
                    <span className="text-2xs text-gray-500 block mt-1">Active student projects</span>
                </div>

                <div className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm">
                    <span className="text-3xs uppercase tracking-wider text-gray-400 font-bold block">Active Risks</span>
                    <span className={`text-3xl font-black mt-1 block ${overview?.totalActiveRisks > 0 ? 'text-orange-600' : 'text-gray-900'}`}>
                        {overview?.totalActiveRisks || 0}
                    </span>
                    <span className="text-2xs text-gray-500 block mt-1">Across 5 risk dimensions</span>
                </div>

                <div className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm">
                    <span className="text-3xs uppercase tracking-wider text-gray-400 font-bold block">Critical Warnings</span>
                    <span className={`text-3xl font-black mt-1 block ${overview?.totalCriticalWarnings > 0 ? 'text-red-600' : 'text-gray-900'}`}>
                        {overview?.totalCriticalWarnings || 0}
                    </span>
                    <span className="text-2xs text-gray-500 block mt-1">Unresolved imminent hazards</span>
                </div>

                <div className="bg-white rounded-2xl border border-gray-100 p-5 shadow-sm">
                    <span className="text-3xs uppercase tracking-wider text-gray-400 font-bold block">Delayed Milestones</span>
                    <span className={`text-3xl font-black mt-1 block ${overview?.totalDelayedMilestones > 0 ? 'text-red-600' : 'text-gray-900'}`}>
                        {overview?.totalDelayedMilestones || 0}
                    </span>
                    <span className="text-2xs text-gray-500 block mt-1">Past target deadline</span>
                </div>
            </div>

            {/* Category Breakdown & Severity Distribution */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                {/* By Category */}
                <div className="bg-white rounded-2xl border border-gray-100 p-6 shadow-sm space-y-4">
                    <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                        <span>📊</span> Active Risks by Category
                    </h3>
                    <div className="space-y-3">
                        {['SCHEDULE', 'TECHNICAL', 'RESOURCE', 'REQUIREMENT', 'QUALITY'].map((cat) => {
                            const count = overview?.risksByCategory?.[cat] || 0;
                            const pct = computeSeverityPercentage(count, overview?.totalActiveRisks || 0);
                            return (
                                <div key={cat} className="space-y-1">
                                    <div className="flex justify-between text-xs font-semibold text-gray-700">
                                        <span>{cat}</span>
                                        <span>{count} risk(s) ({pct}%)</span>
                                    </div>
                                    <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                                        <div
                                            className="h-full bg-indigo-600 rounded-full"
                                            style={{ width: `${pct}%` }}
                                        />
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                </div>

                {/* By Severity */}
                <div className="bg-white rounded-2xl border border-gray-100 p-6 shadow-sm space-y-4">
                    <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                        <span>🎯</span> Severity Distribution
                    </h3>
                    <div className="grid grid-cols-2 gap-3 pt-2">
                        <div className="p-4 bg-red-50 border border-red-100 rounded-xl text-center">
                            <span className="text-2xs font-bold text-red-800 uppercase tracking-wider block">CRITICAL</span>
                            <span className="text-2xl font-black text-red-700 mt-1 block">
                                {overview?.risksBySeverity?.CRITICAL || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-orange-50 border border-orange-100 rounded-xl text-center">
                            <span className="text-2xs font-bold text-orange-800 uppercase tracking-wider block">HIGH</span>
                            <span className="text-2xl font-black text-orange-700 mt-1 block">
                                {overview?.risksBySeverity?.HIGH || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-amber-50 border border-amber-100 rounded-xl text-center">
                            <span className="text-2xs font-bold text-amber-800 uppercase tracking-wider block">MEDIUM</span>
                            <span className="text-2xl font-black text-amber-700 mt-1 block">
                                {overview?.risksBySeverity?.MEDIUM || 0}
                            </span>
                        </div>
                        <div className="p-4 bg-emerald-50 border border-emerald-100 rounded-xl text-center">
                            <span className="text-2xs font-bold text-emerald-800 uppercase tracking-wider block">LOW</span>
                            <span className="text-2xl font-black text-emerald-700 mt-1 block">
                                {overview?.risksBySeverity?.LOW || 0}
                            </span>
                        </div>
                    </div>
                </div>
            </div>

            {/* High-Risk Student Projects Summary Table */}
            <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
                <div className="p-6 border-b border-gray-100 flex items-center justify-between">
                    <div>
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>🚨</span> High-Risk Projects Requiring Intervention
                        </h3>
                        <p className="text-xs text-gray-500 mt-0.5">Projects with risk score ≥ 45.0 or delayed deliverables.</p>
                    </div>
                </div>

                {overview?.statusMessage && (
                    <div className="px-6 py-2.5 bg-slate-50 border-b border-gray-100 text-xs text-gray-600 flex items-center justify-between">
                        <span>{overview.statusMessage}</span>
                        {(overview.totalNoDueDateMilestones > 0 || overview.totalNoDueDateTasks > 0) && (
                            <span className="font-semibold text-amber-700">
                                {formatNoDueDateSummary(overview.totalNoDueDateMilestones, overview.totalNoDueDateTasks)}
                            </span>
                        )}
                    </div>
                )}

                {!overview?.highRiskProjects || overview.highRiskProjects.length === 0 ? (
                    <div className="p-12 text-center text-gray-400">
                        <span className="text-3xl">✅</span>
                        <p className="text-sm font-semibold text-gray-600 mt-2">Zero High-Risk Projects</p>
                        <p className="text-xs">{overview?.statusMessage || 'All monitored student projects are tracking within safe limits.'}</p>
                    </div>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="w-full text-left text-xs">
                            <thead className="bg-gray-50 text-3xs font-bold text-gray-400 uppercase border-b border-gray-100">
                                <tr>
                                    <th className="py-3 px-6">Project Title</th>
                                    <th className="py-3 px-6">Student</th>
                                    <th className="py-3 px-6">Risk Score</th>
                                    <th className="py-3 px-6">Delayed Milestones</th>
                                    <th className="py-3 px-6">Overdue Tasks</th>
                                    <th className="py-3 px-6">No Due Date</th>
                                    <th className="py-3 px-6 text-right">Action</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100">
                                {overview?.highRiskProjects?.map((p) => (
                                    <tr key={p.projectId} className="hover:bg-gray-50/80 transition-colors">
                                        <td className="py-3.5 px-6 font-semibold text-gray-900 max-w-xs truncate">
                                            {p.projectTitle}
                                        </td>
                                        <td className="py-3.5 px-6 text-gray-600 font-medium">
                                            {p.studentName}
                                        </td>
                                        <td className="py-3.5 px-6">
                                            <span className={`px-2 py-0.5 rounded text-3xs font-bold border ${severityBadge(p.riskLevel)}`}>
                                                {p.overallRiskScore} ({p.riskLevel})
                                            </span>
                                        </td>
                                        <td className="py-3.5 px-6">
                                            <span className={`font-bold ${p.delayedMilestonesCount > 0 ? 'text-red-600' : 'text-gray-500'}`}>
                                                {p.delayedMilestonesCount}
                                            </span>
                                        </td>
                                        <td className="py-3.5 px-6">
                                            <span className={`font-bold ${p.overdueTasksCount > 0 ? 'text-amber-600' : 'text-gray-500'}`}>
                                                {p.overdueTasksCount}
                                            </span>
                                        </td>
                                        <td className="py-3.5 px-6 text-gray-600">
                                            {(p.noDueDateMilestonesCount || 0) + (p.noDueDateTasksCount || 0) > 0
                                                ? `${p.noDueDateMilestonesCount || 0} MS / ${p.noDueDateTasksCount || 0} Task (no due date)`
                                                : '0'}
                                        </td>
                                        <td className="py-3.5 px-6 text-right">
                                            <Link
                                                to={`/risks/${p.projectId}`}
                                                className="px-3 py-1 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-2xs font-bold rounded-lg transition-colors inline-block"
                                            >
                                                Inspect ➔
                                            </Link>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </div>
    );
};

export default AdminRiskOverview;

