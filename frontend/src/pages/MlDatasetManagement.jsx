import React, { useState, useEffect, useCallback } from 'react';
import mlDatasetService from '../services/mlDatasetService';

// ─── Helpers ─────────────────────────────────────────────────────────────────

const complexityBadge = (comp) => {
    switch (comp?.toUpperCase()) {
        case 'HARD':
        case 'ADVANCED':
            return 'bg-purple-100 text-purple-700 border-purple-200';
        case 'MEDIUM':
        case 'INTERMEDIATE':
            return 'bg-blue-100 text-blue-700 border-blue-200';
        case 'EASY':
        case 'BEGINNER':
            return 'bg-emerald-100 text-emerald-700 border-emerald-200';
        default:
            return 'bg-gray-100 text-gray-700 border-gray-200';
    }
};

const outcomeBadge = (outcome) => {
    switch (outcome?.toUpperCase()) {
        case 'FEASIBLE':
            return 'bg-emerald-100 text-emerald-800 border-emerald-300 font-bold';
        case 'NOT_FEASIBLE':
            return 'bg-rose-100 text-rose-800 border-rose-300 font-bold';
        case 'PENDING_OUTCOME':
        default:
            return 'bg-amber-100 text-amber-800 border-amber-300 font-medium';
    }
};

const valStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'VALIDATED':
            return 'bg-emerald-50 text-emerald-700 border-emerald-200';
        case 'SUBMITTED_FOR_VERIFICATION':
            return 'bg-blue-50 text-blue-700 border-blue-200';
        case 'REJECTED':
            return 'bg-red-50 text-red-700 border-red-200';
        case 'INCOMPLETE':
            return 'bg-orange-50 text-orange-700 border-orange-200';
        case 'PENDING':
        default:
            return 'bg-slate-50 text-slate-700 border-slate-200';
    }
};

// ─── Stat Card ───────────────────────────────────────────────────────────────

const StatCard = ({ title, value, sub, icon, bgGradient = 'from-slate-50 to-white' }) => (
    <div className={`p-5 rounded-2xl border border-gray-100 bg-gradient-to-br ${bgGradient} shadow-sm transition-all hover:shadow-md`}>
        <div className="flex items-center justify-between">
            <span className="text-2xl">{icon}</span>
            <span className="text-2xl font-black text-slate-800">{value ?? 0}</span>
        </div>
        <p className="mt-2 text-sm font-semibold text-slate-700">{title}</p>
        {sub && <p className="text-xs text-slate-400 mt-0.5">{sub}</p>}
    </div>
);

// ─── Phase 12 Outcome Verification Modal ──────────────────────────────────────

