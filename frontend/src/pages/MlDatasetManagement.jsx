import React, { useState, useEffect, useCallback } from 'react';
import mlDatasetService from '../services/mlDatasetService';
import { Icon, Input, PageHeader, Button, Card, ChartWrapper, KpiCard, ErrorState, EmptyState, Skeleton } from '../components/ui';

// ─── Helpers ─────────────────────────────────────────────────────────────────

const complexityBadge = (comp) => {
    switch (comp?.toUpperCase()) {
        case 'HARD':
        case 'ADVANCED':
            return 'bg-violet-soft text-violet-text border-accent/30';
        case 'MEDIUM':
        case 'INTERMEDIATE':
            return 'bg-info-bg text-info-fg border-info/30';
        case 'EASY':
        case 'BEGINNER':
            return 'bg-success-bg text-success-fg border-success/30';
        default:
            return 'bg-surface-secondary text-ink-secondary border-border';
    }
};

const outcomeBadge = (outcome) => {
    switch (outcome?.toUpperCase()) {
        case 'FEASIBLE':
            return 'bg-success-bg text-success-fg border-success/30 font-bold';
        case 'NOT_FEASIBLE':
            return 'bg-danger-bg text-danger-fg border-danger/30 font-bold';
        case 'PENDING_OUTCOME':
        default:
            return 'bg-warning-bg text-warning-fg border-warning/30 font-medium';
    }
};

const valStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
        case 'VALIDATED':
            return 'bg-success-bg text-success-fg border-success/30';
        case 'SUBMITTED_FOR_VERIFICATION':
            return 'bg-info-bg text-info-fg border-info/30';
        case 'REJECTED':
            return 'bg-danger-bg text-danger-fg border-danger/30';
        case 'INCOMPLETE':
            return 'bg-warning-bg text-warning-fg border-warning/30';
        case 'PENDING':
        default:
            return 'bg-surface-secondary text-ink-secondary border-border';
    }
};

// ─── Stat Card ───────────────────────────────────────────────────────────────

const StatCard = ({ title, value, sub, icon }) => (
    <KpiCard
        label={title}
        value={value ?? 0}
        subtitle={sub}
        icon={icon}
        tone="primary"
    />
);

