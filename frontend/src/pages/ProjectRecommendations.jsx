import React, { useState, useEffect, useContext } from 'react';
import { Link } from 'react-router-dom';
import { ActiveProjectContext } from '../context/ActiveProjectContext';
import recommendationService from '../services/recommendationService';
import mlDatasetService from '../services/mlDatasetService';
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
    KpiCard,
    Modal,
    PageHeader,
    Select,
    SkeletonCard,
    buttonClasses,
} from '../components/ui';

const complexityVariant = (comp) => {
    switch (comp?.toUpperCase()) {
        case 'ADVANCED': return 'primary';
        case 'INTERMEDIATE': return 'info';
        case 'BEGINNER': return 'success';
        default: return 'neutral';
    }
};

const ProjectDetailModal = ({ project, onClose }) => {
    const [regHours, setRegHours] = useState(15);
    const [isRegistering, setIsRegistering] = useState(false);
    const activeProjectCtx = useContext(ActiveProjectContext);
    const [regMessage, setRegMessage] = useState('');
    const [regError, setRegError] = useState('');

    useEffect(() => {
        setRegMessage('');
        setRegError('');
        setIsRegistering(false);
    }, [project?.projectId]);

    useEffect(() => {
        if (!project) return undefined;
        const onKey = (e) => {
            if (e.key === 'Escape') onClose?.();
        };
        document.addEventListener('keydown', onKey);
        return () => document.removeEventListener('keydown', onKey);
    }, [project, onClose]);

    if (!project) return null;

    const handleRegister = async () => {
        setIsRegistering(true);
        setRegMessage('');
        setRegError('');
        try {
            await mlDatasetService.registerProject({
                projectId: project.projectId,
                availableHoursPerWeek: Number(regHours),
            });
            activeProjectCtx?.setActiveProjectId?.(project.projectId);
            activeProjectCtx?.refreshProjects?.();
            setRegMessage('Project selected and snapshot saved for feasibility tracking.');
        } catch (err) {
            setRegError(err.response?.data?.message || 'Failed to register project.');
        } finally {
            setIsRegistering(false);
        }
    };

    return (
        <div
            className="fixed inset-0 z-50 overflow-y-auto bg-navy/50 backdrop-blur-xs flex items-center justify-center p-4 sm:p-6"
            onMouseDown={(e) => {
                if (e.target === e.currentTarget) onClose?.();
            }}
        >
            <div
                className="bg-surface rounded-panel max-w-[calc(100vw-2rem)] sm:max-w-4xl w-full max-h-[92vh] flex flex-col shadow-elevated border border-border overflow-hidden overscroll-contain"
                role="dialog"
                aria-modal="true"
                aria-labelledby="modal-title"
            >
                {/* Modal Header */}
                <div className="px-5 sm:px-6 py-4 sm:py-5 bg-surface-secondary border-b border-border flex items-start justify-between gap-4">
                    <div className="min-w-0">
                        <div className="flex items-center gap-2 mb-2 flex-wrap">
                            <Badge variant="neutral" size="sm">Rank #{project.rankOrder}</Badge>
                            {project.isFreshAlternative && (
                                <Badge variant="warning" size="sm" icon="sparkles">Fresh Alternative</Badge>
                            )}
                            {project.isGeneratedIdea && (
                                <Badge variant="primary" size="sm" icon="sparkles">AI Generated</Badge>
                            )}
                            <Badge
                                variant={project.qualityScore != null ? 'success' : 'neutral'}
                                size="sm"
                            >
                                Quality Score: {project.qualityScore != null ? `${Math.round(project.qualityScore)}/100` : 'Not available'}
                            </Badge>
                            <Badge variant="neutral" size="sm">{project.domainName || 'General Engineering'}</Badge>
                        </div>
                        <h2 id="modal-title" className="text-xl sm:text-2xl font-bold leading-tight text-ink-primary break-words">
                            {project.title}
                        </h2>
                    </div>
                    <button
                        type="button"
                        onClick={onClose}
                        className="inline-flex items-center justify-center min-w-[44px] min-h-[44px] text-ink-secondary hover:text-ink-primary hover:bg-surface-subtle p-2 rounded-control transition-colors shrink-0 cursor-pointer focus-visible:outline-2 focus-visible:outline-primary"
                        aria-label="Close modal"
                    >
                        <Icon name="x" className="w-5 h-5" />
                    </button>
                </div>

                {/* Modal Body */}
                <div className="overflow-y-auto p-6 space-y-6 text-sm text-ink-secondary divide-y divide-divider">
                    {/* Compatibility Banner */}
                    <div className="bg-accent-soft/75 border border-primary/20 rounded-card p-4 space-y-3">
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                            <span className="font-bold text-ink-primary text-sm">Personalized Student Compatibility &amp; Profile Match</span>
                            <div className="flex items-center gap-2 flex-wrap">
                                <Badge variant="primary" size="sm">
                                    Suitability: {Math.round(project.suitabilityScore || project.matchScore)}%
                                </Badge>
                                <Badge variant={project.feasibilityScore != null ? 'success' : 'neutral'} size="sm">
                                    Feasibility: {project.feasibilityScore != null ? `${Math.round(project.feasibilityScore)}%` : 'Not available'}
                                </Badge>
                                <Badge variant="neutral" size="sm">
                                    Overall: {Math.round(project.matchScore)}% Match
                                </Badge>
                            </div>
                        </div>
                        <p className="text-xs text-ink-primary leading-relaxed font-medium">
                            {project.scoreExplanation}
                        </p>
                        {project.recommendationReasons && project.recommendationReasons.length > 0 && (
                            <div className="pt-2 border-t border-primary/15 space-y-1">
                                <span className="text-[11px] font-bold text-primary uppercase tracking-wide block">
                                    Why this project matches your profile:
                                </span>
                                <ul className="space-y-1 text-xs text-ink-primary">
                                    {project.recommendationReasons.map((reason, i) => (
                                        <li key={i} className="flex items-start gap-1.5">
                                            <Icon name="checkCircle" className="w-3.5 h-3.5 text-success-fg mt-0.5 shrink-0" />
                                            <span>{reason}</span>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                        )}
                        {project.scoreBreakdown && (
                            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 text-xs">
                                <div className="bg-surface p-2.5 rounded-control border border-border">
                                    <span className="text-ink-muted-text block">Domain Fit</span>
                                    <span className="font-semibold text-ink-primary">{project.scoreBreakdown.domainFitScore} / 25</span>
                                </div>
                                <div className="bg-surface p-2.5 rounded-control border border-border">
                                    <span className="text-ink-muted-text block">Tech Fit</span>
                                    <span className="font-semibold text-ink-primary">{project.scoreBreakdown.techFitScore} / 20</span>
                                </div>
                                <div className="bg-surface p-2.5 rounded-control border border-border">
                                    <span className="text-ink-muted-text block">Skills Compatibility</span>
                                    <span className="font-semibold text-ink-primary">{project.scoreBreakdown.skillFitScore} / 25</span>
                                </div>
                                <div className="bg-surface p-2.5 rounded-control border border-border">
                                    <span className="text-ink-muted-text block">Assessed Mastery</span>
                                    <span className="font-semibold text-ink-primary">{project.scoreBreakdown.proficiencyScore} / 15</span>
                                </div>
                            </div>
                        )}
                    </div>

                    {/* Problem Context */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="alertTriangle" className="w-4 h-4 text-warning-fg" />
                            <span>Problem Context &amp; Operational Pain Point</span>
                        </h3>
                        <p className="leading-relaxed text-ink-primary bg-surface-secondary p-4 rounded-card border border-border">
                            {project.problemStatement || project.description}
                        </p>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
                            <div className="bg-info-bg/70 border border-info/25 p-3.5 rounded-card">
                                <span className="text-xs font-bold text-info-fg uppercase block mb-1">Target Stakeholders &amp; Users</span>
                                <p className="text-xs text-ink-primary">{project.targetStakeholders || 'Industry practitioners and domain specialists.'}</p>
                            </div>
                            <div className="bg-success-bg/70 border border-success/25 p-3.5 rounded-card">
                                <span className="text-xs font-bold text-success-fg uppercase block mb-1">Measurable Outcome &amp; KPIs</span>
                                <p className="text-xs text-ink-primary">{project.expectedOutcomeKpis || 'Measurable engineering performance indicators.'}</p>
                            </div>
                        </div>
                    </div>

                    {/* Proposed Solution */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="wrench" className="w-4 h-4 text-primary" />
                            <span>Proposed Solution &amp; Operational Workflow</span>
                        </h3>
                        <p className="leading-relaxed text-ink-primary bg-surface-secondary p-4 rounded-card border border-border">
                            {project.proposedSolution || 'System architecture and end-to-end execution flow.'}
                        </p>
                        {project.innovationDifferentiator && (
                            <div className="p-3.5 rounded-card bg-accent-soft/70 border border-primary/20 text-xs text-ink-primary">
                                <span className="font-bold block uppercase mb-0.5 text-primary">Innovation &amp; Differentiation</span>
                                {project.innovationDifferentiator}
                            </div>
                        )}
                    </div>

                    {project.industryValue && (
                        <div className="pt-4 space-y-2">
                            <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                <Icon name="trendingUp" className="w-4 h-4 text-primary" />
                                <span>Industry, Economic &amp; Social Value</span>
                            </h3>
                            <p className="leading-relaxed text-ink-secondary bg-surface-secondary p-3.5 rounded-card border border-border">
                                {project.industryValue}
                            </p>
                        </div>
                    )}

                    {/* Data & Requirements */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="clipboardCheck" className="w-4 h-4 text-primary" />
                            <span>Requirements &amp; Data Specifications</span>
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-1">
                                <span className="font-bold text-ink-primary uppercase block">Functional Requirements</span>
                                <p className="text-ink-secondary">{project.functionalRequirements || 'Core functional milestones.'}</p>
                            </div>
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-1">
                                <span className="font-bold text-ink-primary uppercase block">Non-Functional &amp; Quality</span>
                                <p className="text-ink-secondary">{project.nonFunctionalRequirements || 'Latency, reliability and scalability criteria.'}</p>
                            </div>
                        </div>
                        {project.dataRequirements && (
                            <div className="bg-warning-bg/75 border border-warning/30 p-3 rounded-card text-xs text-ink-primary">
                                <span className="font-bold uppercase block mb-0.5 text-warning-fg">Required Datasets &amp; Sensor Sources</span>
                                {project.dataRequirements}
                            </div>
                        )}
                    </div>

                    {/* Validation & Safety */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="shield" className="w-4 h-4 text-primary" />
                            <span>Validation, Testing &amp; Safety Considerations</span>
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-1">
                                <span className="font-bold text-ink-primary uppercase block">Testing &amp; Validation Methodology</span>
                                <p className="text-ink-secondary">{project.testingValidation || 'Verification and bench testing.'}</p>
                            </div>
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-1">
                                <span className="font-bold text-ink-primary uppercase block">Security, Safety &amp; Privacy</span>
                                <p className="text-ink-secondary">{project.securityPrivacySafety || 'Failsafe protection, access control and encryption.'}</p>
                            </div>
                        </div>
                    </div>

                    {/* Technologies & Skills */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                            <Icon name="layers" className="w-4 h-4 text-primary" />
                            <span>Required Technologies &amp; Technical Skills</span>
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-2">
                                <span className="font-bold text-ink-primary uppercase block">Required Technologies</span>
                                <div className="flex flex-wrap gap-1.5">
                                    {project.technologies && project.technologies.length > 0 ? (
                                        project.technologies.map((t, i) => (
                                            <Badge key={i} size="sm" variant="info">{t}</Badge>
                                        ))
                                    ) : (
                                        <span className="text-ink-muted-text">Core engineering stack</span>
                                    )}
                                </div>
                            </div>
                            <div className="bg-surface-secondary p-3.5 rounded-card border border-border space-y-2">
                                <span className="font-bold text-ink-primary uppercase block">Required Skills</span>
                                <div className="flex flex-wrap gap-1.5">
                                    {project.requiredSkills && project.requiredSkills.length > 0 ? (
                                        project.requiredSkills.map((s, i) => (
                                            <Badge key={i} size="sm" variant="primary">{s}</Badge>
                                        ))
                                    ) : (
                                        <span className="text-ink-muted-text">Interdisciplinary competencies</span>
                                    )}
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Identified Skill Gaps */}
                    {project.identifiedGaps && project.identifiedGaps.length > 0 && (
                        <div className="pt-4 space-y-2">
                            <h3 className="text-base font-bold text-ink-primary flex items-center gap-2">
                                <Icon name="target" className="w-4 h-4 text-warning-fg" />
                                <span>Identified Skill Gaps &amp; Action Items</span>
                            </h3>
                            <div className="bg-warning-bg/70 border border-warning/30 rounded-card p-4 text-xs space-y-2">
                                <p className="text-warning-fg font-medium">
                                    Before undertaking this project, the system identified the following technical gaps based on your profile and assessments:
                                </p>
                                <ul className="space-y-1.5 text-ink-primary">
                                    {project.identifiedGaps.map((gap, i) => (
                                        <li key={i}>
                                            <Link
                                                to="/plan?tab=learning"
                                                onClick={onClose}
                                                className="inline-flex items-center gap-2 text-ink-primary hover:text-primary hover:underline font-medium transition-colors"
                                            >
                                                <Icon name="bookOpen" className="w-3.5 h-3.5 text-warning-fg shrink-0" />
                                                <span>{gap}</span>
                                                <span className="text-primary text-[11px] font-semibold">Learn →</span>
                                            </Link>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                        </div>
                    )}

                    {/* Constraints */}
                    <div className="pt-4 grid grid-cols-2 sm:grid-cols-4 gap-3 text-center text-xs">
                        <div className="p-3 bg-surface-secondary rounded-card border border-border">
                            <span className="text-ink-muted-text block mb-0.5">Complexity</span>
                            <span className="font-bold text-ink-primary">{project.complexityLevel}</span>
                        </div>
                        <div className="p-3 bg-surface-secondary rounded-card border border-border">
                            <span className="text-ink-muted-text block mb-0.5">Team Size</span>
                            <span className="font-bold text-ink-primary">{project.minTeamSize} – {project.maxTeamSize} members</span>
                        </div>
                        <div className="p-3 bg-surface-secondary rounded-card border border-border">
                            <span className="text-ink-muted-text block mb-0.5">Estimated Duration</span>
                            <span className="font-bold text-ink-primary">{project.estimatedWeeks} weeks</span>
                        </div>
                        <div className="p-3 bg-surface-secondary rounded-card border border-border">
                            <span className="text-ink-muted-text block mb-0.5">Academic Level</span>
                            <span className="font-bold text-ink-primary">{project.academicLevelSuitability || 'UG / PG'}</span>
                        </div>
                    </div>
                </div>

                {/* Registration Alerts */}
                {regMessage && (
                    <div className="mx-6 my-2 p-3 rounded-card bg-success-bg border border-success/30 text-success-fg text-xs font-semibold flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <span className="inline-flex items-center gap-1.5">
                            <Icon name="checkCircle" className="w-4 h-4 text-success-fg" />
                            <span>{regMessage}</span>
                        </span>
                        <Link
                            to={`/roadmap/${project.projectId}`}
                            onClick={onClose}
                            className={buttonClasses({ variant: 'primary', size: 'sm' })}
                        >
                            <span>Go to Roadmap</span>
                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                        </Link>
                    </div>
                )}
                {regError && (
                    <div role="alert" className="mx-6 my-2 p-3 rounded-card bg-danger-bg border border-danger/30 text-danger-fg text-xs font-semibold">
                        {regError}
                    </div>
                )}

                {/* Modal Footer */}
                <div className="px-6 py-4 bg-surface-secondary border-t border-border flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                    <div className="space-y-1">
                        <div className="flex items-center gap-3 flex-wrap">
                            <div className="flex items-center gap-1.5 text-xs text-ink-secondary">
                                <label htmlFor="avail-hrs-input" className="font-semibold text-ink-primary">Avail Hrs/Wk:</label>
                                <input
                                    id="avail-hrs-input"
                                    type="number"
                                    min={1}
                                    max={80}
                                    value={regHours}
                                    onChange={(e) => setRegHours(e.target.value)}
                                    className="w-20 min-h-[44px] px-2.5 py-1.5 text-sm border border-input-border rounded-control bg-surface font-medium text-ink-primary focus:border-primary focus:outline-2 focus:outline-primary"
                                />
                            </div>
                            <Button size="md" className="min-h-[44px]" onClick={handleRegister} loading={isRegistering}>
                                {isRegistering ? 'Selecting...' : 'Select this project and start planning'}
                            </Button>
                        </div>
                        <p className="text-[11px] text-ink-secondary">
                            Selecting a project saves a snapshot used for feasibility tracking.
                        </p>
                    </div>

                    <Button variant="outline" size="md" onClick={onClose} className="min-h-[44px] self-end sm:self-auto">
                        Close Dossier
                    </Button>
                </div>
            </div>
        </div>
    );
};

const GenerationHistoryModal = ({ isOpen, onClose, onSelectProjectId }) => {
    const [history, setHistory] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        if (!isOpen) return;
        setLoading(true);
        setError(null);
        recommendationService.getHistory()
            .then(res => setHistory(res.data || []))
            .catch(err => {
                console.error('Failed to load history:', err);
                setError('Unable to load saved generation history.');
            })
            .finally(() => setLoading(false));
    }, [isOpen]);

    return (
        <Modal
            open={isOpen}
            onClose={onClose}
            title="Saved Recommendation & Generation History"
            size="xl"
            footer={
                <Button variant="outline" size="sm" onClick={onClose}>
                    Close History
                </Button>
            }
        >
            <div className="space-y-3">
                {loading && (
                    <div className="space-y-2">
                        {[1, 2, 3].map(n => <SkeletonCard key={n} lines={2} />)}
                    </div>
                )}

                {!loading && error && <ErrorState message={error} />}

                {!loading && !error && history.length === 0 && (
                    <EmptyState
                        icon="folderOpen"
                        title="No saved history yet"
                        description="Generated and matched recommendation snapshots will appear here."
                    />
                )}

                {!loading && !error && history.map((item) => (
                    <div
                        key={item.id}
                        className="p-4 rounded-card border border-border bg-surface-secondary hover:border-primary/40 transition-colors flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                    >
                        <div className="space-y-1 flex-1">
                            <div className="flex items-center gap-2 flex-wrap">
                                <Badge size="sm" variant="neutral">Rank #{item.rankOrder}</Badge>
                                {item.generatedIdea && (
                                    <Badge size="sm" variant="primary" icon="sparkles">AI Generated</Badge>
                                )}
                                {item.complexityLevel && (
                                    <Badge size="sm" variant={complexityVariant(item.complexityLevel)}>{item.complexityLevel}</Badge>
                                )}
                                {item.domainName && (
                                    <span className="text-xs font-medium text-ink-secondary">{item.domainName}</span>
                                )}
                            </div>
                            <h3 className="text-sm font-bold text-ink-primary leading-snug">{item.projectTitle}</h3>
                            <p className="text-[11px] text-ink-muted-text">Recommended: {item.recommendedAt}</p>
                        </div>

                        <div className="flex items-center sm:flex-col sm:items-end justify-between gap-2 shrink-0">
                            <div className="flex items-center gap-1">
                                <span className="text-xs text-ink-secondary font-semibold">Match:</span>
                                <span className="text-sm font-extrabold text-primary">{Math.round(item.matchScore)}%</span>
                            </div>
                            <Button
                                size="md"
                                variant="outline"
                                className="min-h-[44px]"
                                onClick={() => {
                                    onSelectProjectId(item.projectId);
                                    onClose();
                                }}
                            >
                                <span>View Dossier</span>
                                <Icon name="arrowRight" className="w-3.5 h-3.5" />
                            </Button>
                        </div>
                    </div>
                ))}
            </div>
        </Modal>
    );
};

const PAGE_SIZE = 6;

export function formatAiGenerationError(freshData, err) {
    if (freshData) {
        const cat = freshData.errorCategory;
        if (cat === 'PROVIDER_BUSY') {
            return {
                type: 'ERROR',
                retryable: true,
                title: 'AI Provider Temporarily Busy',
                message: 'The AI provider is busy. Your inputs are saved. Try again in a minute.',
            };
        }
        if (cat === 'QUOTA_EXCEEDED') {
            return {
                type: 'ERROR',
                retryable: true,
                title: 'AI Quota Exceeded',
                message: 'AI provider quota or rate limit reached. Your inputs are saved. Try again in a minute.',
            };
        }
        if (cat === 'AUTH_ERROR') {
            return {
                type: 'ERROR',
                retryable: false,
                title: 'AI Configuration Error',
                message: 'AI provider authentication or permission failed. Check server API key configuration.',
            };
        }
        if (cat === 'INVALID_REQUEST') {
            return {
                type: 'ERROR',
                retryable: false,
                title: 'Invalid AI Configuration or Request',
                message: freshData.message || 'The AI request configuration or model parameter is invalid. Check AI_MODEL / GEMINI_MODEL on the server.',
                errorDetail: freshData.errorDetail,
            };
        }
        if (cat === 'NOT_CONFIGURED') {
            return {
                type: 'ERROR',
                retryable: false,
                title: 'Generation Unavailable',
                message: freshData.message || 'AI generation unavailable: provider not configured.',
            };
        }
        if (cat === 'TIMEOUT' || cat === 'NETWORK_ERROR') {
            return {
                type: 'ERROR',
                retryable: true,
                title: 'AI Connection Issue',
                message: freshData.message || 'The AI service did not respond in time. Your inputs are saved. Try again shortly.',
                errorDetail: freshData.errorDetail,
            };
        }
        if (cat === 'BLOCKED') {
            return {
                type: 'ERROR',
                retryable: true,
                title: 'Response Filtered',
                message: freshData.message || 'The AI provider filtered the generated output. Your inputs are saved — try again.',
            };
        }
        if (cat === 'PARSE_ERROR') {
            return {
                type: 'ERROR',
                retryable: true,
                title: 'Unexpected AI Response Format',
                message: freshData.message || 'Gemini returned an incomplete response format. Your inputs are saved — please try again.',
            };
        }
        return {
            type: 'ERROR',
            retryable: freshData.retryable !== false,
            title: 'Generation Unavailable',
            message: freshData.message || 'Unable to generate fresh projects.',
            errorDetail: freshData.errorDetail,
        };
    }

    const status = err?.response?.status;
    if (status === 503) {
        return {
            type: 'ERROR',
            retryable: true,
            title: 'AI Provider Temporarily Busy',
            message: 'The AI provider is busy. Your inputs are saved. Try again in a minute.',
        };
    }
    if (status === 429) {
        return {
            type: 'ERROR',
            retryable: true,
            title: 'AI Quota Exceeded',
            message: 'AI provider quota or rate limit reached. Your inputs are saved. Try again in a minute.',
        };
    }
    if (status === 401 || status === 403) {
        return {
            type: 'ERROR',
            retryable: false,
            title: 'AI Configuration Error',
            message: 'AI provider authentication or permission failed. Check configuration and your session.',
        };
    }
    if (err?.code === 'ECONNABORTED' || /timeout/i.test(err?.message || '')) {
        return {
            type: 'ERROR',
            retryable: true,
            title: 'AI Request Timed Out',
            message: 'The AI generation request took too long. Your inputs are saved. Try again in a minute.',
        };
    }
    const rawMsg = err?.response?.data?.message || err?.response?.data?.error || err?.message;
    return {
        type: 'ERROR',
        retryable: true,
        title: 'Generation Request Failed',
        message: typeof rawMsg === 'string' && rawMsg.length < 300
            ? rawMsg
            : 'Failed to generate projects. Your inputs are saved. Please try again later.',
    };
}

const ProjectRecommendations = () => {
    const activeProjectCtx = useContext(ActiveProjectContext);
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [selectedProject, setSelectedProject] = useState(null);
    const [showHistoryModal, setShowHistoryModal] = useState(false);

    // Filters, sorting, pagination
    const [searchTerm, setSearchTerm] = useState('');
    const [selectedComplexity, setSelectedComplexity] = useState('ALL');
    const [minMatch, setMinMatch] = useState(0);
    const [sortBy, setSortBy] = useState('RANK');
    const [page, setPage] = useState(0);

    // Generate Fresh state
    const [generateCount, setGenerateCount] = useState(3);
    const [generating, setGenerating] = useState(false);
    const [generationStatus, setGenerationStatus] = useState(null);

    const parseRecommendationError = (err) => {
        const status = err?.response?.status;
        const rawMsg = err?.response?.data?.message || err?.response?.data?.error || '';
        const lower = rawMsg.toLowerCase();

        if (lower.includes('profile')) {
            return {
                missing: 'profile',
                title: 'Student Profile Needed',
                message: rawMsg || 'Complete your student profile (branch, domain, skills, and availability) before viewing project recommendations.',
            };
        }
        if (lower.includes('assessment') || lower.includes('quiz')) {
            return {
                missing: 'assessments',
                title: 'Skill Assessment Needed',
                message: rawMsg || 'Complete a skill assessment so we can evaluate your proficiency and recommend matching projects.',
            };
        }
        if (status === 400 || status === 404) {
            return {
                missing: 'unknown',
                title: 'Setup Required Before Recommendations',
                message: rawMsg || 'Unable to load recommendations right now. Please check that your profile and assessments are saved.',
            };
        }
        return {
            missing: 'unknown',
            title: 'Unable to Load Recommendations',
            message: rawMsg || 'Unable to load recommendations right now. Please try again.',
        };
    };

    const fetchRecommendations = async (forceRefresh = false) => {
        setLoading(true);
        setError(null);
        try {
            const res = await recommendationService.getRecommendations(forceRefresh);
            setData(res.data);
        } catch (err) {
            console.error('Error loading recommendations:', err);
            setError(parseRecommendationError(err));
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchRecommendations(false);
    }, []);

    useEffect(() => {
        setPage(0);
    }, [searchTerm, selectedComplexity, minMatch, sortBy]);

    const handleGenerateFresh = async () => {
        if (generating) return;
        setGenerating(true);
        setGenerationStatus(null);

        try {
            const res = await recommendationService.generateFresh(generateCount);
            const freshData = res.data;

            if (freshData.geminiContributed && freshData.recommendations?.length > 0) {
                setData(prev => {
                    if (!prev) return { ...freshData };
                    const existing = prev.recommendations || [];
                    const freshIds = new Set(freshData.recommendations.map(r => r.projectId));
                    const filteredExisting = existing.filter(r => !freshIds.has(r.projectId));
                    const merged = [...freshData.recommendations, ...filteredExisting];
                    merged.forEach((item, idx) => { item.rankOrder = idx + 1; });
                    return {
                        ...prev,
                        recommendations: merged,
                        totalRecommendations: merged.length,
                    };
                });

                if (freshData.savedCount === freshData.requestedCount && !(freshData.rejectedIdeas?.length > 0)) {
                    setGenerationStatus({
                        type: 'SUCCESS',
                        title: 'Recommendations Generated Successfully',
                        message: freshData.message,
                    });
                } else {
                    setGenerationStatus({
                        type: 'PARTIAL',
                        title: 'Partial Generation Success',
                        message: freshData.message,
                        errorDetail: freshData.errorDetail,
                        rejectedIdeas: freshData.rejectedIdeas || [],
                    });
                }
            } else if (freshData.geminiContributed && freshData.rejectedIdeas?.length > 0) {
                setGenerationStatus({
                    type: 'ERROR',
                    title: 'Generated Ideas Did Not Pass Quality Gate',
                    message: freshData.message || 'Generated ideas did not meet quality gate checks.',
                    errorDetail: freshData.errorDetail,
                    rejectedIdeas: freshData.rejectedIdeas,
                });
            } else if (freshData.geminiContributed && freshData.recommendations?.length === 0) {
                setGenerationStatus({
                    type: 'DUPLICATE',
                    title: 'Duplicate Titles Encountered',
                    message: freshData.message || 'AI-assisted generation produced ideas, but all matched existing project titles. Please try generating again.',
                });
            } else {
                setGenerationStatus(formatAiGenerationError(freshData, null));
            }
        } catch (err) {
            console.error('Error generating fresh projects:', err?.message || err);
            setGenerationStatus(formatAiGenerationError(null, err));
        } finally {
            setGenerating(false);
        }
    };

    const handleSelectProjectId = async (projectId) => {
        try {
            const res = await recommendationService.getProjectRecommendation(projectId);
            setSelectedProject(res.data);
        } catch (err) {
            console.error('Error loading project detail:', err);
        }
    };

    const rawList = data?.recommendations || [];
    const isExternalAiAvailable = Boolean(
        (data?.aiConfigurationStatus && /^Active external AI provider/i.test(data.aiConfigurationStatus)) ||
        rawList.some((item) => item.isGeneratedIdea)
    );

    const filteredList = rawList
        .filter((item) => {
            if (selectedComplexity !== 'ALL' && item.complexityLevel !== selectedComplexity) return false;
            if (item.matchScore < minMatch) return false;
            if (searchTerm.trim()) {
                const term = searchTerm.toLowerCase();
                const matchTitle = item.title?.toLowerCase().includes(term);
                const matchDomain = item.domainName?.toLowerCase().includes(term);
                const matchProblem = item.problemStatement?.toLowerCase().includes(term);
                const matchTech = item.technologies?.some(t => t.toLowerCase().includes(term));
                if (!matchTitle && !matchDomain && !matchProblem && !matchTech) return false;
            }
            return true;
        })
        .sort((a, b) => {
            if (sortBy === 'RANK') return a.rankOrder - b.rankOrder;
            if (sortBy === 'MATCH_DESC') return b.matchScore - a.matchScore;
            if (sortBy === 'QUALITY_DESC') return (b.qualityScore || 0) - (a.qualityScore || 0);
            if (sortBy === 'DURATION_ASC') return a.estimatedWeeks - b.estimatedWeeks;
            return 0;
        });

    const totalPages = Math.max(1, Math.ceil(filteredList.length / PAGE_SIZE));
    const safePage = Math.min(page, totalPages - 1);
    const pagedList = filteredList.slice(safePage * PAGE_SIZE, (safePage + 1) * PAGE_SIZE);
    const topMatchScore = rawList.length > 0 ? Math.round(Math.max(...rawList.map((i) => Number(i.matchScore) || 0))) : null;
    const aiGeneratedCount = rawList.filter((i) => i.isGeneratedIdea).length;

    return (
        <div className="max-w-7xl mx-auto space-y-6 pb-12">
            <PageHeader
                eyebrow={isExternalAiAvailable ? 'AI-assisted generation · Quality checks applied' : 'Profile-matched recommendations · Quality checks applied'}
                icon="sparkles"
                title="Personalized Project Recommendations"
                description={
                    data
                        ? `Tailored for ${data.studentName} (${data.branchName || 'Engineering'}) in ${data.domainName || 'Selected Domain'}, ranked using your assessed skills.`
                        : 'Evaluating project proposals aligned with your assessed competencies and project constraints.'
                }
                actions={
                    <Button variant="outline" size="md" className="min-h-[44px]" onClick={() => setShowHistoryModal(true)}>
                        <Icon name="clock" className="w-4 h-4" />
                        <span>Saved Generation History</span>
                    </Button>
                }
            />

            {/* Portfolio KPI Strip */}
            {!loading && !error && data && (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    <KpiCard
                        icon="layers"
                        label="Matched Projects"
                        value={rawList.length}
                        sub={`${filteredList.length} matching filters`}
                        tone="primary"
                    />
                    <KpiCard
                        icon="target"
                        label="Top Match"
                        value={topMatchScore != null ? `${topMatchScore}%` : 'Not available'}
                        sub="profile & quiz fit"
                        tone="success"
                    />
                    <KpiCard
                        icon="sparkles"
                        label="AI Generated"
                        value={aiGeneratedCount}
                        sub={isExternalAiAvailable ? 'AI provider active' : 'Catalog proposals'}
                        tone="info"
                    />
                    <KpiCard
                        icon="compass"
                        label="Active Project"
                        value={activeProjectCtx?.activeProjectId ? `#${activeProjectCtx.activeProjectId}` : 'None'}
                        sub={activeProjectCtx?.activeProjectId ? 'Selected for planning' : 'Choose from dossier'}
                        tone="warning"
                    />
                </div>
            )}

            {/* Transparency Notice */}
            <div className="bg-accent-soft/75 border border-primary/20 rounded-card p-4 flex items-start gap-3 text-sm sm:text-xs text-ink-secondary">
                <Icon name="info" className="w-4 h-4 text-primary shrink-0 mt-0.5" />
                <p className="leading-relaxed">
                    <strong className="text-ink-primary">Recommendation Transparency:</strong> The match percentage reflects candidate-project fit based on your branch, academic level, and your assessed skills. Projects are evaluated against quality gates requiring real-world problems and measurable outcomes.
                </p>
            </div>

            {/* Fresh AI Generation Control Bar */}
            <section
                aria-label="Fresh AI project generation"
                className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6"
            >
                <div className="flex flex-col md:flex-row items-stretch md:items-center justify-between gap-4">
                    <div className="space-y-1.5 min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                            <Icon name="sparkles" className="w-4 h-4 text-accent" />
                            <h2 className="text-sm sm:text-base font-bold text-ink-on-dark">
                                Fresh AI Project Generation
                            </h2>
                            <span
                                title={isExternalAiAvailable ? 'AI-assisted project generation is available' : 'AI generation unavailable: provider not configured'}
                                className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                                    isExternalAiAvailable
                                        ? 'bg-primary text-ink-on-dark border-white/15'
                                        : 'bg-sidebar-active text-ink-secondary-on-dark border-white/10'
                                }`}
                            >
                                {data?.aiConfigurationStatus
                                    ? (isExternalAiAvailable
                                        ? 'AI-assisted generation available'
                                        : 'AI generation unavailable: provider not configured')
                                    : 'AI provider status loading'}
                            </span>
                        </div>
                        <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                            Generates novel projects tailored to your branch, technology stack, declared skills, and quiz scores while avoiding duplicates.
                        </p>
                    </div>

                    <div className="flex flex-wrap items-center gap-3 min-w-0 max-w-full shrink-0">
                        <div className="flex items-center gap-2">
                            <label htmlFor="gen-count" className="text-sm sm:text-xs font-semibold text-ink-secondary-on-dark">
                                Count:
                            </label>
                            <select
                                id="gen-count"
                                value={generateCount}
                                onChange={(e) => setGenerateCount(Number(e.target.value))}
                                disabled={generating}
                                className="min-h-[44px] min-w-[44px] px-3 py-2 text-sm sm:text-xs font-semibold text-ink-on-dark bg-sidebar-hover border border-white/15 rounded-control focus-visible:outline-2 focus-visible:outline-accent cursor-pointer"
                            >
                                {[1, 2, 3, 4, 5].map((n) => (
                                    <option key={n} value={n} className="bg-navy text-ink-on-dark">
                                        {n} Project{n > 1 ? 's' : ''}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <Button
                            id="btn-generate-ai"
                            onClick={handleGenerateFresh}
                            loading={generating}
                            disabled={!isExternalAiAvailable && Boolean(data)}
                            className="min-h-[44px]"
                        >
                            <Icon name="sparkles" className="w-4 h-4" />
                            <span>{generating ? 'Generating...' : 'Generate AI Recommendations'}</span>
                        </Button>
                    </div>
                </div>
            </section>

            {/* Generation Status Banners */}
            {generating && (
                <Card padding="md" className="bg-accent-soft/60 border-primary/20 flex items-center gap-3">
                    <div className="h-5 w-5 border-2 border-primary border-t-transparent rounded-full animate-spin shrink-0" />
                    <div>
                        <p className="text-xs font-bold text-ink-primary">
                            Generating {generateCount} personalized engineering project idea{generateCount > 1 ? 's' : ''} via AI-assisted generation...
                        </p>
                        <p className="text-[11px] text-ink-secondary mt-0.5">
                            Checking duplicates against your history, linking technologies, and computing genuine assessment match scores.
                        </p>
                    </div>
                </Card>
            )}

            {!generating && generationStatus && (
                <div
                    role="status"
                    className={`rounded-card p-4 sm:p-5 flex items-start justify-between gap-3 text-xs border ${
                        generationStatus.type === 'SUCCESS'
                            ? 'bg-success-bg border-success/30 text-success-fg'
                            : generationStatus.type === 'PARTIAL'
                                ? 'bg-accent-soft border-primary/25 text-primary'
                                : generationStatus.type === 'DUPLICATE'
                                    ? 'bg-warning-bg border-warning/30 text-warning-fg'
                                    : 'bg-danger-bg border-danger/30 text-danger-fg'
                    }`}
                >
                    <div className="flex items-start gap-3 min-w-0 flex-1">
                        <Icon
                            name={
                                generationStatus.type === 'SUCCESS'
                                    ? 'checkCircle'
                                    : generationStatus.type === 'PARTIAL'
                                        ? 'info'
                                        : generationStatus.type === 'DUPLICATE'
                                            ? 'refresh'
                                            : 'alertTriangle'
                            }
                            className="w-5 h-5 mt-0.5 shrink-0"
                        />
                        <div className="space-y-1 min-w-0">
                            <p className="font-bold text-sm">{generationStatus.title}</p>
                            <p className="text-sm sm:text-xs leading-relaxed break-words">{generationStatus.message}</p>
                            {generationStatus.errorDetail && (
                                <p className="font-mono text-sm sm:text-[11px] bg-surface/80 border border-current/15 p-2 rounded-control mt-1 break-words">
                                    Detail: {generationStatus.errorDetail}
                                </p>
                            )}
                            {generationStatus.rejectedIdeas && generationStatus.rejectedIdeas.length > 0 && (
                                <div className="mt-2 space-y-1.5 bg-surface/90 border border-warning/30 p-3 rounded-control text-ink-primary">
                                    <p className="text-[11px] font-bold uppercase tracking-wide text-warning-fg">
                                        Quality Gate Feedback ({generationStatus.rejectedIdeas.length} rejected)
                                    </p>
                                    {generationStatus.rejectedIdeas.map((rej, idx) => (
                                        <div key={idx} className="text-[11px] border-t border-divider pt-1 first:border-t-0 first:pt-0">
                                            <span className="font-semibold text-ink-primary">{rej.title}</span>
                                            {typeof rej.qualityScore === 'number' && rej.qualityScore > 0 && (
                                                <span className="text-warning-fg ml-1.5">({Math.round(rej.qualityScore)}/100)</span>
                                            )}
                                            {rej.reasons && rej.reasons.length > 0 && (
                                                <ul className="list-disc pl-4 mt-0.5 space-y-0.5">
                                                    {rej.reasons.map((r, rIdx) => (
                                                        <li key={rIdx}>{r}</li>
                                                    ))}
                                                </ul>
                                            )}
                                        </div>
                                    ))}
                                </div>
                            )}
                        </div>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                        {generationStatus.type === 'ERROR' && generationStatus.retryable !== false && (
                            <Button variant="danger" size="md" className="min-h-[44px]" onClick={handleGenerateFresh}>
                                Retry
                            </Button>
                        )}
                        <button
                            type="button"
                            onClick={() => setGenerationStatus(null)}
                            className="inline-flex items-center justify-center min-w-[44px] min-h-[44px] p-1 rounded-control hover:bg-black/5 cursor-pointer"
                            aria-label="Dismiss message"
                        >
                            <Icon name="x" className="w-4 h-4" />
                        </button>
                    </div>
                </div>
            )}

            {/* Controls: Search, Filters & Sorting */}
            <Card padding="sm">
                <div className="flex flex-col md:flex-row gap-3 items-stretch md:items-end justify-between">
                    <Input
                        label="Search catalog & recommendations"
                        type="search"
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        placeholder="Search by title, technology, domain, problem..."
                        containerClassName="flex-1"
                    />

                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                        <Select
                            label="Complexity"
                            value={selectedComplexity}
                            onChange={(e) => setSelectedComplexity(e.target.value)}
                        >
                            <option value="ALL">All Complexities</option>
                            <option value="BEGINNER">Beginner</option>
                            <option value="INTERMEDIATE">Intermediate</option>
                            <option value="ADVANCED">Advanced</option>
                        </Select>

                        <Select
                            label="Min Match"
                            value={minMatch}
                            onChange={(e) => setMinMatch(Number(e.target.value))}
                        >
                            <option value={0}>All Matches (35%+)</option>
                            <option value={60}>Strong Matches (60%+)</option>
                            <option value={75}>Top Matches (75%+)</option>
                        </Select>

                        <Select
                            label="Sort By"
                            value={sortBy}
                            onChange={(e) => setSortBy(e.target.value)}
                        >
                            <option value="RANK">Sort by Best Match</option>
                            <option value="MATCH_DESC">Highest Match %</option>
                            <option value="QUALITY_DESC">Highest Quality Score</option>
                            <option value="DURATION_ASC">Shortest Duration</option>
                        </Select>
                    </div>
                </div>
            </Card>

            {/* Loading Skeletons */}
            {loading && (
                <div className="space-y-4">
                    {[1, 2, 3].map((n) => <SkeletonCard key={n} lines={3} />)}
                </div>
            )}

            {/* Error State */}
            {!loading && error && (
                <Card padding="md" className="border-danger/30 bg-danger-bg/60">
                    <div className="flex flex-col items-center text-center space-y-3 py-4">
                        <div className="p-2.5 rounded-full bg-danger-bg text-danger-fg">
                            <Icon name="alertTriangle" className="w-6 h-6" />
                        </div>
                        <h3 className="text-base font-bold text-ink-primary">{error.title || 'Unable to Load Recommendations'}</h3>
                        <p className="text-sm text-danger-fg max-w-lg">{error.message || error}</p>
                        <div className="flex flex-wrap justify-center gap-3 pt-1">
                            {error.missing === 'profile' ? (
                                <Link to="/profile" className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                                    <span>Complete Your Profile</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            ) : error.missing === 'assessments' ? (
                                <Link to="/assessments" className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                                    <span>Take Skill Assessments</span>
                                    <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                </Link>
                            ) : (
                                <>
                                    <Link to="/profile" className={buttonClasses({ variant: 'outline', size: 'sm' })}>
                                        Review Profile
                                    </Link>
                                    <Link to="/assessments" className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                                        Take Skill Assessments
                                    </Link>
                                </>
                            )}
                        </div>
                    </div>
                </Card>
            )}

            {/* Empty State */}
            {!loading && !error && filteredList.length === 0 && (
                <EmptyState
                    icon="target"
                    title="No Projects Found Matching Current Criteria"
                    description={data?.message || 'Try widening your search keywords or resetting your minimum match percentage filter.'}
                    actionLabel="Reset All Filters"
                    onAction={() => {
                        setSearchTerm('');
                        setSelectedComplexity('ALL');
                        setMinMatch(0);
                    }}
                />
            )}

            {/* Ranked Recommendations List */}
            {!loading && !error && filteredList.length > 0 && (
                <div className="space-y-5">
                    <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-ink-secondary px-1">
                        <span>
                            Showing <strong>{safePage * PAGE_SIZE + 1}–{Math.min(filteredList.length, (safePage + 1) * PAGE_SIZE)}</strong> of{' '}
                            <strong>{filteredList.length}</strong> vetted project recommendations
                        </span>
                        <span>
                            {filteredList.every(p => p.qualityApproved) ? 'Quality gate verified for shown results' : 'Quality status shown per project'}
                        </span>
                    </div>

                    {pagedList.map((item) => (
                        <Card key={item.projectId} className="overflow-hidden flex flex-col md:flex-row divide-y md:divide-y-0 md:divide-x divide-divider">
                            {/* Left Score Column */}
                            <div className="p-5 md:w-56 shrink-0 flex flex-col items-center justify-center text-center bg-surface-secondary">
                                <div className="mb-3 flex flex-col items-center gap-1.5">
                                    <Badge variant="neutral" size="sm">Rank #{item.rankOrder}</Badge>
                                    {item.isFreshAlternative && (
                                        <Badge variant="warning" size="sm" icon="sparkles">Fresh Alternative</Badge>
                                    )}
                                    {item.isGeneratedIdea && (
                                        <Badge variant="primary" size="sm" icon="sparkles">AI Generated</Badge>
                                    )}
                                </div>

                                <div className="my-1 px-4 py-3 rounded-card bg-surface border border-border w-full space-y-2">
                                    <div>
                                        <span className="text-2xl font-extrabold text-primary leading-none block tabular-nums">
                                            {Math.round(item.matchScore)}%
                                        </span>
                                        <span className="text-[11px] font-semibold text-ink-muted-text uppercase tracking-wide mt-1 block">
                                            Match
                                        </span>
                                    </div>
                                    <div className="h-1.5 w-full bg-surface-subtle rounded-full overflow-hidden">
                                        <div
                                            className="h-full bg-primary rounded-full"
                                            style={{ width: `${Math.min(100, Math.max(0, Math.round(item.matchScore)))}%` }}
                                        />
                                    </div>
                                </div>

                                <div className="mt-3 space-y-1.5 w-full">
                                    <div className="flex items-center justify-between text-xs font-semibold bg-accent-soft text-primary border border-primary/20 px-2.5 py-1.5 rounded-control">
                                        <span>Suitability:</span>
                                        <span className="font-bold">{Math.round(item.suitabilityScore || item.matchScore)}%</span>
                                    </div>
                                    <div
                                        className={`flex items-center justify-between text-xs font-semibold border px-2.5 py-1.5 rounded-control ${
                                            item.feasibilityScore != null
                                                ? 'bg-success-bg text-success-fg border-success/25'
                                                : 'bg-surface-subtle text-ink-secondary border-border'
                                        }`}
                                    >
                                        <span>Feasibility:</span>
                                        <span className="font-bold">
                                            {item.feasibilityScore != null ? `${Math.round(item.feasibilityScore)}%` : 'Not available'}
                                        </span>
                                    </div>
                                    <div className="text-center px-2 py-1 rounded-control text-[11px] font-medium bg-surface-subtle text-ink-secondary">
                                        Quality: {item.qualityScore != null ? `${Math.round(item.qualityScore)}/100` : 'Not available'}
                                    </div>
                                </div>
                            </div>

                            {/* Center Project Info */}
                            <div className="p-5 sm:p-6 flex-1 space-y-4">
                                <div>
                                    <div className="flex items-center gap-2 mb-2 flex-wrap">
                                        <Badge size="sm" variant={complexityVariant(item.complexityLevel)}>{item.complexityLevel}</Badge>
                                        <Badge size="sm" variant="neutral">{item.domainName}</Badge>
                                        <span className="text-xs text-ink-secondary inline-flex items-center gap-1">
                                            <Icon name="users" className="w-3.5 h-3.5 text-ink-muted-text" />
                                            {item.minTeamSize}–{item.maxTeamSize} members
                                        </span>
                                        <span className="text-xs text-ink-secondary inline-flex items-center gap-1">
                                            <Icon name="clock" className="w-3.5 h-3.5 text-ink-muted-text" />
                                            ~{item.estimatedWeeks} weeks
                                        </span>
                                        {item.academicLevelSuitability && (
                                            <span className="text-xs text-ink-secondary inline-flex items-center gap-1">
                                                <Icon name="graduationCap" className="w-3.5 h-3.5 text-ink-muted-text" />
                                                {item.academicLevelSuitability}
                                            </span>
                                        )}
                                    </div>

                                    <h2 className="text-lg sm:text-xl font-bold text-ink-primary">{item.title}</h2>

                                    {item.recommendationReasons && item.recommendationReasons.length > 0 && (
                                        <div className="mt-2">
                                            <span className="text-[11px] font-bold text-ink-secondary uppercase tracking-wider block mb-1">
                                                Why Recommended:
                                            </span>
                                            <div className="flex flex-wrap gap-1.5">
                                                {item.recommendationReasons.slice(0, 3).map((reason, i) => (
                                                    <Badge key={i} size="sm" variant="primary" icon="checkCircle">
                                                        {reason}
                                                    </Badge>
                                                ))}
                                            </div>
                                        </div>
                                    )}
                                </div>

                                <div className="bg-surface-secondary rounded-card p-3.5 border border-border text-sm sm:text-xs text-ink-secondary leading-relaxed">
                                    <strong className="text-ink-primary inline-flex items-center gap-1.5 mb-1">
                                        <Icon name="alertTriangle" className="w-3.5 h-3.5 text-warning-fg" />
                                        <span>Real-World Problem Context:</span>
                                    </strong>
                                    <p className="line-clamp-2">{item.problemStatement || item.description}</p>
                                </div>

                                {item.proposedSolution && (
                                    <div className="bg-surface-secondary rounded-card p-3 border border-border text-sm sm:text-xs text-ink-secondary leading-relaxed">
                                        <strong className="text-ink-primary inline-flex items-center gap-1.5 mb-0.5">
                                            <Icon name="wrench" className="w-3.5 h-3.5 text-primary" />
                                            <span>Proposed Solution &amp; Workflow:</span>
                                        </strong>
                                        <p className="line-clamp-2">{item.proposedSolution}</p>
                                    </div>
                                )}

                                {item.industryValue && (
                                    <div className="bg-info-bg/70 rounded-card p-2.5 border border-info/25 text-sm sm:text-xs text-ink-primary leading-relaxed flex items-start gap-1.5">
                                        <strong className="shrink-0 text-info-fg">Industry Use Case:</strong>
                                        <p className="line-clamp-1">{item.industryValue}</p>
                                    </div>
                                )}

                                {item.expectedOutcomeKpis && (
                                    <div className="text-sm sm:text-xs text-ink-primary bg-success-bg/70 border border-success/25 p-2.5 rounded-control flex items-start gap-2">
                                        <span className="text-success-fg font-bold shrink-0">KPIs:</span>
                                        <p className="line-clamp-1">{item.expectedOutcomeKpis}</p>
                                    </div>
                                )}

                                {item.identifiedGaps && item.identifiedGaps.length > 0 && (
                                    <div className="space-y-1 pt-1">
                                        <span className="text-xs font-bold text-warning-fg uppercase tracking-wider block mb-1">
                                            Skill Gaps to Close:
                                        </span>
                                        <div className="flex flex-wrap gap-1.5">
                                            {item.identifiedGaps.map((gap, i) => (
                                                <Link
                                                    key={i}
                                                    to="/learning"
                                                    className="inline-flex items-center gap-1.5 min-h-[44px] sm:min-h-0 text-sm sm:text-xs font-medium px-3 py-2 sm:px-2.5 sm:py-1 rounded-control bg-warning-bg hover:bg-warning/15 text-warning-fg border border-warning/30 transition-colors max-w-full"
                                                    title="Open Learning Assistant to close this skill gap"
                                                >
                                                    <Icon name="bookOpen" className="w-3.5 h-3.5 text-warning-fg shrink-0" />
                                                    <span className="break-words">{gap}</span>
                                                    <Icon name="arrowRight" className="w-3.5 h-3.5 text-warning-fg shrink-0" />
                                                </Link>
                                            ))}
                                        </div>
                                    </div>
                                )}

                                <div className="pt-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-t border-divider">
                                    <div className="flex flex-col gap-1.5 text-[11px]">
                                        {item.technologies && item.technologies.length > 0 && (
                                            <div className="flex items-center gap-1.5 flex-wrap">
                                                <span className="font-bold text-ink-secondary text-[10px] uppercase">Tech:</span>
                                                {item.technologies.slice(0, 4).map((t, i) => (
                                                    <Badge key={i} size="sm" variant="info">{t}</Badge>
                                                ))}
                                            </div>
                                        )}
                                        {item.requiredSkills && item.requiredSkills.length > 0 && (
                                            <div className="flex items-center gap-1.5 flex-wrap">
                                                <span className="font-bold text-ink-secondary text-[10px] uppercase">Skills:</span>
                                                {item.requiredSkills.slice(0, 4).map((s, i) => (
                                                    <Badge key={i} size="sm" variant="primary">{s}</Badge>
                                                ))}
                                            </div>
                                        )}
                                    </div>

                                    <Button
                                        size="md"
                                        onClick={() => setSelectedProject(item)}
                                        className="min-h-[44px] self-end sm:self-auto"
                                    >
                                        <span>View Full Project Dossier</span>
                                        <Icon name="arrowRight" className="w-3.5 h-3.5" />
                                    </Button>
                                </div>
                            </div>
                        </Card>
                    ))}

                    {totalPages > 1 && (
                        <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                            <Button
                                variant="outline"
                                size="md"
                                className="min-h-[44px]"
                                disabled={safePage === 0}
                                onClick={() => setPage((p) => Math.max(0, p - 1))}
                            >
                                <Icon name="chevronLeft" className="w-4 h-4" />
                                <span>Previous</span>
                            </Button>
                            <span className="text-xs font-medium text-ink-secondary">
                                Page {safePage + 1} of {totalPages}
                            </span>
                            <Button
                                variant="outline"
                                size="md"
                                className="min-h-[44px]"
                                disabled={safePage >= totalPages - 1}
                                onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                            >
                                <span>Next</span>
                                <Icon name="chevronRight" className="w-4 h-4" />
                            </Button>
                        </div>
                    )}
                </div>
            )}

            {/* Next Step Journey Card */}
            <Card padding="md" className="bg-accent-soft/70 border-primary/20 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-sm sm:text-xs font-bold uppercase tracking-wider text-primary">Next Step</p>
                    <h3 className="text-base font-bold text-ink-primary mt-0.5">Plan your selected project</h3>
                    <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                        Open the Planning &amp; Roadmap workspace to run a technology check, estimate effort, and build your execution schedule.
                    </p>
                </div>
                <Link
                    to={activeProjectCtx?.activeProjectId ? `/roadmap/${activeProjectCtx.activeProjectId}` : '/roadmap'}
                    className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
                >
                    <span>Next: Planning &amp; Roadmap</span>
                    <Icon name="arrowRight" className="w-4 h-4" />
                </Link>
            </Card>

            <ProjectDetailModal project={selectedProject} onClose={() => setSelectedProject(null)} />

            <GenerationHistoryModal
                isOpen={showHistoryModal}
                onClose={() => setShowHistoryModal(false)}
                onSelectProjectId={handleSelectProjectId}
            />
        </div>
    );
};

export default ProjectRecommendations;