const VerifySubmissionModal = ({ record, onClose, onVerified }) => {
    const [assistance, setAssistance] = useState(null);
    const [loadingAssistance, setLoadingAssistance] = useState(true);
    const [decision, setDecision] = useState('APPROVE'); // 'APPROVE' | 'REJECT'
    const [outcome, setOutcome] = useState('FEASIBLE');
    const [evidence, setEvidence] = useState('');
    const [rejectionReason, setRejectionReason] = useState('');
    const [notes, setNotes] = useState('');
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState('');

    useEffect(() => {
        if (!record) return;
        const fetchAssistance = async () => {
            setLoadingAssistance(true);
            try {
                const res = await mlDatasetService.getEvaluationAssistance(record.id);
                setAssistance(res.data);
                if (res.data?.suggestedOutcome) {
                    setOutcome(res.data.suggestedOutcome);
                }
                if (res.data?.evidence) {
                    setEvidence(res.data.evidence);
                }
            } catch (err) {
                console.error('Failed to load evaluation assistance:', err);
            } finally {
                setLoadingAssistance(false);
            }
        };
        fetchAssistance();
    }, [record]);

    if (!record) return null;

    const handleSubmit = async (e) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError('');

        if (decision === 'APPROVE') {
            if (!evidence || evidence.trim().length < 10) {
                setError('Verification evaluation evidence is required (at least 10 characters).');
                setIsSubmitting(false);
                return;
            }
        } else {
            if (!rejectionReason || rejectionReason.trim().length < 5) {
                setError('Rejection reason is required (at least 5 characters) explaining what is missing or unsatisfactory.');
                setIsSubmitting(false);
                return;
            }
        }

        try {
            const payload = {
                approved: decision === 'APPROVE',
                outcome: decision === 'APPROVE' ? outcome : null,
                rejectionReason: decision === 'REJECT' ? rejectionReason.trim() : null,
                labelEvidence: decision === 'APPROVE' ? evidence.trim() : (record.labelEvidence || 'Rejection audit trail'),
                verificationNotes: notes.trim(),
                allowCorrection: record.validationStatus === 'VALIDATED'
            };

            await mlDatasetService.verifyOutcome(record.id, payload);
            onVerified();
            onClose();
        } catch (err) {
            setError(err.response?.data?.message || 'Verification failed.');
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4">
            <div className="bg-white rounded-2xl max-w-2xl w-full p-6 sm:p-8 shadow-2xl border border-gray-100 animate-fadeIn space-y-6 max-h-[90vh] overflow-y-auto">
                <div className="flex items-start justify-between border-b pb-4">
                    <div>
                        <span className="text-xs font-bold uppercase tracking-wider text-indigo-600">Phase 12 Evaluator Verification</span>
                        <h3 className="text-xl font-bold text-slate-900 mt-0.5">
                            {record.projectTitle || `Project #${record.projectId}`}
                        </h3>
                        <p className="text-xs text-slate-500">Student: {record.studentName || `Profile #${record.studentProfileId}`} ({record.studentEmail || 'No email'})</p>
                    </div>
                    <button onClick={onClose} className="text-gray-400 hover:text-gray-600 text-lg">✕</button>
                </div>

                {error && (
                    <div className="p-3 bg-red-50 border border-red-200 rounded-xl text-xs text-red-700">
                        {error}
                    </div>
                )}

                {/* Submitted Deliverables Summary */}
                <div className="bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs space-y-2">
                    <span className="font-bold uppercase text-2xs text-slate-400 tracking-wider">Student Submission Data</span>
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-slate-700">
                        <div>
                            <span className="text-slate-400 block">Actual Effort:</span>
                            <span className="font-bold">{record.actualEffortHours ? `${record.actualEffortHours} hrs` : 'N/A'}</span>
                            <span className="text-2xs text-slate-400 block">({record.estimatedEffort}h est)</span>
                        </div>
                        <div>
                            <span className="text-slate-400 block">Requirements:</span>
                            <span className="font-bold">{record.requirementsAchieved ?? '-'} / {record.numberOfRequirements ?? '-'}</span>
                        </div>
                        <div>
                            <span className="text-slate-400 block">Features:</span>
                            <span className="font-bold">{record.featuresCompleted ?? '-'} / {record.numberOfFeatures ?? '-'}</span>
                        </div>
                        <div>
                            <span className="text-slate-400 block">Timeline Variance:</span>
                            <span className="font-bold">{record.timelineVarianceDays != null ? `${record.timelineVarianceDays} days` : '0 days'}</span>
                        </div>
                    </div>
                    {record.labelEvidence && (
                        <div className="pt-2 border-t border-slate-200">
                            <span className="text-slate-400 block">Submitted Evidence:</span>
                            <p className="text-slate-800 bg-white p-2 rounded-lg border border-slate-200 font-mono text-2xs mt-1">
                                {record.labelEvidence}
                            </p>
                        </div>
                    )}
                </div>

                {/* Objective Criteria Checklist */}
                {loadingAssistance ? (
                    <div className="p-4 text-center text-xs text-slate-400">Loading evaluation criteria...</div>
                ) : assistance && (
                    <div className="p-4 rounded-xl bg-indigo-50/70 border border-indigo-100 text-xs space-y-3">
                        <div className="flex items-center justify-between">
                            <span className="font-bold uppercase text-2xs text-indigo-900 tracking-wider">Objective Policy Assessment</span>
                            <span className={`px-2 py-0.5 rounded-full text-2xs font-extrabold ${
                                assistance.suggestedOutcome === 'FEASIBLE' ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'
                            }`}>
                                Suggested: {assistance.suggestedOutcome}
                            </span>
                        </div>

                        {assistance.criteriaChecklist && (
                            <ul className="space-y-1.5">
                                {assistance.criteriaChecklist.map((c, i) => (
                                    <li key={i} className="flex items-center justify-between text-2xs">
                                        <span className="text-slate-700">{c.criterion}</span>
                                        <span className={`font-bold ${c.passed ? 'text-emerald-600' : 'text-rose-600'}`}>
                                            {c.passed ? '✓ PASS' : '✕ FAIL'} ({c.detail})
                                        </span>
                                    </li>
                                ))}
                            </ul>
                        )}

                        {assistance.policyRationale && (
                            <p className="text-2xs text-slate-600 italic pt-1 border-t border-indigo-100">
                                Rationale: {assistance.policyRationale}
                            </p>
                        )}
                    </div>
                )}

                {/* Evaluator Decision Form */}
                <form onSubmit={handleSubmit} className="space-y-4 border-t pt-4">
                    <div>
                        <label className="block text-xs font-bold uppercase text-slate-700 mb-1.5">Verification Decision *</label>
                        <div className="grid grid-cols-2 gap-3">
                            <button
                                type="button"
                                onClick={() => setDecision('APPROVE')}
                                className={`py-2.5 px-4 rounded-xl border text-xs font-bold transition-all ${
                                    decision === 'APPROVE'
                                        ? 'bg-emerald-600 text-white border-emerald-600 shadow-md shadow-emerald-200'
                                        : 'bg-white text-emerald-800 border-emerald-200 hover:bg-emerald-50'
                                }`}
                            >
                                ✓ VALIDATE OUTCOME
                            </button>
                            <button
                                type="button"
                                onClick={() => setDecision('REJECT')}
                                className={`py-2.5 px-4 rounded-xl border text-xs font-bold transition-all ${
                                    decision === 'REJECT'
                                        ? 'bg-rose-600 text-white border-rose-600 shadow-md shadow-rose-200'
                                        : 'bg-white text-rose-800 border-rose-200 hover:bg-rose-50'
                                }`}
                            >
                                ✕ REJECT SUBMISSION
                            </button>
                        </div>
                    </div>

                    {decision === 'APPROVE' ? (
                        <>
                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Approved Outcome Class *</label>
                                <div className="grid grid-cols-2 gap-3">
                                    <button
                                        type="button"
                                        onClick={() => setOutcome('FEASIBLE')}
                                        className={`py-2 px-3 rounded-lg border text-xs font-bold ${
                                            outcome === 'FEASIBLE'
                                                ? 'bg-emerald-100 text-emerald-900 border-emerald-500'
                                                : 'bg-white text-slate-700 border-gray-200'
                                        }`}
                                    >
                                        FEASIBLE (Completed Successfully)
                                    </button>
                                    <button
                                        type="button"
                                        onClick={() => setOutcome('NOT_FEASIBLE')}
                                        className={`py-2 px-3 rounded-lg border text-xs font-bold ${
                                            outcome === 'NOT_FEASIBLE'
                                                ? 'bg-rose-100 text-rose-900 border-rose-500'
                                                : 'bg-white text-slate-700 border-gray-200'
                                        }`}
                                    >
                                        NOT_FEASIBLE (Critical Failure / Incomplete)
                                    </button>
                                </div>
                            </div>
                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Verification Evidence * (min 10 chars)</label>
                                <textarea
                                    rows={2}
                                    value={evidence}
                                    onChange={(e) => setEvidence(e.target.value)}
                                    placeholder="Auditor notes confirming verified deliverables..."
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                    required
                                />
                            </div>
                        </>
                    ) : (
                        <div>
                            <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Rejection Reason * (min 5 chars)</label>
                            <textarea
                                rows={2}
                                value={rejectionReason}
                                onChange={(e) => setRejectionReason(e.target.value)}
                                placeholder="Explain why deliverables or evidence are insufficient for validation..."
                                className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                required
                            />
                        </div>
                    )}

                    <div>
                        <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Additional Evaluator Notes</label>
                        <input
                            type="text"
                            value={notes}
                            onChange={(e) => setNotes(e.target.value)}
                            placeholder="Optional notes for record archive..."
                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                        />
                    </div>

                    <div className="flex items-center justify-end gap-3 pt-3 border-t">
                        <button
                            type="button"
                            onClick={onClose}
                            className="px-4 py-2 rounded-xl text-xs font-medium text-slate-600 hover:bg-slate-100"
                        >
                            Cancel
                        </button>
                        <button
                            type="submit"
                            disabled={isSubmitting}
                            className="px-5 py-2.5 rounded-xl text-xs font-bold bg-indigo-600 text-white hover:bg-indigo-700 shadow-md shadow-indigo-200 disabled:opacity-50"
                        >
                            {isSubmitting ? 'Saving Decision...' : 'Confirm Verification'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

// ─── Main Component ───────────────────────────────────────────────────────────

const MlDatasetManagement = () => {
    const [mainTab, setMainTab] = useState('records'); // 'records' | 'verification_queue' | 'governance'

    const [stats, setStats] = useState(null);
    const [records, setRecords] = useState([]);
    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(1);
    const [filterOutcome, setFilterOutcome] = useState('ALL');
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');
    const [actionMessage, setActionMessage] = useState('');

    const [prepSummary, setPrepSummary] = useState(null);
    const [isPreparing, setIsPreparing] = useState(false);
    const [splitReport, setSplitReport] = useState(null);
    const [isDownloading, setIsDownloading] = useState(false);
    const [isRunningPipeline, setIsRunningPipeline] = useState(false);

    // Phase 12 Verification Queue & Governance state
    const [pendingVerifications, setPendingVerifications] = useState([]);
    const [verificationsLoading, setVerificationsLoading] = useState(false);
    const [verifyRecord, setVerifyRecord] = useState(null);
    const [governance, setGovernance] = useState(null);
    const [govLoading, setGovLoading] = useState(false);

    const loadData = useCallback(async () => {
        setIsLoading(true);
        setError('');
        try {
            const [statsRes, recordsRes, splitRes] = await Promise.all([
                mlDatasetService.getStatistics(),
                mlDatasetService.getRecords(page, 15, filterOutcome),
                mlDatasetService.getSplitReport()
            ]);
            setStats(statsRes.data);
            setRecords(recordsRes.data.content || []);
            setTotalPages(recordsRes.data.totalPages || 1);
            setSplitReport(splitRes.data);
        } catch (err) {
            console.error('Failed to load ML dataset data:', err);
            setError(err.response?.data?.message || 'Failed to load dataset records.');
        } finally {
            setIsLoading(false);
        }
    }, [page, filterOutcome]);

    const loadVerificationQueue = useCallback(async () => {
        setVerificationsLoading(true);
        try {
            const res = await mlDatasetService.getPendingVerifications(0, 50);
            setPendingVerifications(res.data?.content || []);
        } catch (err) {
            console.error('Failed to load pending verifications:', err);
        } finally {
            setVerificationsLoading(false);
        }
    }, []);

    const loadGovernance = useCallback(async () => {
        setGovLoading(true);
        try {
            const res = await mlDatasetService.getDatasetGovernance();
            setGovernance(res.data);
        } catch (err) {
            console.error('Failed to load dataset governance:', err);
        } finally {
            setGovLoading(false);
        }
    }, []);

    useEffect(() => {
        loadData();
    }, [loadData]);

    useEffect(() => {
        if (mainTab === 'verification_queue') {
            loadVerificationQueue();
        } else if (mainTab === 'governance') {
            loadGovernance();
        }
    }, [mainTab, loadVerificationQueue, loadGovernance]);

    const handlePrepare = async () => {
        setIsPreparing(true);
        setActionMessage('');
        try {
            const res = await mlDatasetService.prepareDataset();
            setPrepSummary(res.data);
            setActionMessage(`Preparation complete: ${res.data.eligibleRecords} training-ready, ${res.data.excludedRecords} excluded.`);
            await loadData();
        } catch (err) {
            console.error('Dataset preparation failed:', err);
            setError('Dataset preparation failed: ' + (err.response?.data?.message || err.message));
        } finally {
            setIsPreparing(false);
        }
    };

    const handleDownloadCsv = async () => {
        setIsDownloading(true);
        try {
            await mlDatasetService.downloadCleanedCsv();
            setActionMessage('Cleaned training-ready CSV downloaded successfully.');
        } catch (err) {
            console.error('Failed to download CSV:', err);
            setError('Failed to download CSV: ' + (err.response?.data?.message || err.message));
        } finally {
            setIsDownloading(false);
        }
    };

    const handleTriggerPipeline = async () => {
        setIsRunningPipeline(true);
        setError('');
        try {
            const res = await mlDatasetService.triggerPipeline();
            const data = res.data;
            if (data.databasePreparationSummary) {
                setPrepSummary(data.databasePreparationSummary);
            }
            if (data.mlServicePipeline?.split_report) {
                setSplitReport(data.mlServicePipeline.split_report);
            }
            setActionMessage(`ML Service pipeline executed successfully: ${data.trainingReadyRecordsCount} training-ready records synchronized.`);
            await loadData();
        } catch (err) {
            console.error('ML pipeline execution failed:', err);
            setError('ML pipeline execution failed: ' + (err.response?.data?.message || err.message));
        } finally {
            setIsRunningPipeline(false);
        }
    };

    return (
        <div className="space-y-8 animate-fadeIn pb-16">
            {/* Header */}
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 border-b border-gray-200 pb-5">
                <div>
                    <div className="flex items-center gap-2">
                        <span className="text-2xl">📊</span>
                        <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
                            ML Dataset & Governance
                        </h1>
                        <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-100 text-indigo-700">
                            Phases 9 & 12
                        </span>
                    </div>
                    <p className="mt-1 text-sm text-slate-500">
                        Authentic 10-feature project outcome collection, objective verification queue, and training readiness monitoring.
                    </p>
                </div>

                <div className="flex items-center gap-2 flex-wrap">
                    <button
                        onClick={handlePrepare}
                        disabled={isPreparing}
                        className="px-4 py-2 rounded-xl text-xs font-bold bg-indigo-600 text-white hover:bg-indigo-700 shadow-sm shadow-indigo-200 transition-all flex items-center gap-1.5 disabled:opacity-50"
                    >
                        <span>⚙️</span>
                        <span>{isPreparing ? 'Validating...' : 'Validate Dataset'}</span>
                    </button>
                    <button
                        onClick={handleTriggerPipeline}
                        disabled={isRunningPipeline}
                        className="px-4 py-2 rounded-xl text-xs font-bold bg-purple-600 text-white hover:bg-purple-700 shadow-sm shadow-purple-200 transition-all flex items-center gap-1.5 disabled:opacity-50"
                    >
                        <span>🔄</span>
                        <span>{isRunningPipeline ? 'Syncing...' : 'Run ML Pipeline'}</span>
                    </button>
                    <button
                        onClick={handleDownloadCsv}
                        disabled={isDownloading}
                        className="px-4 py-2 rounded-xl text-xs font-bold bg-emerald-600 text-white hover:bg-emerald-700 shadow-sm shadow-emerald-200 transition-all flex items-center gap-1.5 disabled:opacity-50"
                    >
                        <span>📥</span>
                        <span>{isDownloading ? 'Exporting...' : 'Export CSV'}</span>
                    </button>
                </div>
            </div>

            {/* Main Tabs */}
            <div className="flex border-b border-gray-200 gap-2 overflow-x-auto">
                <button
                    onClick={() => setMainTab('records')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        mainTab === 'records'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>📋</span> All Dataset Records ({stats?.totalRecords ?? 0})
                </button>
                <button
                    onClick={() => setMainTab('verification_queue')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        mainTab === 'verification_queue'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>🛡️</span> Verification Queue ({pendingVerifications.length})
                </button>
                <button
                    onClick={() => setMainTab('governance')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        mainTab === 'governance'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>⚖️</span> Quality Governance & Readiness
                </button>
            </div>

            {/* Action Feedback Messages */}
            {actionMessage && (
                <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-medium flex items-center justify-between">
                    <span>✓ {actionMessage}</span>
                    <button onClick={() => setActionMessage('')} className="text-emerald-600 font-bold">✕</button>
                </div>
            )}
            {error && (
                <div className="p-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-medium flex items-center justify-between">
                    <span>⚠️ {error}</span>
                    <button onClick={() => setError('')} className="text-red-600 font-bold">✕</button>
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 1: ALL DATASET RECORDS (10 Features Table)                    */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'records' && (
                <div className="space-y-6">
                    {/* KPI Cards */}
                    <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
                        <StatCard title="Total Records" value={stats?.totalRecords} icon="📦" />
                        <StatCard title="Complete" value={stats?.completeRecords} icon="✅" />
                        <StatCard title="Pending Outcome" value={stats?.pendingOutcomeRecords} icon="⏳" />
                        <StatCard title="Verified Feasible" value={stats?.verifiedFeasibleRecords} icon="🎯" />
                        <StatCard title="Verified Not-Feas." value={stats?.verifiedNotFeasibleRecords} icon="🛑" />
                        <StatCard title="Training Ready" value={stats?.trainingReadyRecords} icon="🚀" />
                    </div>

                    {/* Table View */}
                    <div className="bg-white rounded-2xl border border-gray-200 shadow-sm overflow-hidden">
                        <div className="p-4 sm:p-5 border-b border-gray-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-slate-50/50">
                            <div>
                                <h2 className="text-base font-bold text-slate-900">Dataset Records (10 Features + Outcome)</h2>
                                <p className="text-xs text-slate-500">Each record models one student-project pairing for feasibility prediction.</p>
                            </div>

                            <div className="flex items-center gap-2">
                                <label className="text-xs font-medium text-slate-500">Filter Outcome:</label>
                                <select
                                    value={filterOutcome}
                                    onChange={(e) => {
                                        setFilterOutcome(e.target.value);
                                        setPage(0);
                                    }}
                                    className="text-xs rounded-xl border border-gray-300 py-1.5 px-3 bg-white font-medium text-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500"
                                >
                                    <option value="ALL">All Records</option>
                                    <option value="PENDING_OUTCOME">Pending Outcome</option>
                                    <option value="FEASIBLE">Feasible</option>
                                    <option value="NOT_FEASIBLE">Not Feasible</option>
                                </select>
                            </div>
                        </div>

                        {isLoading ? (
                            <div className="p-12 text-center text-slate-400 text-xs">
                                <span className="inline-block animate-spin text-lg mb-2">↻</span>
                                <p>Loading dataset snapshots from ProjectGuard...</p>
                            </div>
                        ) : records.length === 0 ? (
                            <div className="p-12 text-center text-slate-500">
                                <span className="text-4xl block mb-2">📋</span>
                                <h3 className="text-sm font-bold text-slate-800">No Dataset Records Found</h3>
                                <p className="text-xs text-slate-400 mt-1 max-w-md mx-auto">
                                    Snapshots are automatically captured when students generate AI ideas or register recommended projects.
                                </p>
                            </div>
                        ) : (
                            <div className="overflow-x-auto">
                                <table className="w-full text-left text-xs text-slate-600">
                                    <thead className="bg-slate-100 text-slate-700 text-[11px] font-bold uppercase tracking-wide border-b border-gray-200">
                                        <tr>
                                            <th className="py-3 px-3">ID / Ref</th>
                                            <th className="py-3 px-3">Project Title</th>
                                            <th className="py-3 px-2">Skill Level</th>
                                            <th className="py-3 px-2">Skill Gap</th>
                                            <th className="py-3 px-2">Complexity</th>
                                            <th className="py-3 px-2">Team</th>
                                            <th className="py-3 px-2">Avail Hrs/Wk</th>
                                            <th className="py-3 px-2">Tech Fam.</th>
                                            <th className="py-3 px-2">Reqs/Feats</th>
                                            <th className="py-3 px-2">Prev Exp</th>
                                            <th className="py-3 px-2">Effort (hrs)</th>
                                            <th className="py-3 px-3">Outcome</th>
                                            <th className="py-3 px-3">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody className="divide-y divide-gray-100">
                                        {records.map((r) => (
                                            <tr key={r.id} className="hover:bg-slate-50/80 transition-colors">
                                                <td className="py-3 px-3 font-semibold text-slate-800">
                                                    #{r.id}
                                                    <span className="block text-[10px] text-slate-400">S:{r.studentProfileId || 'N/A'}</span>
                                                </td>
                                                <td className="py-3 px-3 max-w-[180px] truncate" title={r.projectTitle}>
                                                    <span className="font-semibold text-slate-900 block truncate">{r.projectTitle || `Project #${r.projectId}`}</span>
                                                    <span className="text-[10px] text-slate-400">{r.dataSource || 'COLLECTION'}</span>
                                                </td>
                                                <td className="py-3 px-2 font-mono">{r.studentSkillLevel != null ? r.studentSkillLevel.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2 font-mono">{r.skillGap != null ? r.skillGap.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2">
                                                    <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${complexityBadge(r.projectComplexity)}`}>
                                                        {r.projectComplexity}
                                                    </span>
                                                </td>
                                                <td className="py-3 px-2 font-mono">{r.teamSize ?? '—'}</td>
                                                <td className="py-3 px-2 font-mono">{r.availableHoursPerWeek != null ? `${r.availableHoursPerWeek}h` : '—'}</td>
                                                <td className="py-3 px-2 font-mono">{r.technologyFamiliarity != null ? r.technologyFamiliarity.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2 font-mono">{r.numberOfRequirements ?? '—'}/{r.numberOfFeatures ?? '—'}</td>
                                                <td className="py-3 px-2 font-mono">{r.previousExperience != null ? `${r.previousExperience}y` : '—'}</td>
                                                <td className="py-3 px-2 font-mono font-bold text-slate-800">{r.estimatedEffort != null ? `${r.estimatedEffort}h` : '—'}</td>
                                                <td className="py-3 px-3">
                                                    <span className={`px-2 py-0.5 rounded-full text-[10px] border ${outcomeBadge(r.actualOutcome || r.outcomeStatus)}`}>
                                                        {r.actualOutcome || r.outcomeStatus}
                                                    </span>
                                                    <span className={`block mt-1 text-[9px] px-1.5 py-0.2 rounded border w-fit ${valStatusBadge(r.validationStatus)}`}>
                                                        {r.validationStatus}
                                                    </span>
                                                </td>
                                                <td className="py-3 px-3">
                                                    <button
                                                        onClick={() => setVerifyRecord(r)}
                                                        className="px-2.5 py-1 rounded-lg text-[11px] font-bold bg-indigo-50 text-indigo-700 border border-indigo-200 hover:bg-indigo-100 transition-colors"
                                                    >
                                                        Evaluate
                                                    </button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}

                        {/* Pagination */}
                        {totalPages > 1 && (
                            <div className="p-4 border-t border-gray-100 flex items-center justify-between text-xs text-slate-500 bg-slate-50/40">
                                <span>Page {page + 1} of {totalPages}</span>
                                <div className="flex gap-2">
                                    <button
                                        disabled={page === 0}
                                        onClick={() => setPage((p) => Math.max(0, p - 1))}
                                        className="px-3 py-1.5 rounded-lg border border-gray-200 bg-white text-slate-700 disabled:opacity-40"
                                    >
                                        Previous
                                    </button>
                                    <button
                                        disabled={page + 1 >= totalPages}
                                        onClick={() => setPage((p) => p + 1)}
                                        className="px-3 py-1.5 rounded-lg border border-gray-200 bg-white text-slate-700 disabled:opacity-40"
                                    >
                                        Next
                                    </button>
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 2: OUTCOME VERIFICATION QUEUE (Phase 12 Workflow)             */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'verification_queue' && (
                <div className="bg-white rounded-2xl border border-gray-200 shadow-sm p-6 space-y-6">
                    <div className="flex items-center justify-between">
                        <div>
                            <h2 className="text-lg font-bold text-slate-900">Submitted Outcomes Verification Queue</h2>
                            <p className="text-xs text-slate-500 mt-0.5">
                                Post-execution project outcomes submitted by students awaiting evaluator audit and validation.
                            </p>
                        </div>
                        <button
                            onClick={loadVerificationQueue}
                            className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-bold"
                        >
                            🔄 Refresh Queue
                        </button>
                    </div>

                    {verificationsLoading ? (
                        <div className="p-8 text-center text-xs text-slate-400">Loading pending verification queue...</div>
                    ) : pendingVerifications.length === 0 ? (
                        <div className="p-12 text-center text-slate-400 space-y-2">
                            <span className="text-3xl">🛡️</span>
                            <p className="text-sm font-semibold text-slate-700">Verification Queue is Empty</p>
                            <p className="text-xs max-w-sm mx-auto">
                                No submitted outcomes currently awaiting evaluation. When students complete projects and submit their deliverables, they appear here.
                            </p>
                        </div>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full text-left text-xs">
                                <thead className="bg-slate-50 text-slate-500 text-2xs font-bold uppercase tracking-wider border-b">
                                    <tr>
                                        <th className="py-3 px-3">Project Title</th>
                                        <th className="py-3 px-3">Student</th>
                                        <th className="py-3 px-3">Effort (Act / Est)</th>
                                        <th className="py-3 px-3">Requirements</th>
                                        <th className="py-3 px-3">Status</th>
                                        <th className="py-3 px-3">Evidence Preview</th>
                                        <th className="py-3 px-3">Action</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-gray-100">
                                    {pendingVerifications.map((item) => (
                                        <tr key={item.id} className="hover:bg-slate-50/50">
                                            <td className="py-3 px-3 font-bold text-slate-800">
                                                {item.projectTitle || `Project #${item.projectId}`}
                                            </td>
                                            <td className="py-3 px-3 text-slate-600">
                                                {item.studentName || `ID ${item.studentProfileId}`}
                                            </td>
                                            <td className="py-3 px-3 text-slate-600 font-mono">
                                                {item.actualEffortHours ? `${item.actualEffortHours}h` : '-'} / {item.estimatedEffort ? `${item.estimatedEffort}h` : '-'}
                                            </td>
                                            <td className="py-3 px-3 text-slate-600">
                                                {item.requirementsAchieved ?? '-'} / {item.numberOfRequirements ?? '-'}
                                            </td>
                                            <td className="py-3 px-3">
                                                <span className="px-2 py-0.5 rounded-full text-2xs font-bold bg-blue-100 text-blue-800">
                                                    {item.finalCompletionStatus || item.validationStatus}
                                                </span>
                                            </td>
                                            <td className="py-3 px-3 max-w-xs truncate text-slate-500" title={item.labelEvidence}>
                                                {item.labelEvidence || 'No evidence text'}
                                            </td>
                                            <td className="py-3 px-3">
                                                <button
                                                    onClick={() => setVerifyRecord(item)}
                                                    className="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold shadow-sm shadow-indigo-200 transition"
                                                >
                                                    Audit & Verify
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 3: DATASET GOVERNANCE & TRAINING READINESS (Phase 12)          */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'governance' && (
                <div className="space-y-6">
                    {govLoading ? (
                        <div className="p-12 text-center text-xs text-slate-400">Loading dataset governance metrics...</div>
                    ) : governance ? (
                        <>
                            {/* Training Readiness Gate Card */}
                            <div className={`p-6 rounded-2xl border ${
                                governance.trainingEligible ? 'bg-emerald-50/80 border-emerald-200' : 'bg-amber-50/80 border-amber-200'
                            }`}>
                                <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
                                    <div>
                                        <div className="flex items-center gap-2">
                                            <span className="text-xs font-bold uppercase tracking-wider text-slate-600">Training Readiness Gate</span>
                                            <span className={`px-2.5 py-0.5 rounded-full text-xs font-black ${
                                                governance.trainingEligible ? 'bg-emerald-200 text-emerald-900' : 'bg-amber-200 text-amber-900'
                                            }`}>
                                                {governance.trainingEligible ? '✅ ELIGIBLE FOR TRAINING' : '🔒 TRAINING BLOCKED'}
                                            </span>
                                        </div>
                                        <p className="text-xs text-slate-700 mt-1 max-w-2xl leading-relaxed">
                                            {governance.readinessMessage}
                                        </p>
                                    </div>
                                    <div className="text-right bg-white p-3 rounded-xl border border-gray-100 shadow-sm min-w-[140px]">
                                        <span className="text-2xs uppercase text-slate-400 font-bold">Validated Records</span>
                                        <div className="text-2xl font-black text-slate-900">
                                            {governance.validatedRecords} / {governance.requiredValidatedCount}
                                        </div>
                                    </div>
                                </div>

                                {governance.missingReadinessRequirements?.length > 0 && (
                                    <div className="mt-4 pt-3 border-t border-amber-200/80">
                                        <span className="text-2xs font-bold uppercase text-amber-900">Unmet Readiness Criteria:</span>
                                        <ul className="mt-1 space-y-1 text-xs text-amber-900">
                                            {governance.missingReadinessRequirements.map((r, i) => (
                                                <li key={i}>• {r}</li>
                                            ))}
                                        </ul>
                                    </div>
                                )}
                            </div>

                            {/* Database Provenance KPI Grid */}
                            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                                <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm text-center">
                                    <span className="text-2xs font-bold text-slate-400 uppercase">Total Records</span>
                                    <div className="text-xl font-black text-slate-900 mt-1">{governance.totalRecords}</div>
                                </div>
                                <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm text-center">
                                    <span className="text-2xs font-bold text-slate-400 uppercase">Pending Review</span>
                                    <div className="text-xl font-black text-amber-600 mt-1">{governance.submittedRecords}</div>
                                </div>
                                <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm text-center">
                                    <span className="text-2xs font-bold text-slate-400 uppercase">Validated Records</span>
                                    <div className="text-xl font-black text-emerald-600 mt-1">{governance.validatedRecords}</div>
                                </div>
                                <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm text-center">
                                    <span className="text-2xs font-bold text-slate-400 uppercase">Rejected Records</span>
                                    <div className="text-xl font-black text-rose-600 mt-1">{governance.rejectedRecords}</div>
                                </div>
                                <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm text-center">
                                    <span className="text-2xs font-bold text-slate-400 uppercase">Class Balance Ratio</span>
                                    <div className="text-xl font-black text-indigo-600 mt-1">{governance.classImbalanceRatio}</div>
                                </div>
                            </div>

                            {/* Distribution Breakdowns */}
                            <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-slate-700">Distribution by Branch</h4>
                                    {governance.branchDistribution && Object.keys(governance.branchDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.branchDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-slate-600">
                                                    <span>{k}</span>
                                                    <span className="font-bold">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-slate-400 italic">No branch data recorded.</p>
                                    )}
                                </div>

                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-slate-700">Distribution by Complexity</h4>
                                    {governance.complexityDistribution && Object.keys(governance.complexityDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.complexityDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-slate-600">
                                                    <span>{k}</span>
                                                    <span className="font-bold">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-slate-400 italic">No complexity data recorded.</p>
                                    )}
                                </div>

                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-slate-700">Distribution by Domain</h4>
                                    {governance.domainDistribution && Object.keys(governance.domainDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.domainDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-slate-600">
                                                    <span>{k}</span>
                                                    <span className="font-bold">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-slate-400 italic">No domain data recorded.</p>
                                    )}
                                </div>
                            </div>
                        </>
                    ) : (
                        <div className="p-8 text-center text-xs text-slate-400">Governance data unavailable.</div>
                    )}
                </div>
            )}

            {/* Verification Modal */}
            {verifyRecord && (
                <VerifySubmissionModal
                    record={verifyRecord}
                    onClose={() => setVerifyRecord(null)}
                    onVerified={() => {
                        loadData();
                        loadVerificationQueue();
                        loadGovernance();
                    }}
                />
            )}
        </div>
    );
};

export default MlDatasetManagement;