// ─── Outcome Verification Modal ───────────────────────────────────────────────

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
        <div
            className="fixed inset-0 z-50 overflow-y-auto bg-navy/60 backdrop-blur-sm flex items-center justify-center p-4"
            role="dialog"
            aria-modal="true"
            aria-labelledby="verify-outcome-modal-title"
        >
            <div className="bg-surface rounded-panel max-w-[calc(100vw-2rem)] sm:max-w-2xl w-full p-5 sm:p-8 shadow-elevated border border-border space-y-6 max-h-[90vh] overflow-y-auto overscroll-contain">
                <div className="flex items-start justify-between border-b border-border pb-4 gap-3">
                    <div className="min-w-0">
                        <span className="text-xs font-bold uppercase tracking-wider text-primary">Evaluator Outcome Verification</span>
                        <h3 id="verify-outcome-modal-title" className="text-xl font-bold text-ink-primary mt-0.5 break-words">
                            {record.projectTitle || `Project #${record.projectId}`}
                        </h3>
                        <p className="text-sm sm:text-xs text-ink-secondary">
                            Student: {record.studentName || `Profile #${record.studentProfileId}`} ({record.studentEmail || 'No email'})
                        </p>
                    </div>
                    <button
                        type="button"
                        onClick={onClose}
                        aria-label="Close modal"
                        className="min-w-[44px] min-h-[44px] inline-flex items-center justify-center rounded-control text-ink-secondary hover:text-ink-primary hover:bg-surface-secondary cursor-pointer shrink-0"
                    >
                        <Icon name="x" className="w-4 h-4" />
                    </button>
                </div>

                {error && (
                    <div className="p-3 bg-danger-bg border border-danger/30 rounded-control text-xs text-danger-fg font-medium">
                        {error}
                    </div>
                )}

                {/* Submitted Deliverables Summary */}
                <div className="bg-surface-secondary p-4 rounded-card border border-border text-xs space-y-2">
                    <span className="font-bold uppercase text-xs text-ink-muted-text tracking-wider">Student Submission Data</span>
                    <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 text-ink-primary">
                        <div>
                            <span className="text-ink-muted-text block">Actual Effort:</span>
                            <span className="font-bold tabular-nums">{record.actualEffortHours ? `${record.actualEffortHours} hrs` : 'N/A'}</span>
                            <span className="text-xs text-ink-secondary block">({record.estimatedEffort}h est)</span>
                        </div>
                        <div>
                            <span className="text-ink-muted-text block">Requirements:</span>
                            <span className="font-bold tabular-nums">{record.requirementsAchieved ?? '-'} / {record.numberOfRequirements ?? '-'}</span>
                        </div>
                        <div>
                            <span className="text-ink-muted-text block">Features:</span>
                            <span className="font-bold tabular-nums">{record.featuresCompleted ?? '-'} / {record.numberOfFeatures ?? '-'}</span>
                        </div>
                        <div>
                            <span className="text-ink-muted-text block">Timeline Variance:</span>
                            <span className="font-bold tabular-nums">{record.timelineVarianceDays != null ? `${record.timelineVarianceDays} days` : '0 days'}</span>
                        </div>
                    </div>
                    {record.labelEvidence && (
                        <div className="pt-2 border-t border-border">
                            <span className="text-ink-muted-text block">Submitted Evidence:</span>
                            <p className="text-ink-primary bg-surface p-2.5 rounded-control border border-border font-mono text-xs mt-1 break-words">
                                {record.labelEvidence}
                            </p>
                        </div>
                    )}
                </div>

                {/* Objective Criteria Checklist */}
                {loadingAssistance ? (
                    <div className="p-4 text-center text-xs text-ink-muted-text">Loading evaluation criteria...</div>
                ) : assistance && (
                    <div className="p-4 rounded-card bg-accent-soft border border-primary/20 text-xs space-y-3">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-bold uppercase text-xs text-primary tracking-wider">Objective Policy Assessment</span>
                            <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold border ${
                                assistance.suggestedOutcome === 'FEASIBLE'
                                    ? 'bg-success-bg text-success-fg border-success/30'
                                    : 'bg-danger-bg text-danger-fg border-danger/30'
                            }`}>
                                Suggested: {assistance.suggestedOutcome}
                            </span>
                        </div>

                        {assistance.criteriaChecklist && (
                            <ul className="space-y-1.5">
                                {assistance.criteriaChecklist.map((c, i) => (
                                    <li key={i} className="flex items-center justify-between gap-2 text-xs">
                                        <span className="text-ink-primary">{c.criterion}</span>
                                        <span className={`font-bold shrink-0 ${c.passed ? 'text-success-fg' : 'text-danger-fg'}`}>
                                            {c.passed ? 'PASS' : 'FAIL'} ({c.detail})
                                        </span>
                                    </li>
                                ))}
                            </ul>
                        )}

                        {assistance.policyRationale && (
                            <p className="text-xs text-ink-secondary italic pt-2 border-t border-primary/20">
                                Rationale: {assistance.policyRationale}
                            </p>
                        )}
                    </div>
                )}

                {/* Evaluator Decision Form */}
                <form onSubmit={handleSubmit} className="space-y-4 border-t border-border pt-4">
                    <div>
                        <label className="block text-xs font-bold uppercase text-ink-secondary mb-1.5">Verification Decision *</label>
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <button
                                type="button"
                                onClick={() => setDecision('APPROVE')}
                                className={`min-h-[44px] py-2.5 px-4 rounded-control border text-xs font-bold transition-colors cursor-pointer ${
                                    decision === 'APPROVE'
                                        ? 'bg-success text-white border-success'
                                        : 'bg-surface text-success-fg border-success/30 hover:bg-success-bg'
                                }`}
                            >
                                VALIDATE OUTCOME
                            </button>
                            <button
                                type="button"
                                onClick={() => setDecision('REJECT')}
                                className={`min-h-[44px] py-2.5 px-4 rounded-control border text-xs font-bold transition-colors cursor-pointer ${
                                    decision === 'REJECT'
                                        ? 'bg-danger text-white border-danger'
                                        : 'bg-surface text-danger-fg border-danger/30 hover:bg-danger-bg'
                                }`}
                            >
                                REJECT SUBMISSION
                            </button>
                        </div>
                    </div>

                    {decision === 'APPROVE' ? (
                        <>
                            <div>
                                <label className="block text-xs font-bold uppercase text-ink-secondary mb-1">Approved Outcome Class *</label>
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                    <button
                                        type="button"
                                        onClick={() => setOutcome('FEASIBLE')}
                                        className={`min-h-[44px] py-2 px-3 rounded-control border text-xs font-bold cursor-pointer ${
                                            outcome === 'FEASIBLE'
                                                ? 'bg-success-bg text-success-fg border-success'
                                                : 'bg-surface text-ink-secondary border-border'
                                        }`}
                                    >
                                        FEASIBLE (Completed Successfully)
                                    </button>
                                    <button
                                        type="button"
                                        onClick={() => setOutcome('NOT_FEASIBLE')}
                                        className={`min-h-[44px] py-2 px-3 rounded-control border text-xs font-bold cursor-pointer ${
                                            outcome === 'NOT_FEASIBLE'
                                                ? 'bg-danger-bg text-danger-fg border-danger'
                                                : 'bg-surface text-ink-secondary border-border'
                                        }`}
                                    >
                                        NOT_FEASIBLE (Critical Failure / Incomplete)
                                    </button>
                                </div>
                            </div>
                            <div>
                                <label htmlFor="verify-evidence" className="block text-xs font-bold uppercase text-ink-secondary mb-1">
                                    Verification Evidence * (min 10 chars)
                                </label>
                                <textarea
                                    id="verify-evidence"
                                    rows={2}
                                    value={evidence}
                                    onChange={(e) => setEvidence(e.target.value)}
                                    placeholder="Auditor notes confirming verified deliverables..."
                                    className="w-full text-sm sm:text-xs rounded-control border border-input-border bg-surface text-ink-primary p-2.5 focus:outline-none focus:ring-2 focus:ring-primary/30"
                                    required
                                />
                            </div>
                        </>
                    ) : (
                        <div>
                            <label htmlFor="verify-rejection" className="block text-xs font-bold uppercase text-ink-secondary mb-1">
                                Rejection Reason * (min 5 chars)
                            </label>
                            <textarea
                                id="verify-rejection"
                                rows={2}
                                value={rejectionReason}
                                onChange={(e) => setRejectionReason(e.target.value)}
                                placeholder="Explain why deliverables or evidence are insufficient for validation..."
                                className="w-full text-sm sm:text-xs rounded-control border border-input-border bg-surface text-ink-primary p-2.5 focus:outline-none focus:ring-2 focus:ring-primary/30"
                                required
                            />
                        </div>
                    )}

                    <div>
                        <label htmlFor="verify-notes" className="block text-xs font-bold uppercase text-ink-secondary mb-1">Additional Evaluator Notes</label>
                        <input
                            id="verify-notes"
                            type="text"
                            value={notes}
                            onChange={(e) => setNotes(e.target.value)}
                            placeholder="Optional notes for record archive..."
                            className="w-full min-h-[44px] text-sm sm:text-xs rounded-control border border-input-border bg-surface text-ink-primary px-3 py-2 focus:outline-none focus:ring-2 focus:ring-primary/30"
                        />
                    </div>

                    <div className="flex flex-wrap items-center justify-end gap-3 pt-3 border-t border-border">
                        <Button type="button" variant="secondary" onClick={onClose}>
                            Cancel
                        </Button>
                        <Button type="submit" variant="primary" disabled={isSubmitting} loading={isSubmitting}>
                            {isSubmitting ? 'Saving Decision...' : 'Confirm Verification'}
                        </Button>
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
    const [searchQuery, setSearchQuery] = useState('');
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
        <div className="space-y-6 pb-16">
            <PageHeader
                eyebrow="Admin Console"
                icon="database"
                title="ML Dataset & Governance"
                description="Authentic 10-feature project outcome collection, objective verification queue, and training readiness monitoring."
                actions={
                    <div className="flex items-center gap-2 flex-wrap">
                        <Button
                            variant="primary"
                            onClick={handlePrepare}
                            disabled={isPreparing}
                            loading={isPreparing}
                            icon="wrench"
                        >
                            {isPreparing ? 'Validating...' : 'Validate Dataset'}
                        </Button>
                        <Button
                            variant="secondary"
                            onClick={handleTriggerPipeline}
                            disabled={isRunningPipeline}
                            loading={isRunningPipeline}
                            icon="refresh"
                        >
                            {isRunningPipeline ? 'Syncing...' : 'Run ML Pipeline'}
                        </Button>
                        <Button
                            variant="secondary"
                            onClick={handleDownloadCsv}
                            disabled={isDownloading}
                            loading={isDownloading}
                            icon="download"
                        >
                            {isDownloading ? 'Exporting...' : 'Export CSV'}
                        </Button>
                    </div>
                }
            />

            {/* Main Tabs */}
            <div className="flex border-b border-border gap-2 overflow-x-auto" role="tablist" aria-label="ML Dataset sections">
                <button
                    role="tab"
                    aria-selected={mainTab === 'records'}
                    onClick={() => setMainTab('records')}
                    className={`min-h-[44px] py-3 px-4 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap flex items-center gap-2 cursor-pointer ${
                        mainTab === 'records'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="layers" className="w-4 h-4" />
                    <span>All Dataset Records ({stats?.totalRecords ?? 0})</span>
                </button>
                <button
                    role="tab"
                    aria-selected={mainTab === 'verification_queue'}
                    onClick={() => setMainTab('verification_queue')}
                    className={`min-h-[44px] py-3 px-4 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap flex items-center gap-2 cursor-pointer ${
                        mainTab === 'verification_queue'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="shield" className="w-4 h-4" />
                    <span>Verification Queue ({pendingVerifications.length})</span>
                </button>
                <button
                    role="tab"
                    aria-selected={mainTab === 'governance'}
                    onClick={() => setMainTab('governance')}
                    className={`min-h-[44px] py-3 px-4 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap flex items-center gap-2 cursor-pointer ${
                        mainTab === 'governance'
                            ? 'border-primary text-primary'
                            : 'border-transparent text-ink-secondary hover:text-ink-primary'
                    }`}
                >
                    <Icon name="scale" className="w-4 h-4" />
                    <span>Quality Governance & Readiness</span>
                </button>
            </div>

            {/* Action Feedback Messages */}
            {actionMessage && (
                <div className="p-4 rounded-card bg-success-bg border border-success/30 text-success-fg text-sm sm:text-xs font-medium flex items-center justify-between gap-3">
                    <span className="inline-flex items-center gap-2">
                        <Icon name="checkCircle" className="w-4 h-4 shrink-0" />
                        <span>{actionMessage}</span>
                    </span>
                    <button
                        type="button"
                        onClick={() => setActionMessage('')}
                        aria-label="Dismiss notification"
                        className="min-w-[36px] min-h-[36px] inline-flex items-center justify-center rounded-control hover:bg-surface/60 cursor-pointer"
                    >
                        <Icon name="x" className="w-4 h-4" />
                    </button>
                </div>
            )}
            {error && (
                <ErrorState
                    title="Dataset Operation Error"
                    message={error}
                    onRetry={loadData}
                />
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 1: ALL DATASET RECORDS (10 Features Table)                    */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'records' && (
                <div className="space-y-6">
                    {/* KPI Cards */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                        <StatCard title="Total Records" value={stats?.totalRecords} icon="layers" />
                        <StatCard title="Complete" value={stats?.completeRecords} icon="checkCircle" />
                        <StatCard title="Pending Outcome" value={stats?.pendingOutcomeRecords} icon="clock" />
                        <StatCard title="Verified Feasible" value={stats?.verifiedFeasibleRecords} icon="target" />
                        <StatCard title="Verified Not-Feas." value={stats?.verifiedNotFeasibleRecords} icon="ban" />
                        <StatCard title="Training Ready" value={stats?.trainingReadyRecords} icon="cpu" />
                    </div>

                    {/* Table View */}
                    <Card padding="p-0" className="overflow-hidden">
                        <div className="p-4 sm:p-5 border-b border-border flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-surface-secondary">
                            <div>
                                <h2 className="text-base font-bold text-ink-primary">Dataset Records (10 Features + Outcome)</h2>
                                <p className="text-sm sm:text-xs text-ink-secondary">Each record models one student-project pairing for feasibility prediction.</p>
                            </div>

                            <div className="flex flex-col sm:flex-row sm:items-center gap-2">
                                <Input
                                    aria-label="Search dataset records"
                                    type="search"
                                    placeholder="Search project, #id, or student..."
                                    value={searchQuery}
                                    onChange={(e) => setSearchQuery(e.target.value)}
                                    containerClassName="w-full sm:w-52"
                                />
                                <label htmlFor="filter-outcome-select" className="text-sm sm:text-xs font-medium text-ink-secondary shrink-0">Filter Outcome:</label>
                                <select
                                    id="filter-outcome-select"
                                    value={filterOutcome}
                                    onChange={(e) => {
                                        setFilterOutcome(e.target.value);
                                        setPage(0);
                                    }}
                                    className="min-h-[44px] sm:min-h-[38px] text-sm sm:text-xs rounded-control border border-input-border py-2 px-3 bg-surface font-medium text-ink-primary focus:outline-none focus:ring-2 focus:ring-primary/30"
                                >
                                    <option value="ALL">All Records</option>
                                    <option value="PENDING_OUTCOME">Pending Outcome</option>
                                    <option value="FEASIBLE">Feasible</option>
                                    <option value="NOT_FEASIBLE">Not Feasible</option>
                                </select>
                            </div>
                        </div>

                        {stats && (
                            <div className="p-4 sm:p-5 border-b border-border">
                                <ChartWrapper
                                    title="Dataset Readiness Progress"
                                    subtitle="Verified outcome labels collected vs 50-record production training requirement"
                                    items={[
                                        {
                                            label: 'Validated Training Ready',
                                            value: Math.min(100, Math.round(((stats.trainingReadyRecords || 0) / 50) * 100)),
                                            text: `${stats.trainingReadyRecords || 0} / 50`,
                                            tone: (stats.trainingReadyRecords || 0) >= 50 ? 'success' : 'warning',
                                        },
                                        {
                                            label: 'Complete Snapshot Rows',
                                            value: stats.totalRecords ? Math.round(((stats.completeRecords || 0) / stats.totalRecords) * 100) : 0,
                                            text: `${stats.completeRecords || 0} / ${stats.totalRecords || 0}`,
                                            tone: 'primary',
                                        },
                                    ]}
                                    valueSuffix="%"
                                    ariaLabel="ML dataset readiness chart"
                                />
                            </div>
                        )}

                        {isLoading ? (
                            <div className="p-6 space-y-3">
                                <Skeleton className="h-10 w-full" />
                                <Skeleton className="h-10 w-full" />
                                <Skeleton className="h-10 w-full" />
                            </div>
                        ) : records.length === 0 ? (
                            <EmptyState
                                icon="clipboardCheck"
                                title="No Dataset Records Found"
                                description="Snapshots are automatically captured when students generate AI ideas or register recommended projects."
                            />
                        ) : (
                            <div className="overflow-x-auto">
                                <table className="w-full text-left text-sm sm:text-xs text-ink-secondary">
                                    <thead className="bg-surface-secondary text-ink-primary text-xs font-bold uppercase tracking-wide border-b border-border">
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
                                    <tbody className="divide-y divide-divider">
                                        {records.filter((r) => {
                                            const q = searchQuery.trim().toLowerCase();
                                            if (!q) return true;
                                            return String(r.id).includes(q)
                                                || (r.projectTitle || '').toLowerCase().includes(q)
                                                || String(r.studentProfileId || '').includes(q);
                                        }).map((r) => (
                                            <tr key={r.id} className="hover:bg-surface-secondary/70 transition-colors">
                                                <td className="py-3 px-3 font-semibold text-ink-primary">
                                                    #{r.id}
                                                    <span className="block text-xs text-ink-muted-text">S:{r.studentProfileId || 'N/A'}</span>
                                                </td>
                                                <td className="py-3 px-3 max-w-[180px] truncate" title={r.projectTitle}>
                                                    <span className="font-semibold text-ink-primary block truncate">{r.projectTitle || `Project #${r.projectId}`}</span>
                                                    <span className="text-xs text-ink-muted-text">{r.dataSource || 'COLLECTION'}</span>
                                                </td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.studentSkillLevel != null ? r.studentSkillLevel.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.skillGap != null ? r.skillGap.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2">
                                                    <span className={`inline-block px-2 py-0.5 rounded-full text-xs font-bold border ${complexityBadge(r.projectComplexity)}`}>
                                                        {r.projectComplexity}
                                                    </span>
                                                </td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.teamSize ?? '—'}</td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.availableHoursPerWeek != null ? `${r.availableHoursPerWeek}h` : '—'}</td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.technologyFamiliarity != null ? r.technologyFamiliarity.toFixed(2) : '—'}</td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.numberOfRequirements ?? '—'}/{r.numberOfFeatures ?? '—'}</td>
                                                <td className="py-3 px-2 font-mono tabular-nums">{r.previousExperience != null ? `${r.previousExperience}y` : '—'}</td>
                                                <td className="py-3 px-2 font-mono font-bold text-ink-primary tabular-nums">{r.estimatedEffort != null ? `${r.estimatedEffort}h` : '—'}</td>
                                                <td className="py-3 px-3">
                                                    <span className={`inline-block px-2 py-0.5 rounded-full text-xs border ${outcomeBadge(r.actualOutcome || r.outcomeStatus)}`}>
                                                        {r.actualOutcome || r.outcomeStatus}
                                                    </span>
                                                    <span className={`block mt-1 text-xs px-1.5 py-0.5 rounded-control border w-fit ${valStatusBadge(r.validationStatus)}`}>
                                                        {r.validationStatus}
                                                    </span>
                                                </td>
                                                <td className="py-3 px-3">
                                                    <button
                                                        type="button"
                                                        onClick={() => setVerifyRecord(r)}
                                                        className="min-h-[44px] sm:min-h-[36px] px-3 py-1.5 rounded-control text-xs font-semibold bg-accent-soft text-primary border border-primary/20 hover:bg-primary/15 transition-colors cursor-pointer"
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
                            <div className="p-4 border-t border-border flex flex-wrap items-center justify-between gap-2 text-sm sm:text-xs text-ink-secondary bg-surface-secondary">
                                <span>Page {page + 1} of {totalPages}</span>
                                <div className="flex gap-2">
                                    <Button
                                        variant="secondary"
                                        size="md"
                                        className="min-h-[44px] sm:min-h-[36px]"
                                        disabled={page === 0}
                                        onClick={() => setPage((p) => Math.max(0, p - 1))}
                                    >
                                        Previous
                                    </Button>
                                    <Button
                                        variant="secondary"
                                        size="md"
                                        className="min-h-[44px] sm:min-h-[36px]"
                                        disabled={page + 1 >= totalPages}
                                        onClick={() => setPage((p) => p + 1)}
                                    >
                                        Next
                                    </Button>
                                </div>
                            </div>
                        )}
                    </Card>
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 2: OUTCOME VERIFICATION QUEUE                                 */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'verification_queue' && (
                <Card className="space-y-6">
                    <div className="flex flex-wrap items-center justify-between gap-3">
                        <div>
                            <h2 className="text-lg font-bold text-ink-primary">Submitted Outcomes Verification Queue</h2>
                            <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                                Post-execution project outcomes submitted by students awaiting evaluator audit and validation.
                            </p>
                        </div>
                        <Button variant="secondary" size="sm" icon="refresh" onClick={loadVerificationQueue}>
                            Refresh Queue
                        </Button>
                    </div>

                    {verificationsLoading ? (
                        <div className="space-y-3">
                            <Skeleton className="h-10 w-full" />
                            <Skeleton className="h-10 w-full" />
                        </div>
                    ) : pendingVerifications.length === 0 ? (
                        <EmptyState
                            icon="shield"
                            title="Verification Queue is Empty"
                            description="No submitted outcomes currently awaiting evaluation. When students complete projects and submit deliverables, they appear here."
                        />
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full text-left text-sm sm:text-xs">
                                <thead className="bg-surface-secondary text-ink-secondary text-xs font-bold uppercase tracking-wider border-b border-border">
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
                                <tbody className="divide-y divide-divider">
                                    {pendingVerifications.map((item) => (
                                        <tr key={item.id} className="hover:bg-surface-secondary/70">
                                            <td className="py-3 px-3 font-bold text-ink-primary">
                                                {item.projectTitle || `Project #${item.projectId}`}
                                            </td>
                                            <td className="py-3 px-3 text-ink-secondary">
                                                {item.studentName || `ID ${item.studentProfileId}`}
                                            </td>
                                            <td className="py-3 px-3 text-ink-secondary font-mono tabular-nums">
                                                {item.actualEffortHours ? `${item.actualEffortHours}h` : '-'} / {item.estimatedEffort ? `${item.estimatedEffort}h` : '-'}
                                            </td>
                                            <td className="py-3 px-3 text-ink-secondary tabular-nums">
                                                {item.requirementsAchieved ?? '-'} / {item.numberOfRequirements ?? '-'}
                                            </td>
                                            <td className="py-3 px-3">
                                                <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-info-bg text-info-fg border border-info/30">
                                                    {item.finalCompletionStatus || item.validationStatus}
                                                </span>
                                            </td>
                                            <td className="py-3 px-3 max-w-xs truncate text-ink-secondary" title={item.labelEvidence}>
                                                {item.labelEvidence || 'No evidence text'}
                                            </td>
                                            <td className="py-3 px-3">
                                                <Button
                                                    variant="primary"
                                                    size="md"
                                                    className="min-h-[44px] sm:min-h-[36px]"
                                                    onClick={() => setVerifyRecord(item)}
                                                >
                                                    Audit & Verify
                                                </Button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </Card>
            )}

            {/* ══════════════════════════════════════════════════════════════════ */}
            {/* TAB 3: DATASET GOVERNANCE & TRAINING READINESS                    */}
            {/* ══════════════════════════════════════════════════════════════════ */}
            {mainTab === 'governance' && (
                <div className="space-y-6">
                    {govLoading ? (
                        <div className="space-y-3">
                            <Skeleton className="h-28 w-full" />
                            <Skeleton className="h-28 w-full" />
                        </div>
                    ) : governance ? (
                        <>
                            {/* Training Readiness Gate Card */}
                            <div className={`p-6 rounded-card border ${
                                governance.trainingEligible ? 'bg-success-bg border-success/30' : 'bg-warning-bg border-warning/30'
                            }`}>
                                <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
                                    <div>
                                        <div className="flex flex-wrap items-center gap-2">
                                            <span className="text-xs font-bold uppercase tracking-wider text-ink-secondary">Training Readiness Gate</span>
                                            <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold border ${
                                                governance.trainingEligible
                                                    ? 'bg-surface text-success-fg border-success/40'
                                                    : 'bg-surface text-warning-fg border-warning/40'
                                            }`}>
                                                {governance.trainingEligible ? 'ELIGIBLE FOR TRAINING' : 'TRAINING BLOCKED'}
                                            </span>
                                        </div>
                                        <p className="text-sm sm:text-xs text-ink-primary mt-1.5 max-w-2xl leading-relaxed">
                                            {governance.readinessMessage}
                                        </p>
                                    </div>
                                    <div className="text-right bg-surface p-3 rounded-control border border-border shadow-xs min-w-[140px]">
                                        <span className="text-xs uppercase text-ink-muted-text font-bold block">Validated Records</span>
                                        <div className="text-2xl font-bold text-ink-primary tabular-nums">
                                            {governance.validatedRecords} / {governance.requiredValidatedCount}
                                        </div>
                                    </div>
                                </div>

                                {governance.missingReadinessRequirements?.length > 0 && (
                                    <div className="mt-4 pt-3 border-t border-warning/30">
                                        <span className="text-xs font-bold uppercase text-warning-fg">Unmet Readiness Criteria:</span>
                                        <ul className="mt-1 space-y-1 text-xs text-warning-fg">
                                            {governance.missingReadinessRequirements.map((r, i) => (
                                                <li key={i}>• {r}</li>
                                            ))}
                                        </ul>
                                    </div>
                                )}
                            </div>

                            {/* Database Provenance KPI Grid */}
                            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-5 gap-3">
                                <Card padding="p-4" className="text-center">
                                    <span className="text-xs font-bold text-ink-muted-text uppercase">Total Records</span>
                                    <div className="text-xl font-bold text-ink-primary mt-1 tabular-nums">{governance.totalRecords}</div>
                                </Card>
                                <Card padding="p-4" className="text-center">
                                    <span className="text-xs font-bold text-ink-muted-text uppercase">Pending Review</span>
                                    <div className="text-xl font-bold text-warning-fg mt-1 tabular-nums">{governance.submittedRecords}</div>
                                </Card>
                                <Card padding="p-4" className="text-center">
                                    <span className="text-xs font-bold text-ink-muted-text uppercase">Validated Records</span>
                                    <div className="text-xl font-bold text-success-fg mt-1 tabular-nums">{governance.validatedRecords}</div>
                                </Card>
                                <Card padding="p-4" className="text-center">
                                    <span className="text-xs font-bold text-ink-muted-text uppercase">Rejected Records</span>
                                    <div className="text-xl font-bold text-danger-fg mt-1 tabular-nums">{governance.rejectedRecords}</div>
                                </Card>
                                <Card padding="p-4" className="text-center">
                                    <span className="text-xs font-bold text-ink-muted-text uppercase">Class Balance Ratio</span>
                                    <div className="text-xl font-bold text-primary mt-1 tabular-nums">{governance.classImbalanceRatio}</div>
                                </Card>
                            </div>

                            {/* Distribution Breakdowns */}
                            <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
                                <Card className="space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-ink-primary">Distribution by Branch</h4>
                                    {governance.branchDistribution && Object.keys(governance.branchDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.branchDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-ink-secondary">
                                                    <span>{k}</span>
                                                    <span className="font-bold text-ink-primary tabular-nums">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-ink-muted-text italic">No branch data recorded.</p>
                                    )}
                                </Card>

                                <Card className="space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-ink-primary">Distribution by Complexity</h4>
                                    {governance.complexityDistribution && Object.keys(governance.complexityDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.complexityDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-ink-secondary">
                                                    <span>{k}</span>
                                                    <span className="font-bold text-ink-primary tabular-nums">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-ink-muted-text italic">No complexity data recorded.</p>
                                    )}
                                </Card>

                                <Card className="space-y-3">
                                    <h4 className="text-xs font-bold uppercase text-ink-primary">Distribution by Domain</h4>
                                    {governance.domainDistribution && Object.keys(governance.domainDistribution).length > 0 ? (
                                        <ul className="space-y-1.5 text-xs">
                                            {Object.entries(governance.domainDistribution).map(([k, v]) => (
                                                <li key={k} className="flex justify-between text-ink-secondary">
                                                    <span>{k}</span>
                                                    <span className="font-bold text-ink-primary tabular-nums">{v}</span>
                                                </li>
                                            ))}
                                        </ul>
                                    ) : (
                                        <p className="text-xs text-ink-muted-text italic">No domain data recorded.</p>
                                    )}
                                </Card>
                            </div>
                        </>
                    ) : (
                        <EmptyState icon="database" title="Governance Data Unavailable" description="No dataset governance summary could be loaded." />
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
