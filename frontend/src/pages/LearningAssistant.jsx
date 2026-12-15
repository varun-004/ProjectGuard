import React, { useState, useEffect, useCallback } from 'react';
import learningService from '../services/learningService';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker from '../components/ProjectPicker';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    PageHeader,
    Select,
    SkeletonCard,
} from '../components/ui';

const STATUS_VARIANTS = {
    NOT_STARTED: 'neutral',
    IN_PROGRESS: 'info',
    COMPLETED: 'success',
};

const PRIORITY_VARIANTS = {
    CRITICAL: 'danger',
    HIGH: 'warning',
    MEDIUM: 'info',
    LOW: 'success',
};

export default function LearningAssistant({ embedded = false }) {
    const { activeProjectId } = useActiveProject();
    const [paths, setPaths] = useState([]);
    const [selectedPath, setSelectedPath] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');
    const [generating, setGenerating] = useState(false);
    const [adapting, setAdapting] = useState(false);

    const [genForm, setGenForm] = useState({
        projectId: activeProjectId ? String(activeProjectId) : '',
        dailyStudyHours: 1.5,
    });
    const [scoreInputs, setScoreInputs] = useState({});
    const [itemStatusFilter, setItemStatusFilter] = useState('ALL');
    const [itemPriorityFilter, setItemPriorityFilter] = useState('ALL');

    const loadPaths = useCallback(async () => {
        setLoading(true);
        try {
            const res = await learningService.getMyLearningPaths();
            setPaths(res.data || []);
        } catch (e) {
            setError('Failed to load learning paths: ' + (e.response?.data?.message || e.message));
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadPaths();
    }, [loadPaths]);

    const handleGenerate = async (e) => {
        e.preventDefault();
        setError('');
        setSuccess('');
        setGenerating(true);
        try {
            const payload = {
                projectId: genForm.projectId ? parseInt(genForm.projectId, 10) : null,
                dailyStudyHours: genForm.dailyStudyHours ? parseFloat(genForm.dailyStudyHours) : 1.5,
            };
            const res = await learningService.generateLearningPath(payload);
            setSuccess('Personalized learning path generated.');
            await loadPaths();
            setSelectedPath(res.data);
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        } finally {
            setGenerating(false);
        }
    };

    const handleAdapt = async () => {
        if (!selectedPath) return;
        setError('');
        setSuccess('');
        setAdapting(true);
        try {
            const res = await learningService.adaptLearningPath(selectedPath.id);
            setSuccess('Learning path adapted to your latest skills, assessments, and progress.');
            setSelectedPath(res.data);
            await loadPaths();
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        } finally {
            setAdapting(false);
        }
    };

    const handleUpdateItem = async (itemId, status, postLearningAssessmentScore = null) => {
        setError('');
        setSuccess('');
        try {
            const payload = { status };
            if (postLearningAssessmentScore !== null && postLearningAssessmentScore !== '') {
                payload.postLearningAssessmentScore = Number(postLearningAssessmentScore);
            }
            const res = await learningService.updateLearningItem(itemId, payload);
            setSelectedPath(res.data);
            await loadPaths();
            setSuccess('Learning progress saved.');
        } catch (e) {
            setError(e.response?.data?.message || e.message);
        }
    };

    const completedItems = selectedPath?.items?.filter(i => i.status === 'COMPLETED').length ?? 0;
    const totalItems = selectedPath?.items?.length ?? 0;
    const progressPct = selectedPath?.completionPercentage ?? (totalItems > 0 ? Math.round((completedItems / totalItems) * 100) : 0);

    return (
        <div className={embedded ? 'space-y-4' : 'max-w-7xl mx-auto space-y-6'}>
            {!embedded && (
                <PageHeader
                    eyebrow="Plan Stage"
                    icon="bookOpen"
                    title="Intelligent Learning Assistant"
                    description="Personalized learning paths derived from your student profile, assessments, skill gaps, and project technology stack."
                />
            )}

            {error && <ErrorState message={error} onRetry={loadPaths} />}
            {success && (
                <div role="status" className="p-3.5 bg-success-bg border border-success/30 text-success-fg rounded-card text-sm font-medium">
                    {success}
                </div>
            )}

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-1 space-y-4">
                    <Card>
                        <CardHeader>
                            <CardTitle>Generate Learning Path</CardTitle>
                        </CardHeader>
                        <CardBody className="space-y-3">
                            <form onSubmit={handleGenerate} className="space-y-3">
                                <ProjectPicker
                                    label="Project (optional)"
                                    allowEmpty
                                    emptyLabel="General (profile & assessment gaps)"
                                    updateContext={false}
                                    value={genForm.projectId}
                                    onChange={(pid) => setGenForm(f => ({ ...f, projectId: pid ? String(pid) : '' }))}
                                />
                                <Input
                                    label="Daily Study Hours Budget"
                                    type="number"
                                    step="0.5"
                                    min={0.5}
                                    max={8}
                                    value={genForm.dailyStudyHours}
                                    onChange={e => setGenForm(f => ({ ...f, dailyStudyHours: e.target.value }))}
                                />
                                <Button type="submit" loading={generating} className="w-full min-h-[44px]">
                                    <Icon name="sparkles" className="w-4 h-4" />
                                    <span>{generating ? 'Generating...' : 'Generate Learning Path'}</span>
                                </Button>
                            </form>
                            <p className="text-sm sm:text-xs text-ink-muted-text">
                                Uses rule-based analysis of your real skills, assessments, Tech Stack Check, and roadmap unless an external AI provider is explicitly configured.
                            </p>
                        </CardBody>
                    </Card>

                    <Card>
                        <CardHeader>
                            <CardTitle>My Learning Paths</CardTitle>
                        </CardHeader>
                        <CardBody>
                            {loading ? (
                                <SkeletonCard lines={3} />
                            ) : paths.length === 0 ? (
                                <EmptyState
                                    icon="bookOpen"
                                    title="No paths yet"
                                    description="Generate a personalized learning path above."
                                />
                            ) : (
                                <ul className="space-y-2">
                                    {paths.map(p => {
                                        const active = selectedPath?.id === p.id;
                                        return (
                                            <li key={p.id}>
                                                <button
                                                    type="button"
                                                    onClick={() => setSelectedPath(p)}
                                                    className={`w-full text-left p-3 rounded-card border transition-colors cursor-pointer ${
                                                        active
                                                            ? 'border-primary bg-accent-soft/70'
                                                            : 'border-border hover:border-primary/40 hover:bg-surface-secondary'
                                                    }`}
                                                >
                                                    <div className="text-sm font-semibold text-ink-primary truncate">
                                                        {p.title || `Path #${p.id}`}
                                                    </div>
                                                    <div className="text-xs text-ink-secondary mt-0.5">
                                                        {p.completionPercentage ?? 0}% complete · {p.completedHours ?? 0}/{p.totalEstimatedHours ?? 0}h · {p.items?.length ?? 0} items
                                                    </div>
                                                    <div className="text-xs text-ink-muted-text mt-1 inline-flex items-center gap-1">
                                                        <Icon name={p.aiProviderUsed ? 'cpu' : 'clipboardCheck'} className="w-3.5 h-3.5" />
                                                        <span>{p.aiProviderUsed ? 'AI Provider' : 'Rule-Based Engine'} ({p.generationSource})</span>
                                                    </div>
                                                </button>
                                            </li>
                                        );
                                    })}
                                </ul>
                            )}
                        </CardBody>
                    </Card>
                </div>

                <div className="lg:col-span-2">
                    {!selectedPath ? (
                        <EmptyState
                            icon="bookOpen"
                            title="No learning path selected"
                            description="Select an existing path on the left or generate a new one to view scheduled topics, resources, and skill-improvement milestones."
                        />
                    ) : (
                        <div className="space-y-4">
                            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                                <div className="flex flex-wrap items-start justify-between gap-4 mb-4">
                                    <div className="space-y-1.5 min-w-0 flex-1">
                                        <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                            <Icon name={selectedPath.aiProviderUsed ? 'cpu' : 'clipboardCheck'} className="w-3.5 h-3.5 text-accent" />
                                            <span>{selectedPath.aiProviderUsed ? 'AI-Generated' : 'Rule-Based Transparent Analysis'} · Source: {selectedPath.generationSource}</span>
                                        </span>
                                        <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark break-words">
                                            {selectedPath.title || `Learning Path #${selectedPath.id}`}
                                        </h2>
                                        {selectedPath.projectTitle && (
                                            <div className="text-xs font-medium text-ink-secondary-on-dark break-words">
                                                Project: {selectedPath.projectTitle}
                                            </div>
                                        )}
                                        {selectedPath.summary && (
                                            <p className="text-sm text-ink-secondary-on-dark break-words">{selectedPath.summary}</p>
                                        )}
                                    </div>
                                    <button
                                        type="button"
                                        onClick={handleAdapt}
                                        disabled={adapting}
                                        className="inline-flex items-center justify-center gap-1.5 min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm sm:text-xs font-semibold transition-colors cursor-pointer shrink-0 disabled:opacity-50"
                                    >
                                        <Icon name="refresh" className="w-3.5 h-3.5" />
                                        <span>{adapting ? 'Adapting...' : 'Adapt to Progress'}</span>
                                    </button>
                                </div>

                                <div>
                                    <div className="flex justify-between text-xs text-ink-secondary-on-dark mb-1.5 font-medium">
                                        <span>
                                            {completedItems} of {totalItems} milestones completed · {selectedPath.completedHours ?? 0} / {selectedPath.totalEstimatedHours ?? 0} hrs
                                        </span>
                                        <span className="font-bold text-ink-on-dark tabular-nums">{progressPct}%</span>
                                    </div>
                                    <div className="w-full bg-sidebar-hover rounded-full h-2.5 overflow-hidden border border-white/10">
                                        <div
                                            className="bg-success h-2.5 rounded-full transition-all"
                                            style={{ width: `${Math.min(100, progressPct)}%` }}
                                        />
                                    </div>
                                </div>
                            </section>

                            <Card>
                                <CardHeader
                                    actions={
                                        selectedPath.items?.length > 0 ? (
                                            <div className="flex flex-col sm:flex-row gap-2 w-full sm:w-auto">
                                                <Select
                                                    aria-label="Filter topics by status"
                                                    value={itemStatusFilter}
                                                    onChange={(e) => setItemStatusFilter(e.target.value)}
                                                    containerClassName="w-full sm:w-36"
                                                >
                                                    <option value="ALL">All Statuses</option>
                                                    <option value="NOT_STARTED">Not Started</option>
                                                    <option value="IN_PROGRESS">In Progress</option>
                                                    <option value="COMPLETED">Completed</option>
                                                </Select>
                                                <Select
                                                    aria-label="Filter topics by priority"
                                                    value={itemPriorityFilter}
                                                    onChange={(e) => setItemPriorityFilter(e.target.value)}
                                                    containerClassName="w-full sm:w-36"
                                                >
                                                    <option value="ALL">All Priorities</option>
                                                    <option value="CRITICAL">Critical</option>
                                                    <option value="HIGH">High</option>
                                                    <option value="MEDIUM">Medium</option>
                                                    <option value="LOW">Low</option>
                                                </Select>
                                            </div>
                                        ) : null
                                    }
                                >
                                    <CardTitle>Scheduled Learning Topics &amp; Milestones</CardTitle>
                                </CardHeader>
                                <CardBody>
                                    {(() => {
                                        const visibleItems = (selectedPath.items || []).filter((item) => {
                                            if (itemStatusFilter !== 'ALL' && item.status !== itemStatusFilter) return false;
                                            if (itemPriorityFilter !== 'ALL' && item.priority !== itemPriorityFilter) return false;
                                            return true;
                                        });
                                        if (!selectedPath.items || selectedPath.items.length === 0) {
                                            return (
                                                <EmptyState
                                                    icon="target"
                                                    title="No items in this path"
                                                    description="Try adapting or regenerating the learning path for updated skills."
                                                />
                                            );
                                        }
                                        if (visibleItems.length === 0) {
                                            return (
                                                <EmptyState
                                                    icon="target"
                                                    title="No matching learning topics"
                                                    description="Clear the status or priority filters to view all topics."
                                                    actionLabel="Reset Filters"
                                                    onAction={() => {
                                                        setItemStatusFilter('ALL');
                                                        setItemPriorityFilter('ALL');
                                                    }}
                                                />
                                            );
                                        }
                                        return (
                                        <ul className="space-y-3">
                                            {visibleItems.map(item => (
                                                <li
                                                    key={item.id}
                                                    className={`p-4 rounded-card border transition-colors ${
                                                        item.status === 'COMPLETED'
                                                            ? 'border-success/30 bg-success-bg/50'
                                                            : 'border-border bg-surface'
                                                    }`}
                                                >
                                                    <div className="flex flex-wrap items-start justify-between gap-4">
                                                        <div className="flex-1 min-w-0 space-y-2">
                                                            <div className="flex items-center gap-2 flex-wrap">
                                                                <span className="text-sm font-semibold text-ink-primary break-words">{item.topicTitle}</span>
                                                                {item.skillName && <Badge size="sm" variant="primary">{item.skillName}</Badge>}
                                                                <Badge size="sm" variant={PRIORITY_VARIANTS[item.priority] || 'neutral'}>
                                                                    {item.priority}
                                                                </Badge>
                                                                <Badge size="sm" variant={STATUS_VARIANTS[item.status] || 'neutral'}>
                                                                    {item.status?.replace('_', ' ')}
                                                                </Badge>
                                                            </div>
                                                            {item.reason && <p className="text-xs text-ink-secondary">{item.reason}</p>}
                                                            {item.milestoneObjective && (
                                                                <p className="text-xs text-primary inline-flex items-center gap-1.5 font-medium">
                                                                    <Icon name="target" className="w-3.5 h-3.5 text-primary" />
                                                                    <span>Milestone: {item.milestoneObjective}</span>
                                                                </p>
                                                            )}
                                                            <div className="flex flex-wrap gap-3 text-xs text-ink-secondary">
                                                                {item.category && (
                                                                    <span className="inline-flex items-center gap-1">
                                                                        <Icon name="layers" className="w-3.5 h-3.5" />
                                                                        {item.category}
                                                                    </span>
                                                                )}
                                                                {item.estimatedHours != null && (
                                                                    <span className="inline-flex items-center gap-1">
                                                                        <Icon name="clock" className="w-3.5 h-3.5" />
                                                                        {item.estimatedHours}h
                                                                    </span>
                                                                )}
                                                                {item.scheduledStartDate && item.scheduledDueDate && (
                                                                    <span>{item.scheduledStartDate} → {item.scheduledDueDate}</span>
                                                                )}
                                                                {item.postLearningAssessmentScore != null && (
                                                                    <Badge size="sm" variant="success" icon="checkCircle">
                                                                        Post-score: {item.postLearningAssessmentScore}%
                                                                    </Badge>
                                                                )}
                                                            </div>
                                                            {item.recommendedResources?.length > 0 && (
                                                                <div className="text-xs text-ink-secondary bg-surface-secondary border border-border p-3 rounded-control space-y-1">
                                                                    <div className="font-semibold text-ink-primary">Recommended Resources:</div>
                                                                    <ul className="list-disc list-inside space-y-0.5">
                                                                        {item.recommendedResources.map((r, idx) => <li key={idx}>{r}</li>)}
                                                                    </ul>
                                                                </div>
                                                            )}
                                                        </div>

                                                        <div className="flex flex-col gap-2 w-full sm:w-auto sm:min-w-[160px]">
                                                            <select
                                                                aria-label={`Status for ${item.topicTitle}`}
                                                                value={item.status}
                                                                onChange={e => handleUpdateItem(item.id, e.target.value, scoreInputs[item.id])}
                                                                className="min-h-[44px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-2 bg-surface text-ink-primary font-medium"
                                                            >
                                                                <option value="NOT_STARTED">NOT_STARTED</option>
                                                                <option value="IN_PROGRESS">IN_PROGRESS</option>
                                                                <option value="COMPLETED">COMPLETED</option>
                                                            </select>
                                                            <div className="flex gap-1.5">
                                                                <input
                                                                    type="number"
                                                                    min={0}
                                                                    max={100}
                                                                    aria-label={`Post-learning score for ${item.topicTitle}`}
                                                                    placeholder="Post-score %"
                                                                    value={scoreInputs[item.id] ?? item.postLearningAssessmentScore ?? ''}
                                                                    onChange={e => setScoreInputs(s => ({ ...s, [item.id]: e.target.value }))}
                                                                    className="flex-1 min-w-0 min-h-[44px] text-base sm:text-xs border border-input-border rounded-control px-2.5 py-1.5 bg-surface text-ink-primary"
                                                                />
                                                                <Button
                                                                    size="md"
                                                                    className="min-h-[44px] shrink-0"
                                                                    onClick={() => handleUpdateItem(item.id, item.status, scoreInputs[item.id])}
                                                                >
                                                                    Save
                                                                </Button>
                                                            </div>
                                                        </div>
                                                    </div>
                                                </li>
                                            ))}
                                        </ul>
                                        );
                                    })()}
                                </CardBody>
                            </Card>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}
