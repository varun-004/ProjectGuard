import React, { useState, useEffect, useCallback, useContext } from 'react';
import changeImpactService from '../services/changeImpactService';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ConfirmDialog,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    PageHeader,
    Select,
    SkeletonCard,
    Tabs,
    Textarea,
} from '../components/ui';

const IMPACT_VARIANT = {
    LOW: 'success',
    MEDIUM: 'warning',
    HIGH: 'warning',
    CRITICAL: 'danger',
};

const STATUS_VARIANT = {
    PENDING_REVIEW: 'warning',
    APPROVED: 'info',
    REJECTED: 'danger',
    APPLIED: 'success',
};

export default function ChangeImpactAnalysis() {
    const { user } = useContext(AuthContext);
    const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
    const selectedProjectId = activeProjectId ? String(activeProjectId) : '';
    const [requirements, setRequirements] = useState([]);
    const [changes, setChanges] = useState([]);
    const [history, setHistory] = useState([]);
    const [selectedChange, setSelectedChange] = useState(null);
    const [activeTab, setActiveTab] = useState('submit');

    const [loading, setLoading] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');
    const [confirmRejectChangeId, setConfirmRejectChangeId] = useState(null);

    const [form, setForm] = useState({
        requirementId: '',
        requirementTitleAfter: '',
        requirementTextAfter: '',
        complexityAfter: 'HIGH',
        priorityAfter: 'HIGH',
        changeReason: '',
    });
    const [reviewComments, setReviewComments] = useState('');

    const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';

    const loadProjectData = useCallback(async (pid) => {
        if (!pid) return;
        setLoading(true);
        setError('');
        try {
            const [reqsRes, chgsRes, histRes] = await Promise.all([
                changeImpactService.getEffectiveRequirements(pid),
                changeImpactService.getProjectChanges(pid),
                changeImpactService.getProjectChangeHistory(pid),
            ]);
            setRequirements(reqsRes.data || []);
            const chgList = chgsRes.data || [];
            setChanges(chgList);
            setHistory(histRes.data || []);
            setSelectedChange(prev => prev || (chgList.length > 0 ? chgList[0] : null));
        } catch (e) {
            setError('Failed to load project change data: ' + (e.response?.data?.message || e.message));
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        setSelectedChange(null);
        setRequirements([]);
        setChanges([]);
        setHistory([]);
        if (activeProjectId) {
            loadProjectData(activeProjectId);
        }
    }, [activeProjectId, loadProjectData]);

    const handleProjectChange = (pid) => {
        setActiveProjectId(pid);
    };

    const handleSelectRequirement = (reqId) => {
        const found = requirements.find(r => String(r.id) === String(reqId));
        setForm(f => ({
            ...f,
            requirementId: reqId,
            requirementTitleAfter: found ? found.title : '',
            requirementTextAfter: found ? found.requirementText : '',
            complexityAfter: found?.complexityLevel || 'MEDIUM',
            priorityAfter: found?.priority || 'HIGH',
        }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (!selectedProjectId) return;
        setError('');
        setSuccess('');
        setSubmitting(true);
        try {
            const payload = {
                projectId: Number(selectedProjectId),
                requirementId: form.requirementId ? Number(form.requirementId) : null,
                requirementTitleAfter: form.requirementTitleAfter,
                requirementTextAfter: form.requirementTextAfter,
                complexityAfter: form.complexityAfter,
                priorityAfter: form.priorityAfter,
                changeReason: form.changeReason,
            };
            const res = await changeImpactService.submitChangeRequest(payload);
            setSuccess(`Change request ${res.data.changeCode} analyzed (${res.data.impactLevel} impact, +${res.data.additionalEffortHours}h).`);
            setSelectedChange(res.data);
            setForm(f => ({ ...f, changeReason: '' }));
            setActiveTab('requests');
            await loadProjectData(selectedProjectId);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        } finally {
            setSubmitting(false);
        }
    };

    const handleReview = async (changeId, decision) => {
        setError('');
        setSuccess('');
        try {
            const res = await changeImpactService.reviewChangeRequest(changeId, {
                decision,
                reviewComments,
                applyToPlanning: decision === 'APPROVED',
            });
            setSelectedChange(res.data);
            setReviewComments('');
            setConfirmRejectChangeId(null);
            setSuccess(`Change ${res.data.changeCode} marked ${res.data.status}.`);
            await loadProjectData(selectedProjectId);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const selectedOriginalReq = requirements.find(r => String(r.id) === String(form.requirementId));

    const tabsConfig = [
        { key: 'submit', label: 'Propose & Analyze Change', icon: 'edit' },
        { key: 'requests', label: 'Change Requests', icon: 'clipboardCheck', count: changes.length },
        { key: 'history', label: 'Version History', icon: 'clock', count: history.length },
    ];

    return (
        <div className="max-w-7xl mx-auto space-y-6 pb-12">
            <ConfirmDialog
                open={Boolean(confirmRejectChangeId)}
                onClose={() => setConfirmRejectChangeId(null)}
                onConfirm={() => handleReview(confirmRejectChangeId, 'REJECTED')}
                title="Reject change request?"
                description="Rejecting this requirement change keeps existing baseline planning values unchanged."
                confirmLabel="Reject Change"
            />

            <PageHeader
                eyebrow="Build Stage"
                icon="refresh"
                title="Change & Impact Analysis"
                description="Propose requirement changes, inspect Before vs. After comparisons, calculate effort/timeline/risk impact, and apply approved changes to planning."
                actions={
                    <div className="bg-surface-secondary rounded-card p-3.5 border border-border min-w-[260px]">
                        <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
                    </div>
                }
            />

            {error && <ErrorState message={error} onRetry={selectedProjectId ? () => loadProjectData(selectedProjectId) : undefined} />}
            {success && (
                <div role="status" className="p-3.5 bg-success-bg border border-success/30 text-success-fg rounded-card text-sm font-medium">
                    {success}
                </div>
            )}

            {!selectedProjectId && !loadingProjects && user?.role === 'STUDENT' && <EmptyProjectState />}

            {selectedProjectId && (
                <>
                    <Tabs tabs={tabsConfig} activeKey={activeTab} onChange={setActiveTab} ariaLabel="Change impact sections" />

                    {activeTab === 'submit' && (
                        <Card>
                            <CardHeader>
                                <CardTitle>Requirement Change Proposal</CardTitle>
                            </CardHeader>
                            <CardBody className="space-y-4">
                                <form onSubmit={handleSubmit} className="space-y-4">
                                    <Select
                                        label="Existing Requirement (optional — leave blank for new requirement)"
                                        value={form.requirementId}
                                        onChange={e => handleSelectRequirement(e.target.value)}
                                    >
                                        <option value="">+ New Requirement Addition</option>
                                        {requirements.map(r => (
                                            <option key={r.id} value={r.id}>
                                                {r.reqCode} (v{r.versionNumber}) — {r.title}
                                            </option>
                                        ))}
                                    </Select>

                                    {selectedOriginalReq && (
                                        <div className="p-3.5 bg-surface-secondary border border-border rounded-card text-xs text-ink-secondary space-y-1">
                                            <div className="font-semibold text-ink-primary">
                                                Current (Before) Version v{selectedOriginalReq.versionNumber}:
                                            </div>
                                            <div><span className="font-medium">Title:</span> {selectedOriginalReq.title}</div>
                                            <div><span className="font-medium">Spec:</span> {selectedOriginalReq.requirementText}</div>
                                            <div>
                                                <span className="font-medium">Complexity:</span> {selectedOriginalReq.complexityLevel} ·{' '}
                                                <span className="font-medium">Priority:</span> {selectedOriginalReq.priority}
                                            </div>
                                        </div>
                                    )}

                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <Input
                                            label="Updated Title"
                                            required
                                            value={form.requirementTitleAfter}
                                            onChange={e => setForm(f => ({ ...f, requirementTitleAfter: e.target.value }))}
                                            placeholder="e.g., Support 10,000 Concurrent Users"
                                        />
                                        <div className="grid grid-cols-2 gap-3">
                                            <Select
                                                label="New Complexity"
                                                value={form.complexityAfter}
                                                onChange={e => setForm(f => ({ ...f, complexityAfter: e.target.value }))}
                                            >
                                                <option value="LOW">LOW</option>
                                                <option value="MEDIUM">MEDIUM</option>
                                                <option value="HIGH">HIGH</option>
                                                <option value="CRITICAL">CRITICAL</option>
                                            </Select>
                                            <Select
                                                label="New Priority"
                                                value={form.priorityAfter}
                                                onChange={e => setForm(f => ({ ...f, priorityAfter: e.target.value }))}
                                            >
                                                <option value="LOW">LOW</option>
                                                <option value="MEDIUM">MEDIUM</option>
                                                <option value="HIGH">HIGH</option>
                                                <option value="CRITICAL">CRITICAL</option>
                                            </Select>
                                        </div>
                                    </div>

                                    <Textarea
                                        label="Updated Requirement Details"
                                        required
                                        rows={3}
                                        value={form.requirementTextAfter}
                                        onChange={e => setForm(f => ({ ...f, requirementTextAfter: e.target.value }))}
                                        placeholder="Specify updated architecture, constraints, or latency goals..."
                                    />

                                    <Textarea
                                        label="Reason for Change"
                                        required
                                        rows={2}
                                        value={form.changeReason}
                                        onChange={e => setForm(f => ({ ...f, changeReason: e.target.value }))}
                                        placeholder="Explain the stakeholder, architectural, or scale justification..."
                                    />

                                    <Button type="submit" loading={submitting} className="min-h-[44px]">
                                        <Icon name="refresh" className="w-4 h-4" />
                                        <span>{submitting ? 'Calculating Impact...' : 'Submit Change & Run Impact Analysis'}</span>
                                    </Button>
                                </form>
                            </CardBody>
                        </Card>
                    )}

                    {activeTab === 'requests' && (
                        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                            <Card className="lg:col-span-1">
                                <CardHeader>
                                    <CardTitle>Submitted Requests</CardTitle>
                                </CardHeader>
                                <CardBody>
                                    {loading ? (
                                        <SkeletonCard lines={3} />
                                    ) : changes.length === 0 ? (
                                        <EmptyState
                                            icon="clipboardCheck"
                                            title="No change requests yet"
                                            description="Submit a proposal in the first tab to evaluate effort and timeline impact."
                                        />
                                    ) : (
                                        <ul className="space-y-2">
                                            {changes.map(c => (
                                                <li key={c.id}>
                                                    <button
                                                        type="button"
                                                        onClick={() => setSelectedChange(c)}
                                                        className={`w-full text-left p-3 rounded-card border transition-colors cursor-pointer ${
                                                            selectedChange?.id === c.id
                                                                ? 'border-primary bg-accent-soft/75'
                                                                : 'border-border hover:bg-surface-secondary'
                                                        }`}
                                                    >
                                                        <div className="flex items-center justify-between gap-2">
                                                            <span className="font-mono text-xs font-bold text-ink-primary">{c.changeCode}</span>
                                                            <Badge size="sm" variant={IMPACT_VARIANT[c.impactLevel] || 'neutral'}>
                                                                {c.impactLevel}
                                                            </Badge>
                                                        </div>
                                                        <div className="text-sm font-medium text-ink-primary mt-1 truncate">
                                                            {c.requirementTitleAfter}
                                                        </div>
                                                        <div className="flex items-center justify-between mt-1.5 text-xs text-ink-secondary">
                                                            <span>+{c.additionalEffortHours}h · +{c.timelineImpactDays}d</span>
                                                            <Badge size="sm" variant={STATUS_VARIANT[c.status] || 'neutral'}>
                                                                {c.status}
                                                            </Badge>
                                                        </div>
                                                    </button>
                                                </li>
                                            ))}
                                        </ul>
                                    )}
                                </CardBody>
                            </Card>

                            <div className="lg:col-span-2">
                                {!selectedChange ? (
                                    <EmptyState
                                        icon="refresh"
                                        title="No request selected"
                                        description="Select a change request on the left to inspect its full impact breakdown."
                                    />
                                ) : (
                                <Card className="overflow-hidden">
                                    <section className="bg-navy text-ink-on-dark p-5 sm:p-6 border-b border-sidebar-active space-y-4">
                                        <div className="flex flex-col lg:flex-row lg:items-start justify-between gap-4">
                                            <div className="min-w-0 space-y-1.5">
                                                <div className="flex flex-wrap items-center gap-2">
                                                    <span className="font-mono text-sm font-bold text-ink-on-dark px-2 py-0.5 rounded bg-sidebar-hover border border-white/15">
                                                        {selectedChange.changeCode}
                                                    </span>
                                                    <Badge size="sm" variant={IMPACT_VARIANT[selectedChange.impactLevel] || 'neutral'}>
                                                        Impact: {selectedChange.impactLevel}
                                                    </Badge>
                                                    <Badge size="sm" variant={STATUS_VARIANT[selectedChange.status] || 'neutral'}>
                                                        {selectedChange.status}
                                                    </Badge>
                                                </div>
                                                <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words">
                                                    {selectedChange.requirementTitleAfter}
                                                </h2>
                                                <p className="text-xs text-ink-secondary-on-dark break-words">
                                                    Requested by @{selectedChange.requestedByUsername} · Reason: {selectedChange.changeReason}
                                                </p>
                                            </div>
                                            <div className="grid grid-cols-3 gap-2 text-center shrink-0">
                                                <div className="px-3 py-2 bg-sidebar-hover border border-white/10 rounded-control">
                                                    <div className="text-sm font-bold text-warning tabular-nums">+{selectedChange.additionalEffortHours}h</div>
                                                    <div className="text-[11px] text-ink-secondary-on-dark">Add. Effort</div>
                                                </div>
                                                <div className="px-3 py-2 bg-sidebar-hover border border-white/10 rounded-control">
                                                    <div className="text-sm font-bold text-info tabular-nums">+{selectedChange.timelineImpactWeeks}w</div>
                                                    <div className="text-[11px] text-ink-secondary-on-dark">+{selectedChange.timelineImpactDays} days</div>
                                                </div>
                                                <div className="px-3 py-2 bg-sidebar-hover border border-white/10 rounded-control">
                                                    <div className="text-sm font-bold text-ink-on-dark tabular-nums">{selectedChange.complexityDeltaScore}</div>
                                                    <div className="text-[11px] text-ink-secondary-on-dark">Delta Score</div>
                                                </div>
                                            </div>
                                        </div>
                                    </section>

                                        <CardBody className="space-y-4">
                                            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                                                <div className="p-3.5 bg-danger-bg/60 border border-danger/30 rounded-card text-xs">
                                                    <div className="font-bold text-danger-fg mb-1">
                                                        BEFORE ({selectedChange.complexityBefore} / {selectedChange.priorityBefore})
                                                    </div>
                                                    <div className="font-medium text-ink-primary">{selectedChange.requirementTitleBefore}</div>
                                                    <p className="text-ink-secondary mt-1">{selectedChange.requirementTextBefore || 'N/A (New requirement)'}</p>
                                                </div>
                                                <div className="p-3.5 bg-success-bg/60 border border-success/30 rounded-card text-xs">
                                                    <div className="font-bold text-success-fg mb-1">
                                                        AFTER ({selectedChange.complexityAfter} / {selectedChange.priorityAfter})
                                                    </div>
                                                    <div className="font-medium text-ink-primary">{selectedChange.requirementTitleAfter}</div>
                                                    <p className="text-ink-secondary mt-1">{selectedChange.requirementTextAfter}</p>
                                                </div>
                                            </div>

                                            <div className="space-y-2 text-xs text-ink-secondary bg-surface-secondary border border-border p-4 rounded-card">
                                                <div><span className="font-semibold text-ink-primary">Architecture Impact:</span> {selectedChange.architectureImpactSummary}</div>
                                                <div><span className="font-semibold text-ink-primary">Tech Stack Compatibility:</span> {selectedChange.techCompatibilityImpact}</div>
                                                <div><span className="font-semibold text-ink-primary">Implementation Impact:</span> {selectedChange.implementationImpactSummary}</div>
                                                <div className="text-ink-secondary pt-1.5 border-t border-divider">
                                                    <span className="font-semibold text-ink-primary">Assumptions &amp; Calculation:</span> {selectedChange.assumptionsExplanation}
                                                </div>
                                            </div>

                                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                                                <div className="border border-border rounded-card p-3.5">
                                                    <div className="font-semibold text-ink-primary mb-1.5">Affected Components &amp; Milestones</div>
                                                    <ul className="list-disc list-inside space-y-0.5 text-ink-secondary">
                                                        {(selectedChange.affectedComponents || []).map((c, i) => <li key={i}>{c}</li>)}
                                                        {(selectedChange.affectedMilestones || []).map((m, i) => <li key={`m-${i}`}>{m}</li>)}
                                                    </ul>
                                                </div>
                                                <div className="border border-border rounded-card p-3.5">
                                                    <div className="font-semibold text-ink-primary mb-1.5">New Risks &amp; Recommended Mitigations</div>
                                                    <ul className="list-disc list-inside space-y-0.5 text-danger-fg mb-2">
                                                        {(selectedChange.newTechnicalRisks || []).map((r, i) => <li key={i}>{r}</li>)}
                                                    </ul>
                                                    <ul className="list-disc list-inside space-y-0.5 text-success-fg">
                                                        {(selectedChange.recommendedMitigations || []).map((m, i) => <li key={i}>{m}</li>)}
                                                    </ul>
                                                </div>
                                            </div>

                                            {selectedChange.status === 'PENDING_REVIEW' && (
                                                <div className="border-t border-divider pt-4 space-y-3">
                                                    <div className="text-xs font-semibold text-ink-secondary">
                                                        Review &amp; Approval {isAdmin ? '(Admin Authorized)' : '(Authorized non-requester Team Lead/Reviewer required — self-approval disabled)'}
                                                    </div>
                                                    <Input
                                                        label="Review comments"
                                                        value={reviewComments}
                                                        onChange={e => setReviewComments(e.target.value)}
                                                        placeholder="Review comments..."
                                                    />
                                                    <div className="flex flex-wrap gap-2">
                                                        <Button className="min-h-[44px]" onClick={() => handleReview(selectedChange.id, 'APPROVED')}>
                                                            <Icon name="checkCircle" className="w-4 h-4" />
                                                            <span>Approve &amp; Apply to Planning</span>
                                                        </Button>
                                                        <Button variant="danger" className="min-h-[44px]" onClick={() => setConfirmRejectChangeId(selectedChange.id)}>
                                                            <Icon name="x" className="w-4 h-4" />
                                                            <span>Reject Change</span>
                                                        </Button>
                                                    </div>
                                                </div>
                                            )}
                                        </CardBody>
                                    </Card>
                                )}
                            </div>
                        </div>
                    )}

                    {activeTab === 'history' && (
                        <Card>
                            <CardHeader>
                                <CardTitle>Audit &amp; Version History</CardTitle>
                            </CardHeader>
                            <CardBody>
                                {history.length === 0 ? (
                                    <EmptyState
                                        icon="clock"
                                        title="No version history yet"
                                        description="Approved and audited requirement revisions will appear here."
                                    />
                                ) : (
                                    <ul className="space-y-3">
                                        {history.map(h => (
                                            <li key={h.id} className="p-3.5 bg-surface-secondary rounded-card border border-border text-sm">
                                                <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-ink-secondary mb-1">
                                                    <span>
                                                        <span className="font-bold text-primary">{h.actionType}</span> · v{h.versionNumber} · @{h.actorUsername} ({h.actorRole})
                                                    </span>
                                                    <span>{h.createdAt ? new Date(h.createdAt).toLocaleString() : ''}</span>
                                                </div>
                                                <div className="font-semibold text-ink-primary">{h.requirementTitle}</div>
                                                <p className="text-xs text-ink-secondary mt-1">{h.notes}</p>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </CardBody>
                        </Card>
                    )}
                </>
            )}
        </div>
    );
}
