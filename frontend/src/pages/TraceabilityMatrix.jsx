import React, { useState, useEffect, useCallback, useContext } from 'react';
import traceabilityService from '../services/traceabilityService';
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
    ChartWrapper,
    ConfirmDialog,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    KpiCard,
    PageHeader,
    Select,
    SkeletonTable,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
    Tabs,
    Textarea,
} from '../components/ui';

const STATUS_VARIANT = {
    FULLY_TRACED_VERIFIED: 'success',
    FULLY_TRACED_UNVERIFIED: 'info',
    IMPLEMENTED_UNTESTED: 'warning',
    DESIGNED_ONLY: 'warning',
    NOT_DESIGNED: 'danger',
};

export default function TraceabilityMatrix({ embedded = false }) {
    const { user } = useContext(AuthContext);
    const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
    const selectedProjectId = activeProjectId ? String(activeProjectId) : '';
    const [summary, setSummary] = useState(null);
    const [activeTab, setActiveTab] = useState('matrix');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    // Table filters
    const [matrixQuery, setMatrixQuery] = useState('');
    const [matrixStatus, setMatrixStatus] = useState('ALL');
    const [linkToDelete, setLinkToDelete] = useState(null);

    const [reqForm, setReqForm] = useState({ title: '', requirementText: '', priority: 'HIGH', complexityLevel: 'MEDIUM' });
    const [desForm, setDesForm] = useState({ title: '', componentType: 'ARCHITECTURE', referencePath: '' });
    const [impForm, setImpForm] = useState({ title: '', artifactType: 'CONTROLLER', fileOrClassRef: '' });
    const [tstForm, setTstForm] = useState({ title: '', testType: 'INTEGRATION', testReference: '', executionStatus: 'PASSED' });
    const [linkForm, setLinkForm] = useState({ sourceType: 'REQUIREMENT', sourceId: '', targetType: 'DESIGN', targetId: '', isVerified: true });

    const loadSummary = useCallback(async (pid) => {
        if (!pid) return;
        setLoading(true);
        setError('');
        try {
            const res = await traceabilityService.getSummary(pid);
            setSummary(res.data);
        } catch (e) {
            setError('Failed to load traceability matrix: ' + (e.response?.data?.message || e.message));
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        setSummary(null);
        if (activeProjectId) {
            loadSummary(activeProjectId);
        }
    }, [activeProjectId, loadSummary]);

    const handleProjectChange = (pid) => {
        setActiveProjectId(pid);
    };

    const handleCreate = async (fn, resetFn, label) => {
        setError('');
        setSuccess('');
        try {
            await fn();
            setSuccess(`${label} updated.`);
            resetFn();
            await loadSummary(selectedProjectId);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const getSourceOptions = () => {
        if (!summary) return [];
        if (linkForm.sourceType === 'REQUIREMENT') return (summary.requirements || []).map(r => ({ id: r.id, label: `${r.reqCode}: ${r.title}` }));
        if (linkForm.sourceType === 'DESIGN') return (summary.designItems || []).map(d => ({ id: d.id, label: `${d.designCode}: ${d.title}` }));
        if (linkForm.sourceType === 'IMPLEMENTATION') return (summary.implItems || []).map(i => ({ id: i.id, label: `${i.implCode}: ${i.title}` }));
        return [];
    };

    const getTargetOptions = () => {
        if (!summary) return [];
        if (linkForm.targetType === 'DESIGN') return (summary.designItems || []).map(d => ({ id: d.id, label: `${d.designCode}: ${d.title}` }));
        if (linkForm.targetType === 'IMPLEMENTATION') return (summary.implItems || []).map(i => ({ id: i.id, label: `${i.implCode}: ${i.title}` }));
        if (linkForm.targetType === 'TEST') return (summary.testItems || []).map(t => ({ id: t.id, label: `${t.testCode}: ${t.title}` }));
        return [];
    };

    const handleSourceTypeChange = (st) => {
        const defaultTarget = st === 'REQUIREMENT' ? 'DESIGN' : st === 'DESIGN' ? 'IMPLEMENTATION' : 'TEST';
        setLinkForm({ sourceType: st, sourceId: '', targetType: defaultTarget, targetId: '', isVerified: true });
    };

    const tabsConfig = [
        { key: 'matrix', label: 'Traceability Matrix', icon: 'layers' },
        { key: 'artifacts', label: 'Manage Artifacts & Links', icon: 'plus' },
        { key: 'gaps', label: 'Orphan & Gap Analysis', icon: 'alertTriangle' },
    ];

    const filteredMatrix = (summary?.matrix || []).filter((row) => {
        const matchesStatus = matrixStatus === 'ALL' || row.completionStatus === matrixStatus;
        const q = matrixQuery.trim().toLowerCase();
        const matchesQuery =
            !q ||
            row.reqCode?.toLowerCase().includes(q) ||
            row.requirementTitle?.toLowerCase().includes(q);
        return matchesStatus && matchesQuery;
    });

    return (
        <div className={embedded ? 'space-y-6' : 'max-w-7xl mx-auto space-y-6 pb-12'}>
            <ConfirmDialog
                open={Boolean(linkToDelete)}
                onClose={() => setLinkToDelete(null)}
                onConfirm={() =>
                    handleCreate(
                        () => traceabilityService.deleteLink(linkToDelete.id),
                        () => setLinkToDelete(null),
                        'Link deletion',
                    )
                }
                title="Delete traceability link?"
                description={
                    linkToDelete
                        ? `Remove traceability link from "${linkToDelete.sourceLabel}" to "${linkToDelete.targetLabel}"? Coverage percentages will recalculate.`
                        : ''
                }
                confirmLabel="Delete Link"
            />

            {!embedded && (
                <PageHeader
                    eyebrow="Finish Stage"
                    icon="link"
                    title="Requirement-Design-Implementation Traceability"
                    description="Maintain bidirectional Requirement → Design → Implementation → Test links, inspect real coverage, and detect orphan or missing artifacts."
                    actions={
                        <div className="bg-surface-secondary rounded-card p-3.5 border border-border min-w-[260px]">
                            <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
                        </div>
                    }
                />
            )}

            {error && <ErrorState message={error} onRetry={selectedProjectId ? () => loadSummary(selectedProjectId) : undefined} />}
            {success && (
                <div role="status" className="p-3.5 bg-success-bg border border-success/30 text-success-fg rounded-card text-sm font-medium">
                    {success}
                </div>
            )}

            {!selectedProjectId && !loadingProjects && user?.role === 'STUDENT' && <EmptyProjectState />}

            {loading && <SkeletonTable rows={4} cols={5} />}

            {summary && (
                <>
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                            <div className="min-w-0 space-y-1">
                                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                    <Icon name="link" className="w-3.5 h-3.5 text-accent" />
                                    <span>Traceability Matrix Telemetry</span>
                                </span>
                                <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark mt-1.5">
                                    End-to-End Requirement Coverage
                                </h2>
                                <p className="text-xs sm:text-sm text-ink-secondary-on-dark">
                                    Bidirectional mapping across Requirement → Design → Implementation → Test artifacts.
                                </p>
                            </div>
                            <div className="grid grid-cols-2 gap-3 shrink-0">
                                <div className="px-4 py-2.5 rounded-card bg-sidebar-hover border border-white/10 text-center">
                                    <div className="text-xl font-extrabold text-ink-on-dark tabular-nums">
                                        {summary.insufficientData ? 'Not available' : `${summary.overallTraceabilityCoveragePercentage}%`}
                                    </div>
                                    <div className="text-[11px] text-ink-secondary-on-dark">Overall Coverage</div>
                                </div>
                                <div className="px-4 py-2.5 rounded-card bg-sidebar-hover border border-white/10 text-center">
                                    <div className="text-xl font-extrabold text-success tabular-nums">
                                        {summary.insufficientData ? 'Not available' : `${summary.verifiedTraceabilityCoveragePercentage ?? 0}%`}
                                    </div>
                                    <div className="text-[11px] text-ink-secondary-on-dark">Verified Coverage</div>
                                </div>
                            </div>
                        </div>
                    </section>

                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
                        <KpiCard
                            icon="link"
                            label="Coverage"
                            value={summary.insufficientData ? 'Not available' : `${summary.overallTraceabilityCoveragePercentage}%`}
                            sub="All traced links"
                            tone="primary"
                        />
                        <KpiCard
                            icon="checkCircle"
                            label="Verified"
                            value={summary.insufficientData ? 'Not available' : `${summary.verifiedTraceabilityCoveragePercentage ?? 0}%`}
                            sub="Verified end-to-end"
                            tone="success"
                        />
                        <KpiCard
                            icon="clipboardCheck"
                            label="Traced Reqs"
                            value={`${summary.fullyTracedRequirementsCount} / ${summary.totalRequirementsCount}`}
                            sub={`${summary.verifiedTracedRequirementsCount} verified`}
                            tone="info"
                        />
                        <KpiCard
                            icon="alertTriangle"
                            label="Missing Links"
                            value={`${summary.missingDesignLinksCount}·${summary.missingImplLinksCount}·${summary.missingTestLinksCount}`}
                            sub="Design · Impl · Test"
                            tone="warning"
                        />
                        <KpiCard
                            icon="shield"
                            label="Unverified Links"
                            value={summary.unverifiedLinksCount}
                            sub="Pending verification"
                            tone="neutral"
                        />
                    </div>

                    {!summary.insufficientData && summary.totalRequirementsCount > 0 && (
                        <ChartWrapper
                            title="Traceability Completeness Breakdown"
                            subtitle="Measured percentage of requirements linked through implementation and test verification"
                            items={[
                                { label: 'Overall Coverage', value: Math.round(summary.overallTraceabilityCoveragePercentage || 0), text: `${summary.overallTraceabilityCoveragePercentage}%`, tone: 'primary' },
                                { label: 'Verified Coverage', value: Math.round(summary.verifiedTraceabilityCoveragePercentage || 0), text: `${summary.verifiedTraceabilityCoveragePercentage ?? 0}%`, tone: 'success' },
                            ]}
                            valueSuffix="%"
                            ariaLabel="Traceability coverage comparison"
                        />
                    )}

                    <Tabs tabs={tabsConfig} activeKey={activeTab} onChange={setActiveTab} ariaLabel="Traceability views" />

                    {activeTab === 'matrix' && (
                        <Card>
                            <CardHeader
                                actions={
                                    (summary.matrix || []).length > 0 ? (
                                        <div className="flex flex-wrap gap-2">
                                            <Input
                                                type="search"
                                                aria-label="Search requirements"
                                                placeholder="Search req ID or title..."
                                                value={matrixQuery}
                                                onChange={(e) => setMatrixQuery(e.target.value)}
                                                containerClassName="w-full sm:w-48"
                                            />
                                            <Select
                                                aria-label="Filter matrix status"
                                                value={matrixStatus}
                                                onChange={(e) => setMatrixStatus(e.target.value)}
                                                containerClassName="w-full sm:w-48"
                                            >
                                                <option value="ALL">All statuses</option>
                                                <option value="FULLY_TRACED_VERIFIED">Fully Traced (Verified)</option>
                                                <option value="FULLY_TRACED_UNVERIFIED">Fully Traced (Unverified)</option>
                                                <option value="IMPLEMENTED_UNTESTED">Implemented Untested</option>
                                                <option value="DESIGNED_ONLY">Designed Only</option>
                                                <option value="NOT_DESIGNED">Not Designed</option>
                                            </Select>
                                        </div>
                                    ) : null
                                }
                            >
                                <CardTitle>Requirement Traceability Matrix</CardTitle>
                            </CardHeader>
                            <CardBody>
                                <Table stackOnMobile ariaLabel="Requirement traceability matrix">
                                    <TableHead>
                                        <TableRow>
                                            <TableHeader>Req ID</TableHeader>
                                            <TableHeader>Requirement</TableHeader>
                                            <TableHeader>Design Reference</TableHeader>
                                            <TableHeader>Implementation Reference</TableHeader>
                                            <TableHeader>Test Reference</TableHeader>
                                            <TableHeader>Status</TableHeader>
                                        </TableRow>
                                    </TableHead>
                                    <TableBody>
                                        {filteredMatrix.length === 0 ? (
                                            <TableRow>
                                                <TableCell colSpan={6} className="p-8 text-center text-ink-muted-text">
                                                    {(summary.matrix || []).length === 0
                                                        ? 'No requirements defined yet. Add one in "Manage Artifacts & Links".'
                                                        : 'No requirements match your search or status filter.'}
                                                </TableCell>
                                            </TableRow>
                                        ) : filteredMatrix.map(row => (
                                            <TableRow key={row.requirementId} className="text-sm sm:text-xs">
                                                <TableCell label="Req ID" className="font-mono font-bold text-primary whitespace-nowrap">{row.reqCode}</TableCell>
                                                <TableCell label="Requirement" className="font-medium text-ink-primary break-words max-w-xs">{row.requirementTitle}</TableCell>
                                                <TableCell label="Design Reference" className="text-ink-secondary break-words">
                                                    {row.designReferences.length > 0 ? row.designReferences.join(', ') : <span className="text-danger-fg font-medium">Missing Design Link</span>}
                                                </TableCell>
                                                <TableCell label="Implementation Reference" className="text-ink-secondary break-words">
                                                    {row.implementationReferences.length > 0 ? row.implementationReferences.join(', ') : <span className="text-danger-fg font-medium">Missing Impl Link</span>}
                                                </TableCell>
                                                <TableCell label="Test Reference" className="text-ink-secondary break-words">
                                                    {row.testReferences.length > 0 ? row.testReferences.join(', ') : <span className="text-warning-fg font-medium">Missing Test Link</span>}
                                                </TableCell>
                                                <TableCell label="Status">
                                                    <Badge size="sm" variant={STATUS_VARIANT[row.completionStatus] || 'neutral'}>
                                                        {row.completionStatus}
                                                    </Badge>
                                                </TableCell>
                                            </TableRow>
                                        ))}
                                    </TableBody>
                                </Table>
                            </CardBody>
                        </Card>
                    )}

                    {activeTab === 'artifacts' && (
                        <div className="space-y-6">
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <Card padding="md" className="space-y-3">
                                    <h3 className="font-semibold text-sm text-ink-primary">1. Add Requirement</h3>
                                    <Input
                                        label="Title"
                                        value={reqForm.title}
                                        onChange={e => setReqForm(f => ({ ...f, title: e.target.value }))}
                                        placeholder="e.g., Student Registration"
                                    />
                                    <Textarea
                                        label="Specification"
                                        rows={2}
                                        value={reqForm.requirementText}
                                        onChange={e => setReqForm(f => ({ ...f, requirementText: e.target.value }))}
                                        placeholder="Requirement specification..."
                                    />
                                    <Button
                                        size="md"
                                        className="min-h-[44px]"
                                        onClick={() =>
                                            handleCreate(
                                                () => traceabilityService.createRequirement(selectedProjectId, reqForm),
                                                () => setReqForm({ title: '', requirementText: '', priority: 'HIGH', complexityLevel: 'MEDIUM' }),
                                                'Requirement',
                                            )
                                        }
                                    >
                                        <Icon name="plus" className="w-3.5 h-3.5" />
                                        <span>Add Requirement</span>
                                    </Button>
                                </Card>

                                <Card padding="md" className="space-y-3">
                                    <h3 className="font-semibold text-sm text-ink-primary">2. Add Design Component</h3>
                                    <Input
                                        label="Title"
                                        value={desForm.title}
                                        onChange={e => setDesForm(f => ({ ...f, title: e.target.value }))}
                                        placeholder="e.g., Authentication Design"
                                    />
                                    <Input
                                        label="Design doc / diagram reference"
                                        value={desForm.referencePath}
                                        onChange={e => setDesForm(f => ({ ...f, referencePath: e.target.value }))}
                                        placeholder="docs/architecture.md#auth"
                                    />
                                    <Button
                                        size="md"
                                        className="min-h-[44px]"
                                        onClick={() =>
                                            handleCreate(
                                                () => traceabilityService.createDesignItem(selectedProjectId, desForm),
                                                () => setDesForm({ title: '', componentType: 'ARCHITECTURE', referencePath: '' }),
                                                'Design component',
                                            )
                                        }
                                    >
                                        <Icon name="plus" className="w-3.5 h-3.5" />
                                        <span>Add Design</span>
                                    </Button>
                                </Card>

                                <Card padding="md" className="space-y-3">
                                    <h3 className="font-semibold text-sm text-ink-primary">3. Add Implementation Artifact</h3>
                                    <Input
                                        label="Title"
                                        value={impForm.title}
                                        onChange={e => setImpForm(f => ({ ...f, title: e.target.value }))}
                                        placeholder="e.g., AuthController"
                                    />
                                    <Input
                                        label="Class / File / API path"
                                        required
                                        value={impForm.fileOrClassRef}
                                        onChange={e => setImpForm(f => ({ ...f, fileOrClassRef: e.target.value }))}
                                        placeholder="src/controller/AuthController.java"
                                    />
                                    <Button
                                        size="md"
                                        className="min-h-[44px]"
                                        onClick={() =>
                                            handleCreate(
                                                () => traceabilityService.createImplItem(selectedProjectId, impForm),
                                                () => setImpForm({ title: '', artifactType: 'CONTROLLER', fileOrClassRef: '' }),
                                                'Implementation',
                                            )
                                        }
                                    >
                                        <Icon name="plus" className="w-3.5 h-3.5" />
                                        <span>Add Implementation</span>
                                    </Button>
                                </Card>

                                <Card padding="md" className="space-y-3">
                                    <h3 className="font-semibold text-sm text-ink-primary">4. Add Test Case</h3>
                                    <Input
                                        label="Test Title"
                                        value={tstForm.title}
                                        onChange={e => setTstForm(f => ({ ...f, title: e.target.value }))}
                                        placeholder="e.g., Registration Integration Test"
                                    />
                                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                                        <Input
                                            label="Test Reference"
                                            required
                                            value={tstForm.testReference}
                                            onChange={e => setTstForm(f => ({ ...f, testReference: e.target.value }))}
                                            placeholder="AuthControllerTest"
                                            containerClassName="sm:col-span-2"
                                        />
                                        <Select
                                            label="Result"
                                            value={tstForm.executionStatus}
                                            onChange={e => setTstForm(f => ({ ...f, executionStatus: e.target.value }))}
                                        >
                                            <option value="NOT_RUN">NOT_RUN</option>
                                            <option value="PASSED">PASSED</option>
                                            <option value="FAILED">FAILED</option>
                                        </Select>
                                    </div>
                                    <Button
                                        size="md"
                                        className="min-h-[44px]"
                                        onClick={() =>
                                            handleCreate(
                                                () => traceabilityService.createTestItem(selectedProjectId, tstForm),
                                                () => setTstForm({ title: '', testType: 'INTEGRATION', testReference: '', executionStatus: 'PASSED' }),
                                                'Test case',
                                            )
                                        }
                                    >
                                        <Icon name="plus" className="w-3.5 h-3.5" />
                                        <span>Add Test</span>
                                    </Button>
                                </Card>
                            </div>

                            <Card padding="md" className="space-y-4">
                                <h3 className="font-semibold text-ink-primary">Create Bidirectional Traceability Link</h3>
                                <div className="grid grid-cols-1 md:grid-cols-5 gap-3 items-end">
                                    <Select label="Source Type" value={linkForm.sourceType} onChange={e => handleSourceTypeChange(e.target.value)}>
                                        <option value="REQUIREMENT">REQUIREMENT</option>
                                        <option value="DESIGN">DESIGN</option>
                                        <option value="IMPLEMENTATION">IMPLEMENTATION</option>
                                    </Select>
                                    <Select label="Source Item" value={linkForm.sourceId} onChange={e => setLinkForm(f => ({ ...f, sourceId: e.target.value }))}>
                                        <option value="">Select source...</option>
                                        {getSourceOptions().map(o => <option key={o.id} value={o.id}>{o.label}</option>)}
                                    </Select>
                                    <Select label="Target Type" value={linkForm.targetType} onChange={e => setLinkForm(f => ({ ...f, targetType: e.target.value, targetId: '' }))}>
                                        {linkForm.sourceType === 'REQUIREMENT' && <><option value="DESIGN">DESIGN</option><option value="IMPLEMENTATION">IMPLEMENTATION</option></>}
                                        {linkForm.sourceType === 'DESIGN' && <option value="IMPLEMENTATION">IMPLEMENTATION</option>}
                                        {linkForm.sourceType === 'IMPLEMENTATION' && <option value="TEST">TEST</option>}
                                    </Select>
                                    <Select label="Target Item" value={linkForm.targetId} onChange={e => setLinkForm(f => ({ ...f, targetId: e.target.value }))}>
                                        <option value="">Select target...</option>
                                        {getTargetOptions().map(o => <option key={o.id} value={o.id}>{o.label}</option>)}
                                    </Select>
                                    <Button
                                        className="min-h-[44px]"
                                        onClick={() =>
                                            handleCreate(
                                                () =>
                                                    traceabilityService.createLink(selectedProjectId, {
                                                        sourceType: linkForm.sourceType,
                                                        sourceId: Number(linkForm.sourceId),
                                                        targetType: linkForm.targetType,
                                                        targetId: Number(linkForm.targetId),
                                                        isVerified: linkForm.isVerified,
                                                    }),
                                                () => setLinkForm(f => ({ ...f, sourceId: '', targetId: '' })),
                                                'Traceability link',
                                            )
                                        }
                                    >
                                        <Icon name="link" className="w-4 h-4" />
                                        <span>Link Artifacts</span>
                                    </Button>
                                </div>

                                {(summary.links || []).length > 0 && (
                                    <div className="pt-4 border-t border-divider space-y-2">
                                        <div className="text-xs font-semibold text-ink-secondary uppercase">Existing Traceability Links</div>
                                        {summary.links.map(l => (
                                            <div key={l.id} className="flex flex-wrap items-center justify-between gap-2 p-3 bg-surface-secondary border border-border rounded-card text-xs">
                                                <span>
                                                    <span className="font-semibold text-ink-primary">{l.sourceLabel}</span> →{' '}
                                                    <span className="font-semibold text-ink-primary">{l.targetLabel}</span>
                                                </span>
                                                <div className="flex flex-wrap items-center gap-2">
                                                    <Button
                                                        size="md"
                                                        className="min-h-[44px] sm:min-h-[34px]"
                                                        variant={l.isVerified ? 'secondary' : 'outline'}
                                                        onClick={() =>
                                                            handleCreate(
                                                                () => traceabilityService.verifyLink(l.id, !l.isVerified),
                                                                () => {},
                                                                'Link verification',
                                                            )
                                                        }
                                                    >
                                                        {l.isVerified && <Icon name="checkCircle" className="w-3.5 h-3.5 text-success-fg" />}
                                                        <span>{l.isVerified ? 'Verified' : 'Mark Verified'}</span>
                                                    </Button>
                                                    <Button
                                                        size="md"
                                                        className="min-h-[44px] sm:min-h-[34px]"
                                                        variant="danger-outline"
                                                        onClick={() => setLinkToDelete(l)}
                                                    >
                                                        Delete
                                                    </Button>
                                                </div>
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </Card>
                        </div>
                    )}

                    {activeTab === 'gaps' && (
                        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                            {[
                                {
                                    title: `Requirements Without Implementation (${summary.requirementsWithoutImplementation?.length || 0})`,
                                    tone: 'text-danger-fg',
                                    items: summary.requirementsWithoutImplementation || [],
                                    empty: 'All requirements implemented.',
                                },
                                {
                                    title: `Orphan Design Components (${summary.orphanDesignComponents?.length || 0})`,
                                    tone: 'text-primary',
                                    items: summary.orphanDesignComponents || [],
                                    empty: 'All design items linked R→D→I.',
                                },
                                {
                                    title: `Untested Implementation Components (${summary.untestedImplementationComponents?.length || 0})`,
                                    tone: 'text-warning-fg',
                                    items: summary.untestedImplementationComponents || [],
                                    empty: 'All code components have test links.',
                                },
                                {
                                    title: `Unmapped Test Cases (${summary.unmappedTestCases?.length || 0})`,
                                    tone: 'text-ink-primary',
                                    items: summary.unmappedTestCases || [],
                                    empty: 'All test cases map cleanly.',
                                },
                            ].map((box) => (
                                <Card key={box.title} padding="md">
                                    <h3 className={`font-semibold text-sm mb-2 ${box.tone}`}>{box.title}</h3>
                                    <ul className="text-xs text-ink-secondary space-y-1 list-disc list-inside">
                                        {box.items.length === 0
                                            ? <li className="list-none text-success-fg font-medium">{box.empty}</li>
                                            : box.items.map((r, i) => <li key={i}>{r}</li>)}
                                    </ul>
                                </Card>
                            ))}
                        </div>
                    )}
                </>
            )}
        </div>
    );
}
