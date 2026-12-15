import React, { useState, useEffect, useCallback, useContext } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import mlModelService from '../services/mlModelService';
import studentService from '../services/studentService';
import mlDatasetService from '../services/mlDatasetService';
import { HIDE_ML_TRAINING_STATUS } from '../config/demoMode';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ChartWrapper,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    PageHeader,
    Select,
    SkeletonCard,
    SkeletonTable,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
    Tabs,
    Textarea,
    UnavailableState,
} from '../components/ui';

const VALID_FEASIBILITY_TABS = new Set(['profile', 'submit_outcome', 'my_submissions', 'simulator']);

const ProjectFeasibilityPredictor = () => {
    const [searchParams, setSearchParams] = useSearchParams();
    const initialTab = VALID_FEASIBILITY_TABS.has(searchParams.get('tab')) ? searchParams.get('tab') : 'profile';
    const [activeTab, setActiveTabState] = useState(initialTab);

    useEffect(() => {
        const paramTab = searchParams.get('tab');
        if (paramTab && VALID_FEASIBILITY_TABS.has(paramTab) && paramTab !== activeTab) {
            setActiveTabState(paramTab);
        }
    }, [searchParams, activeTab]);

    const setActiveTab = (tab) => {
        setActiveTabState(tab);
        setSearchParams({ tab }, { replace: true });
    };

    const [formData, setFormData] = useState({
        student_skill_level: 2.8,
        skill_gap: 5.0,
        project_complexity: 'MEDIUM',
        team_size: 2,
        available_hours_per_week: 20.0,
        technology_familiarity: 2.5,
        number_of_requirements: 5,
        number_of_features: 4,
        previous_experience: 1.0,
        estimated_effort: 160.0,
    });

    const [modelStatus, setModelStatus] = useState(null);
    const [simResult, setSimResult] = useState(null);
    const [loading, setLoading] = useState(false);
    const [statusLoading, setStatusLoading] = useState(true);
    const [error, setError] = useState(null);
    const [message, setMessage] = useState(null);

    const { user } = useContext(AuthContext);
    const { activeProjectId, setActiveProjectId, projects: recommendedProjects } = useActiveProject();
    const selectedProjectId = activeProjectId ? String(activeProjectId) : '';
    const [profilePrediction, setProfilePrediction] = useState(null);
    const [profileLoading, setProfileLoading] = useState(false);
    const [profileError, setProfileError] = useState(null);

    // Isolated Public-Data Risk Benchmark State
    const [publicRiskStatus, setPublicRiskStatus] = useState(null);
    const [publicRiskPrediction, setPublicRiskPrediction] = useState(null);
    const [publicRiskLoading, setPublicRiskLoading] = useState(false);
    const [publicRiskError, setPublicRiskError] = useState(null);

    // Outcome Submission Form State
    const [submissionData, setSubmissionData] = useState({
        projectId: '',
        actualCompletionDate: new Date().toISOString().split('T')[0],
        actualEffortHours: 120.0,
        requirementsAchieved: 5,
        featuresCompleted: 4,
        timelineVarianceDays: 0,
        finalCompletionStatus: 'COMPLETED',
        technicalDifficulties: '',
        resourceLimitations: '',
        delayReasons: '',
        evidence: '',
        submissionNotes: '',
    });
    const [submittingOutcome, setSubmittingOutcome] = useState(false);
    const [submissionError, setSubmissionError] = useState(null);
    const [submissionSuccess, setSubmissionSuccess] = useState(null);

    // Submissions History State + Filters
    const [mySubmissions, setMySubmissions] = useState([]);
    const [submissionsLoading, setSubmissionsLoading] = useState(false);
    const [subQuery, setSubQuery] = useState('');
    const [subStatusFilter, setSubStatusFilter] = useState('ALL');
    const [subPage, setSubPage] = useState(0);
    const SUB_PAGE_SIZE = 10;

    useEffect(() => {
        const initData = async () => {
            setStatusLoading(true);
            try {
                const statusRes = await mlModelService.getModelStatus();
                setModelStatus(statusRes.data);
            } catch {
                let fallbackStatus = { modelAvailable: false, message: 'Model status unavailable (ML service unreachable)' };
                try {
                    const statsRes = await mlDatasetService.getStatistics();
                    if (typeof statsRes.data?.trainingReadyRecords === 'number') {
                        fallbackStatus = {
                            ...fallbackStatus,
                            verifiedRecordsCount: statsRes.data.trainingReadyRecords,
                            requiredRecordsCount: 50,
                        };
                    }
                } catch {
                    // Keep unreachable message without inventing a count
                }
                setModelStatus(fallbackStatus);
            }

            try {
                const profileRes = await studentService.getMyProfile();
                if (profileRes.data) {
                    const p = profileRes.data;
                    setFormData(prev => ({
                        ...prev,
                        team_size: p.teamSize || prev.team_size,
                    }));
                }
            } catch {
                // ignore
            } finally {
                setStatusLoading(false);
            }

            try {
                const pubRes = await mlModelService.getPublicRiskStatus();
                setPublicRiskStatus(pubRes.data);
            } catch {
                setPublicRiskStatus({ model_available: false, status: 'MODEL_UNAVAILABLE', message: 'Public-data risk model unavailable.' });
            }
        };

        initData();
    }, []);

    useEffect(() => {
        if (activeProjectId) {
            setSubmissionData(prev => prev.projectId ? prev : { ...prev, projectId: String(activeProjectId) });
        }
    }, [activeProjectId]);

    const fetchProfileFeasibility = useCallback(async (projectId) => {
        if (!projectId) return;
        setProfileLoading(true);
        setProfileError(null);
        try {
            const res = await mlModelService.predictProjectFeasibility(projectId);
            setProfilePrediction(res.data);
        } catch (err) {
            setProfileError(err.response?.data?.message || err.message || 'Failed to calculate profile feasibility.');
            setProfilePrediction(null);
        } finally {
            setProfileLoading(false);
        }
    }, []);

    const fetchPublicRiskBenchmark = useCallback(async (projectId) => {
        if (!projectId) return;
        setPublicRiskLoading(true);
        setPublicRiskError(null);
        try {
            const res = await mlModelService.predictPublicRisk(projectId);
            setPublicRiskPrediction(res.data);
        } catch (err) {
            setPublicRiskError(err.response?.data?.message || err.message || 'Failed to run public-data risk benchmark.');
            setPublicRiskPrediction(null);
        } finally {
            setPublicRiskLoading(false);
        }
    }, []);

    useEffect(() => {
        if (selectedProjectId && activeTab === 'profile') {
            fetchProfileFeasibility(selectedProjectId);
            fetchPublicRiskBenchmark(selectedProjectId);
        } else if (!selectedProjectId) {
            setProfilePrediction(null);
            setPublicRiskPrediction(null);
        }
    }, [selectedProjectId, activeTab, fetchProfileFeasibility, fetchPublicRiskBenchmark]);

    const loadMySubmissions = useCallback(async () => {
        setSubmissionsLoading(true);
        try {
            const res = await mlDatasetService.getMyOutcomeSubmissions();
            setMySubmissions(res.data || []);
        } catch (err) {
            console.error('Failed to load my submissions:', err);
        } finally {
            setSubmissionsLoading(false);
        }
    }, []);

    useEffect(() => {
        if (activeTab === 'my_submissions') {
            loadMySubmissions();
        }
    }, [activeTab, loadMySubmissions]);

    const handleOutcomeSubmit = async (e) => {
        e.preventDefault();
        setSubmittingOutcome(true);
        setSubmissionError(null);
        setSubmissionSuccess(null);

        if (!submissionData.projectId) {
            setSubmissionError('Please select a project to submit an outcome for.');
            setSubmittingOutcome(false);
            return;
        }

        if (!submissionData.evidence || submissionData.evidence.trim().length < 10) {
            setSubmissionError('Quality & acceptance evidence is required (at least 10 characters).');
            setSubmittingOutcome(false);
            return;
        }

        try {
            const payload = {
                projectId: Number(submissionData.projectId),
                actualCompletionDate: submissionData.actualCompletionDate,
                actualEffortHours: Number(submissionData.actualEffortHours),
                requirementsAchieved: Number(submissionData.requirementsAchieved),
                featuresCompleted: Number(submissionData.featuresCompleted),
                timelineVarianceDays: Number(submissionData.timelineVarianceDays),
                finalCompletionStatus: submissionData.finalCompletionStatus,
                technicalDifficulties: submissionData.technicalDifficulties,
                resourceLimitations: submissionData.resourceLimitations,
                delayReasons: submissionData.delayReasons,
                evidence: submissionData.evidence.trim(),
                submissionNotes: submissionData.submissionNotes,
            };

            await mlDatasetService.submitOutcome(payload);
            setSubmissionSuccess('Project outcome submitted for evaluation and verification. An authorized evaluator will review your evidence.');
            setSubmissionData(prev => ({
                ...prev,
                evidence: '',
                technicalDifficulties: '',
                resourceLimitations: '',
                delayReasons: '',
                submissionNotes: '',
            }));
            loadMySubmissions();
        } catch (err) {
            setSubmissionError(err.response?.data?.message || err.message || 'Failed to submit outcome.');
        } finally {
            setSubmittingOutcome(false);
        }
    };

    const handleSimChange = (e) => {
        const { name, value } = e.target;
        setFormData(prev => ({
            ...prev,
            [name]: name === 'project_complexity'
                ? value
                : (['team_size', 'number_of_requirements', 'number_of_features'].includes(name)
                    ? parseInt(value, 10) || 0
                    : parseFloat(value) || 0),
        }));
    };

    const handleSimPredict = async (e) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        setSimResult(null);

        try {
            const payload = {
                student_skill_level: Number(formData.student_skill_level),
                skill_gap: Number(formData.skill_gap),
                project_complexity: formData.project_complexity,
                team_size: Number(formData.team_size),
                available_hours_per_week: Number(formData.available_hours_per_week),
                technology_familiarity: Number(formData.technology_familiarity),
                number_of_requirements: Number(formData.number_of_requirements),
                number_of_features: Number(formData.number_of_features),
                previous_experience: Number(formData.previous_experience),
                estimated_effort: Number(formData.estimated_effort),
            };

            const res = await mlModelService.predict(payload);
            if (res.data?.status === 'SUCCESS' && res.data?.prediction) {
                setSimResult(res.data);
                setError(null);
            } else {
                setSimResult(null);
                setError(res.data?.message || 'Model prediction is currently unavailable.');
            }
        } catch (err) {
            setSimResult(null);
            if (err.response?.status === 404 || err.response?.data?.status === 'NO_MODEL') {
                setError(
                    HIDE_ML_TRAINING_STATUS
                        ? 'Simulation is currently unavailable for this standalone what-if form. View baseline analysis from your profile in the first tab.'
                        : 'No trained ML model is currently active in the registry. Production training is pending authentic verified dataset collection (Minimum 50 records required).'
                );
            } else if (err.response?.status === 503 || err.response?.data?.status === 'UNREACHABLE') {
                setError('ML Service is currently offline or unreachable. Please verify the Python FastAPI service is running on port 8000.');
            } else if (err.response?.status === 422) {
                const details = err.response.data?.errors || err.response.data?.detail?.errors || err.response.data?.riskFactors || [];
                const msg = err.response.data?.message;
                setError(msg || ('Validation error: ' + (Array.isArray(details) ? details.join(', ') : JSON.stringify(details))));
            } else {
                setError(err.response?.data?.message || err.message || 'Prediction request failed.');
            }
        } finally {
            setLoading(false);
        }
    };

    const loadDemoProject = () => {
        setFormData({
            student_skill_level: 1.38,
            skill_gap: 10.67,
            project_complexity: 'MEDIUM',
            team_size: 2,
            available_hours_per_week: 15.0,
            technology_familiarity: 1.45,
            number_of_requirements: 5,
            number_of_features: 5,
            previous_experience: 0.0,
            estimated_effort: 90.0,
        });
        setMessage("Loaded benchmark input values for 'Non-Invasive Industrial Machine Health Monitoring'");
        setError(null);
    };

    const tabsConfig = [
        { key: 'profile', label: 'Authentic Profile Feasibility', icon: 'target' },
        { key: 'submit_outcome', label: 'Submit Project Outcome', icon: 'edit' },
        { key: 'my_submissions', label: 'My Submissions', icon: 'clipboardCheck', count: mySubmissions.length },
        { key: 'simulator', label: 'What-If Simulator', icon: 'cpu' },
    ];

    const filteredSubmissions = mySubmissions.filter((sub) => {
        const matchesStatus = subStatusFilter === 'ALL' || sub.validationStatus === subStatusFilter;
        const q = subQuery.trim().toLowerCase();
        const matchesQuery = !q || (sub.projectTitle || `Project #${sub.projectId}`).toLowerCase().includes(q);
        return matchesStatus && matchesQuery;
    });

    const modelStatusPill = (!HIDE_ML_TRAINING_STATUS || (!statusLoading && modelStatus?.modelAvailable)) ? (
        <div className="flex items-center gap-2 bg-surface-secondary border border-border px-3 py-1.5 rounded-control text-xs font-medium w-fit">
            <span className={`w-2 h-2 rounded-full shrink-0 ${modelStatus?.modelAvailable ? 'bg-success' : 'bg-warning'}`} />
            <span className="text-ink-primary">
                {statusLoading
                    ? 'Checking model...'
                    : modelStatus?.modelAvailable
                        ? `Active: ${modelStatus.activeVersion} (${modelStatus.algorithm})`
                        : typeof modelStatus?.verifiedRecordsCount === 'number'
                            ? `Model training pending (${modelStatus.verifiedRecordsCount}/${modelStatus.requiredRecordsCount || 50} verified outcomes)`
                            : (modelStatus?.message || 'Model training pending (needs 50 verified outcomes)')}
            </span>
        </div>
    ) : null;

    return (
        <div className="max-w-5xl mx-auto space-y-6 pb-16">
            <PageHeader
                eyebrow="Projects Stage"
                icon="trendingUp"
                title="Project Feasibility Intelligence"
                description="Evaluate project viability from your student profile baseline, submit post-execution outcomes, and explore what-if scenarios."
                actions={modelStatusPill}
            />

            <Tabs
                tabs={tabsConfig}
                activeKey={activeTab}
                onChange={setActiveTab}
                ariaLabel="Feasibility views"
            />

            {/* TAB 1: AUTHENTIC PROFILE FEASIBILITY */}
            {activeTab === 'profile' && (
                <div className="space-y-6">
                    <Card padding="sm" className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
                        <div className="w-full sm:w-auto flex-1">
                            <ProjectPicker
                                label="Select Project to Evaluate"
                                value={activeProjectId}
                                onChange={(pid) => setActiveProjectId(pid)}
                                className="sm:max-w-md"
                            />
                        </div>

                        {profilePrediction && (
                            <div className="text-left sm:text-right">
                                <span className="text-[11px] uppercase tracking-wide font-semibold text-ink-muted-text block">Complexity</span>
                                <Badge variant="primary" size="sm">{profilePrediction.projectComplexity}</Badge>
                            </div>
                        )}
                    </Card>

                    {!selectedProjectId && !profileLoading && user?.role === 'STUDENT' && (
                        <EmptyProjectState />
                    )}

                    {profileLoading && <SkeletonCard lines={4} />}

                    {profileError && (
                        <ErrorState
                            title="Feasibility analysis failed"
                            message={profileError}
                            onRetry={() => fetchProfileFeasibility(selectedProjectId)}
                        />
                    )}

                    {profilePrediction && !profileLoading && (
                        <div className="space-y-6">
                            {/* Enterprise Executive Outcome Banner */}
                            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                                <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
                                    <div className="min-w-0">
                                        <div className="flex flex-wrap items-center gap-2">
                                            <span className="text-xs font-bold uppercase tracking-wider text-ink-secondary-on-dark">Feasibility Outcome</span>
                                            {profilePrediction.status === 'MODEL_TRAINING_PENDING' && (
                                                HIDE_ML_TRAINING_STATUS ? (
                                                    <Badge variant="neutral" size="sm">Baseline analysis from your profile</Badge>
                                                ) : (
                                                    <Badge variant="warning" size="sm">Training Pending</Badge>
                                                )
                                            )}
                                            {(profilePrediction.inputStatus === 'INSUFFICIENT_INPUT'
                                                || profilePrediction.status === 'INSUFFICIENT_PROFILE_DATA'
                                                || profilePrediction.status === 'INSUFFICIENT_INPUT') && (
                                                <Badge variant="warning" size="sm">Insufficient Inputs</Badge>
                                            )}
                                            {profilePrediction.status === 'SUCCESS' && profilePrediction.prediction && (
                                                <Badge
                                                    size="sm"
                                                    variant={profilePrediction.prediction === 'FEASIBLE' ? 'success' : 'danger'}
                                                >
                                                    {profilePrediction.prediction}
                                                </Badge>
                                            )}
                                        </div>
                                        <h2 className="text-xl font-bold text-ink-on-dark mt-2 break-words">
                                            {profilePrediction.projectTitle}
                                        </h2>
                                        {(!HIDE_ML_TRAINING_STATUS || profilePrediction.status !== 'MODEL_TRAINING_PENDING') && (
                                            <p className="text-xs sm:text-sm text-ink-secondary-on-dark mt-1 max-w-2xl leading-relaxed">
                                                {profilePrediction.message}
                                            </p>
                                        )}
                                        {Array.isArray(profilePrediction.missingFeatures) && profilePrediction.missingFeatures.length > 0 && (
                                            <p className="text-xs font-medium text-warning mt-2">
                                                Missing or out-of-range inputs: {profilePrediction.missingFeatures.join(', ')}
                                            </p>
                                        )}
                                    </div>

                                    {profilePrediction.status === 'SUCCESS' && profilePrediction.probability !== null && (
                                        <div className="text-center sm:text-right bg-sidebar-hover p-3.5 rounded-card border border-white/10 min-w-[130px]">
                                            <span className="text-[11px] uppercase text-ink-secondary-on-dark font-bold">Probability</span>
                                            <div className="text-2xl font-extrabold text-ink-on-dark tabular-nums">
                                                {(profilePrediction.probability * 100).toFixed(1)}%
                                            </div>
                                        </div>
                                    )}
                                </div>
                            </section>

                            {/* 10 Baseline Features Snapshot */}
                            {profilePrediction.featureSnapshot && (
                                <Card>
                                    <CardHeader actions={<span className="text-xs text-ink-muted-text">10 features from database</span>}>
                                        <CardTitle>Authentic Feature Snapshot (Baseline Inputs)</CardTitle>
                                    </CardHeader>
                                    <CardBody>
                                        <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                                            {[
                                                {
                                                    label: 'Skill Level',
                                                    val: profilePrediction.featureSnapshot.student_skill_level != null
                                                        ? `${profilePrediction.featureSnapshot.student_skill_level} / 4.0`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Skill Gap',
                                                    val: profilePrediction.featureSnapshot.skill_gap != null
                                                        ? `${profilePrediction.featureSnapshot.skill_gap} pts`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Tech Familiarity',
                                                    val: profilePrediction.featureSnapshot.technology_familiarity != null
                                                        ? `${profilePrediction.featureSnapshot.technology_familiarity} / 4.0`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Available Time',
                                                    val: profilePrediction.featureSnapshot.available_hours_per_week != null
                                                        ? `${profilePrediction.featureSnapshot.available_hours_per_week} hrs/wk`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Team Size',
                                                    val: profilePrediction.featureSnapshot.team_size != null
                                                        ? `${profilePrediction.featureSnapshot.team_size} member(s)`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Requirements',
                                                    val: profilePrediction.featureSnapshot.number_of_requirements ?? 'Not recorded',
                                                },
                                                {
                                                    label: 'Features',
                                                    val: profilePrediction.featureSnapshot.number_of_features ?? 'Not recorded',
                                                },
                                                {
                                                    label: 'Estimated Effort',
                                                    val: profilePrediction.featureSnapshot.estimated_effort != null
                                                        ? `${profilePrediction.featureSnapshot.estimated_effort} hrs`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Experience',
                                                    val: profilePrediction.featureSnapshot.previous_experience != null
                                                        ? `${profilePrediction.featureSnapshot.previous_experience} yrs`
                                                        : 'Not recorded',
                                                },
                                                {
                                                    label: 'Complexity',
                                                    val: profilePrediction.featureSnapshot.project_complexity || 'Not recorded',
                                                },
                                            ].map((stat) => (
                                                <div key={stat.label} className="p-3 bg-surface-secondary rounded-card border border-border text-center">
                                                    <div className="text-xs text-ink-secondary">{stat.label}</div>
                                                    <div className="text-sm sm:text-base font-bold text-ink-primary mt-0.5">{stat.val}</div>
                                                </div>
                                            ))}
                                        </div>
                                    </CardBody>
                                </Card>
                            )}

                            {/* Explainability Factors & Recommendations */}
                            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                                <Card padding="md" className="space-y-3">
                                    <div className="flex items-center gap-2">
                                        <Icon name="checkCircle" className="w-4 h-4 text-success-fg" />
                                        <h3 className="text-xs font-bold uppercase tracking-wider text-ink-primary">Positive Signals</h3>
                                    </div>
                                    <ul className="space-y-2 text-sm sm:text-xs text-ink-secondary">
                                        {profilePrediction.positiveFactors?.length > 0 ? (
                                            profilePrediction.positiveFactors.map((f, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-success-fg">•</span>
                                                    <span>{f}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-ink-muted-text">No strong positive factors identified.</li>
                                        )}
                                    </ul>
                                </Card>

                                <Card padding="md" className="space-y-3">
                                    <div className="flex items-center gap-2">
                                        <Icon name="alertTriangle" className="w-4 h-4 text-warning-fg" />
                                        <h3 className="text-xs font-bold uppercase tracking-wider text-ink-primary">Risk Factors</h3>
                                    </div>
                                    <ul className="space-y-2 text-sm sm:text-xs text-ink-secondary">
                                        {profilePrediction.riskFactors?.length > 0 ? (
                                            profilePrediction.riskFactors.map((r, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-warning-fg">•</span>
                                                    <span>{r}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-ink-muted-text">No elevated risks identified.</li>
                                        )}
                                    </ul>
                                </Card>

                                <Card padding="md" className="space-y-3">
                                    <div className="flex items-center gap-2">
                                        <Icon name="sparkles" className="w-4 h-4 text-primary" />
                                        <h3 className="text-xs font-bold uppercase tracking-wider text-ink-primary">Recommendations</h3>
                                    </div>
                                    <ul className="space-y-2 text-sm sm:text-xs text-ink-secondary">
                                        {profilePrediction.recommendations?.length > 0 ? (
                                            profilePrediction.recommendations.map((rec, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-primary">•</span>
                                                    <span>{rec}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-ink-muted-text">Continue milestone tracking in execution dashboard.</li>
                                        )}
                                    </ul>
                                </Card>
                            </div>

                            {profilePrediction.disclaimer && (
                                <div className="p-3.5 bg-surface-secondary rounded-card text-sm sm:text-xs text-ink-secondary leading-relaxed border border-border">
                                    <strong className="text-ink-primary">Advisory Notice:</strong> {profilePrediction.disclaimer}
                                </div>
                            )}
                        </div>
                    )}

                    {/* Isolated Public-Data IT Risk Benchmark (Separate section from production feasibility) */}
                    {selectedProjectId && (
                        <Card className="border-warning/40 border-dashed bg-surface">
                            <CardHeader
                                actions={
                                    publicRiskStatus?.metrics ? (
                                        <div className="flex flex-wrap gap-2 text-[11px] font-medium text-ink-secondary">
                                            <Badge variant="neutral" size="sm">
                                                Test Acc: {((publicRiskStatus.metrics.test_accuracy || 0) * 100).toFixed(1)}%
                                            </Badge>
                                            <Badge variant="neutral" size="sm">
                                                Majority Baseline: {((publicRiskStatus.metrics.majority_baseline_accuracy || 0) * 100).toFixed(1)}%
                                            </Badge>
                                        </div>
                                    ) : null
                                }
                            >
                                <div className="flex flex-wrap items-center gap-2 mb-1">
                                    <Badge variant="warning" size="sm" icon="alertTriangle">
                                        Estimated from public IT-project data. Not a ProjectGuard-verified model.
                                    </Badge>
                                </div>
                                <CardTitle>Public-Data IT Project Risk Estimate</CardTitle>
                                <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                                    Experimental enterprise benchmark trained solely on overlapping public Mendeley features
                                    {!HIDE_ML_TRAINING_STATUS
                                        ? "; completely separate from ProjectGuard's verified outcome model and 50-record gate."
                                        : '.'}
                                </p>
                            </CardHeader>

                            <CardBody className="space-y-4">
                                {publicRiskLoading ? (
                                    <SkeletonCard lines={2} />
                                ) : publicRiskError ? (
                                    <ErrorState message={publicRiskError} onRetry={() => fetchPublicRiskBenchmark(selectedProjectId)} />
                                ) : publicRiskPrediction?.status === 'MODEL_UNAVAILABLE' || publicRiskPrediction?.status === 'UNREACHABLE' ? (
                                    <UnavailableState
                                        title="Public-data risk model unavailable"
                                        message={publicRiskPrediction.message || 'Model artifact or Python ML service is unavailable.'}
                                    />
                                ) : publicRiskPrediction?.status === 'INSUFFICIENT_INPUT' ? (
                                    <UnavailableState
                                        tone="warning"
                                        title="Insufficient real inputs for public-data estimate"
                                        message={`${publicRiskPrediction.message}${
                                            Array.isArray(publicRiskPrediction.missing_features) && publicRiskPrediction.missing_features.length > 0
                                                ? ` Missing fields: ${publicRiskPrediction.missing_features.join(', ')}`
                                                : ''
                                        }`}
                                    />
                                ) : publicRiskPrediction?.status === 'SUCCESS' ? (
                                    <div className="space-y-4">
                                        <div className="p-4 rounded-card border border-warning/30 bg-warning-bg/50 flex flex-wrap items-center justify-between gap-4">
                                            <div>
                                                <div className="text-xs font-bold text-warning-fg">
                                                    {publicRiskPrediction.label || 'Estimated from public IT-project data. Not a ProjectGuard-verified model.'}
                                                </div>
                                                <div className="mt-1.5 flex items-center gap-2">
                                                    <span className="text-xs text-ink-secondary">Estimated Risk Level:</span>
                                                    <Badge
                                                        size="sm"
                                                        variant={
                                                            publicRiskPrediction.risk_level === 'high'
                                                                ? 'danger'
                                                                : publicRiskPrediction.risk_level === 'medium'
                                                                    ? 'warning'
                                                                    : 'success'
                                                        }
                                                    >
                                                        {publicRiskPrediction.risk_level?.toUpperCase()}
                                                    </Badge>
                                                    {publicRiskPrediction.probability != null && (
                                                        <span className="text-xs font-semibold text-ink-primary">
                                                            ({(publicRiskPrediction.probability * 100).toFixed(1)}%)
                                                        </span>
                                                    )}
                                                </div>
                                            </div>
                                            {publicRiskPrediction.probabilities && (
                                                <div className="w-full sm:w-64">
                                                    <ChartWrapper
                                                        items={[
                                                            { label: 'Low Risk', value: (publicRiskPrediction.probabilities.low || 0) * 100, text: `${((publicRiskPrediction.probabilities.low || 0) * 100).toFixed(1)}%`, tone: 'success' },
                                                            { label: 'Medium Risk', value: (publicRiskPrediction.probabilities.medium || 0) * 100, text: `${((publicRiskPrediction.probabilities.medium || 0) * 100).toFixed(1)}%`, tone: 'warning' },
                                                            { label: 'High Risk', value: (publicRiskPrediction.probabilities.high || 0) * 100, text: `${((publicRiskPrediction.probabilities.high || 0) * 100).toFixed(1)}%`, tone: 'danger' },
                                                        ]}
                                                    />
                                                </div>
                                            )}
                                        </div>

                                        {publicRiskPrediction.features_used && (
                                            <div className="text-xs text-ink-secondary">
                                                <span className="font-semibold text-ink-primary">Overlapping Features Used:</span>{' '}
                                                complexity={String(publicRiskPrediction.features_used.complexity)},{' '}
                                                project_type={String(publicRiskPrediction.features_used.project_type)},{' '}
                                                team_size={String(publicRiskPrediction.features_used.team_size)},{' '}
                                                planned_duration_months={String(publicRiskPrediction.features_used.planned_duration_months)},{' '}
                                                planned_effort_hours={String(publicRiskPrediction.features_used.planned_effort_hours)},{' '}
                                                team_avg_experience_years={publicRiskPrediction.features_used.team_avg_experience_years ?? 'imputed (unrecorded)'}
                                            </div>
                                        )}

                                        {publicRiskPrediction.model_metrics && (
                                            <div className="p-3 bg-surface-secondary border border-border rounded-card text-xs text-ink-secondary space-y-1">
                                                <div className="font-semibold text-ink-primary">
                                                    Real Model Performance ({publicRiskPrediction.model_metrics.algorithm}):
                                                    {' '}Accuracy {((publicRiskPrediction.model_metrics.test_accuracy || 0) * 100).toFixed(1)}%
                                                    {' '}vs Majority Baseline {((publicRiskPrediction.model_metrics.majority_baseline_accuracy || 0) * 100).toFixed(1)}%
                                                    {' '}· Macro F1 {publicRiskPrediction.model_metrics.macro_f1}
                                                </div>
                                                {publicRiskPrediction.model_metrics.per_class_recall && (
                                                    <div>
                                                        Per-Class Recall: low {(publicRiskPrediction.model_metrics.per_class_recall.low * 100).toFixed(1)}%
                                                        {' '}· medium {(publicRiskPrediction.model_metrics.per_class_recall.medium * 100).toFixed(1)}%
                                                        {' '}· high {(publicRiskPrediction.model_metrics.per_class_recall.high * 100).toFixed(1)}%
                                                    </div>
                                                )}
                                            </div>
                                        )}

                                        {Array.isArray(publicRiskPrediction.out_of_distribution_warnings) && publicRiskPrediction.out_of_distribution_warnings.length > 0 && (
                                            <ul className="list-disc list-inside text-sm sm:text-xs text-warning-fg space-y-0.5">
                                                {publicRiskPrediction.out_of_distribution_warnings.map((w, idx) => (
                                                    <li key={idx}>{w}</li>
                                                ))}
                                            </ul>
                                        )}

                                        {Array.isArray(publicRiskPrediction.limitations) && publicRiskPrediction.limitations.length > 0 && (
                                            <div className="pt-2 border-t border-divider text-xs text-ink-secondary space-y-1">
                                                <div className="font-semibold text-ink-primary">Dataset &amp; Licensing Limitations:</div>
                                                {publicRiskPrediction.limitations.map((lim, idx) => (
                                                    <div key={idx}>• {lim}</div>
                                                ))}
                                            </div>
                                        )}
                                    </div>
                                ) : (
                                    <UnavailableState
                                        title="Public-data risk model unavailable"
                                        message="Select a project to inspect the public-data enterprise risk estimate."
                                    />
                                )}
                            </CardBody>
                        </Card>
                    )}
                </div>
            )}

            {/* TAB 2: SUBMIT COMPLETED PROJECT OUTCOME */}
            {activeTab === 'submit_outcome' && (
                <Card>
                    <CardHeader>
                        <p className="text-sm sm:text-xs font-semibold uppercase tracking-wider text-primary">
                            Feasibility Real-World Data Collection
                        </p>
                        <CardTitle>Submit Project Execution Outcome</CardTitle>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                            Record your actual post-execution project results. Submitted records are verified by evaluators to train the production ML model.
                        </p>
                    </CardHeader>
                    <CardBody className="space-y-5">
                        {submissionSuccess && (
                            <div role="status" className="p-4 bg-success-bg border border-success/30 rounded-card text-xs text-success-fg font-medium">
                                {submissionSuccess}
                            </div>
                        )}

                        {submissionError && <ErrorState title="Validation error" message={submissionError} />}

                        <form onSubmit={handleOutcomeSubmit} className="space-y-5">
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                                <div>
                                    {recommendedProjects.length > 0 ? (
                                        <ProjectPicker
                                            label="Project *"
                                            allowEmpty
                                            emptyLabel="Select Completed Project"
                                            updateContext={false}
                                            value={submissionData.projectId}
                                            onChange={(pid) => setSubmissionData(prev => ({ ...prev, projectId: pid ? String(pid) : '' }))}
                                        />
                                    ) : (
                                        <Input
                                            label="Project"
                                            required
                                            type="number"
                                            placeholder="Project ID"
                                            value={submissionData.projectId}
                                            onChange={(e) => setSubmissionData(prev => ({ ...prev, projectId: e.target.value }))}
                                        />
                                    )}
                                </div>

                                <Input
                                    label="Completion Date"
                                    required
                                    type="date"
                                    value={submissionData.actualCompletionDate}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, actualCompletionDate: e.target.value }))}
                                />

                                <Input
                                    label="Actual Effort Hours"
                                    required
                                    type="number"
                                    step="0.5"
                                    min="1"
                                    value={submissionData.actualEffortHours}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, actualEffortHours: e.target.value }))}
                                />

                                <Select
                                    label="Final Completion Status"
                                    required
                                    value={submissionData.finalCompletionStatus}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, finalCompletionStatus: e.target.value }))}
                                >
                                    <option value="COMPLETED">COMPLETED (All core features delivered)</option>
                                    <option value="PARTIALLY_COMPLETED">PARTIALLY COMPLETED (Some deliverables omitted)</option>
                                    <option value="FAILED">FAILED (Non-functional or critical failure)</option>
                                    <option value="ABANDONED">ABANDONED (Discontinued)</option>
                                </Select>

                                <Input
                                    label="Requirements Achieved"
                                    required
                                    type="number"
                                    min="0"
                                    value={submissionData.requirementsAchieved}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, requirementsAchieved: e.target.value }))}
                                />

                                <Input
                                    label="Features Completed"
                                    required
                                    type="number"
                                    min="0"
                                    value={submissionData.featuresCompleted}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, featuresCompleted: e.target.value }))}
                                />

                                <Input
                                    label="Timeline Variance (Days)"
                                    type="number"
                                    placeholder="0 = on time, +days = delayed"
                                    value={submissionData.timelineVarianceDays}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, timelineVarianceDays: e.target.value }))}
                                />
                            </div>

                            <Textarea
                                label="Quality & Acceptance Evidence (Repository link, live demo, report, or test run)"
                                required
                                rows={3}
                                value={submissionData.evidence}
                                onChange={(e) => setSubmissionData(prev => ({ ...prev, evidence: e.target.value }))}
                                placeholder="e.g. GitHub repository URL, automated test summary, working demonstration..."
                                hint="Minimum 10 characters required. Evaluators verify this evidence before validation."
                            />

                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                                <Textarea
                                    label="Technical Difficulties Encountered"
                                    rows={2}
                                    value={submissionData.technicalDifficulties}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, technicalDifficulties: e.target.value }))}
                                    placeholder="Unfamiliar libraries, integration hurdles..."
                                />
                                <Textarea
                                    label="Resource Limitations / Delay Reasons"
                                    rows={2}
                                    value={submissionData.resourceLimitations}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, resourceLimitations: e.target.value }))}
                                    placeholder="Hardware availability, schedule compression..."
                                />
                            </div>

                            <div className="flex items-center justify-end gap-3 pt-4 border-t border-divider">
                                <Button type="submit" size="md" className="min-h-[44px]" loading={submittingOutcome}>
                                    {submittingOutcome ? 'Submitting...' : 'Submit Outcome for Verification'}
                                </Button>
                            </div>
                        </form>
                    </CardBody>
                </Card>
            )}

            {/* TAB 3: MY SUBMISSIONS HISTORY */}
            {activeTab === 'my_submissions' && (() => {
                const subTotalPages = Math.max(1, Math.ceil(filteredSubmissions.length / SUB_PAGE_SIZE));
                const safeSubPage = Math.min(subPage, subTotalPages - 1);
                const pagedSubmissions = filteredSubmissions.slice(safeSubPage * SUB_PAGE_SIZE, (safeSubPage + 1) * SUB_PAGE_SIZE);
                return (
                <Card>
                    <CardHeader
                        actions={
                            mySubmissions.length > 0 ? (
                                <div className="flex flex-col sm:flex-row flex-wrap gap-2 w-full sm:w-auto">
                                    <Input
                                        type="search"
                                        aria-label="Search submitted outcomes"
                                        placeholder="Search project..."
                                        value={subQuery}
                                        onChange={(e) => {
                                            setSubQuery(e.target.value);
                                            setSubPage(0);
                                        }}
                                        containerClassName="w-full sm:w-44"
                                    />
                                    <Select
                                        aria-label="Filter submissions by validation status"
                                        value={subStatusFilter}
                                        onChange={(e) => {
                                            setSubStatusFilter(e.target.value);
                                            setSubPage(0);
                                        }}
                                        containerClassName="w-full sm:w-44"
                                    >
                                        <option value="ALL">All statuses</option>
                                        <option value="VALIDATED">Validated</option>
                                        <option value="SUBMITTED_FOR_VERIFICATION">Submitted</option>
                                        <option value="REJECTED">Rejected</option>
                                    </Select>
                                </div>
                            ) : null
                        }
                    >
                        <CardTitle>Submitted Outcomes History</CardTitle>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                            Verification status and evaluator notes for your completed projects
                        </p>
                    </CardHeader>
                    <CardBody className="space-y-4">
                        {submissionsLoading ? (
                            <SkeletonTable rows={3} cols={5} />
                        ) : filteredSubmissions.length === 0 ? (
                            <EmptyState
                                icon="folderOpen"
                                title={mySubmissions.length === 0 ? 'No project outcomes submitted yet' : 'No matching submissions'}
                                description={
                                    mySubmissions.length === 0
                                        ? 'When you complete a project, submit your outcome deliverables in the "Submit Project Outcome" tab.'
                                        : 'Clear search or status filters to see all submitted records.'
                                }
                            />
                        ) : (
                            <>
                                <Table stackOnMobile ariaLabel="Submitted outcomes history">
                                    <TableHead>
                                        <TableRow>
                                            <TableHeader>Project</TableHeader>
                                            <TableHeader>Effort</TableHeader>
                                            <TableHeader>Requirements</TableHeader>
                                            <TableHeader>Status</TableHeader>
                                            <TableHeader>Verified Outcome</TableHeader>
                                            <TableHeader>Auditor Notes</TableHeader>
                                        </TableRow>
                                    </TableHead>
                                    <TableBody>
                                        {pagedSubmissions.map((sub) => (
                                            <TableRow key={sub.id} className="text-sm sm:text-xs">
                                                <TableCell label="Project" className="font-semibold text-ink-primary">
                                                    {sub.projectTitle || `Project #${sub.projectId}`}
                                                </TableCell>
                                                <TableCell label="Effort" className="text-ink-secondary">
                                                    {sub.actualEffortHours ? `${sub.actualEffortHours} hrs` : `${sub.estimatedEffort || '-'} hrs (est)`}
                                                </TableCell>
                                                <TableCell label="Requirements" className="text-ink-secondary">
                                                    {sub.requirementsAchieved != null ? `${sub.requirementsAchieved} / ${sub.numberOfRequirements || '-'}` : '-'}
                                                </TableCell>
                                                <TableCell label="Status">
                                                    <Badge
                                                        size="sm"
                                                        variant={
                                                            sub.validationStatus === 'VALIDATED'
                                                                ? 'success'
                                                                : sub.validationStatus === 'SUBMITTED_FOR_VERIFICATION'
                                                                    ? 'info'
                                                                    : sub.validationStatus === 'REJECTED'
                                                                        ? 'danger'
                                                                        : 'warning'
                                                        }
                                                    >
                                                        {sub.validationStatus}
                                                    </Badge>
                                                </TableCell>
                                                <TableCell label="Verified Outcome" className="font-semibold">
                                                    {sub.actualOutcome ? (
                                                        <Badge size="sm" variant={sub.actualOutcome === 'FEASIBLE' ? 'success' : 'danger'}>
                                                            {sub.actualOutcome}
                                                        </Badge>
                                                    ) : (
                                                        <span className="text-ink-muted-text">Pending Review</span>
                                                    )}
                                                </TableCell>
                                                <TableCell label="Auditor Notes" className="text-ink-secondary max-w-xs truncate">
                                                    {sub.rejectionReason || sub.verificationNotes || sub.labelNotes || '—'}
                                                </TableCell>
                                            </TableRow>
                                        ))}
                                    </TableBody>
                                </Table>
                                {subTotalPages > 1 && (
                                    <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
                                        <span className="text-xs text-ink-secondary">
                                            Showing {safeSubPage * SUB_PAGE_SIZE + 1}–{Math.min(filteredSubmissions.length, (safeSubPage + 1) * SUB_PAGE_SIZE)} of {filteredSubmissions.length}
                                        </span>
                                        <div className="flex items-center gap-2">
                                            <Button
                                                variant="outline"
                                                size="md"
                                                className="min-h-[44px]"
                                                disabled={safeSubPage === 0}
                                                onClick={() => setSubPage((p) => Math.max(0, p - 1))}
                                            >
                                                Previous
                                            </Button>
                                            <span className="text-xs font-medium text-ink-secondary">
                                                Page {safeSubPage + 1} of {subTotalPages}
                                            </span>
                                            <Button
                                                variant="outline"
                                                size="md"
                                                className="min-h-[44px]"
                                                disabled={safeSubPage >= subTotalPages - 1}
                                                onClick={() => setSubPage((p) => Math.min(subTotalPages - 1, p + 1))}
                                            >
                                                Next
                                            </Button>
                                        </div>
                                    </div>
                                )}
                            </>
                        )}
                    </CardBody>
                </Card>
                );
            })()}

            {/* TAB 4: WHAT-IF SIMULATOR STUDIO */}
            {activeTab === 'simulator' && (
                <div className="space-y-6">
                    <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-4 sm:p-5 flex flex-wrap items-center justify-between gap-3">
                        <div>
                            <h2 className="text-sm sm:text-base font-bold text-ink-on-dark">What-If Simulation Studio</h2>
                            <p className="text-sm sm:text-xs text-ink-secondary-on-dark">Manually tune individual feature inputs to test model behavior.</p>
                        </div>
                        <button
                            type="button"
                            onClick={loadDemoProject}
                            className="inline-flex items-center justify-center gap-2 min-h-[44px] px-3.5 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm sm:text-xs font-semibold transition-colors cursor-pointer"
                        >
                            <Icon name="sparkles" className="w-3.5 h-3.5 text-accent" />
                            <span>Load Benchmark Data</span>
                        </button>
                    </section>

                    {message && (
                        <div role="status" className="p-3 bg-success-bg border border-success/30 rounded-card text-xs text-success-fg font-medium">
                            {message}
                        </div>
                    )}

                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                        <Card padding="md" className="lg:col-span-2">
                            <form onSubmit={handleSimPredict} className="space-y-4">
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                                    <Input label="Student Skill Level (1.0 - 4.0)" type="number" step="0.1" min="1.0" max="4.0" name="student_skill_level" value={formData.student_skill_level} onChange={handleSimChange} required />
                                    <Input label="Skill Gap (0.0 - 25.0)" type="number" step="0.1" min="0.0" max="25.0" name="skill_gap" value={formData.skill_gap} onChange={handleSimChange} required />
                                    <Select label="Project Complexity" name="project_complexity" value={formData.project_complexity} onChange={handleSimChange}>
                                        <option value="EASY">EASY</option>
                                        <option value="MEDIUM">MEDIUM</option>
                                        <option value="HARD">HARD</option>
                                    </Select>
                                    <Input label="Team Size" type="number" min="1" max="20" name="team_size" value={formData.team_size} onChange={handleSimChange} required />
                                    <Input label="Weekly Hours Available" type="number" step="0.5" min="1.0" max="80.0" name="available_hours_per_week" value={formData.available_hours_per_week} onChange={handleSimChange} required />
                                    <Input label="Technology Familiarity (1.0 - 4.0)" type="number" step="0.1" min="1.0" max="4.0" name="technology_familiarity" value={formData.technology_familiarity} onChange={handleSimChange} required />
                                    <Input label="Number of Requirements" type="number" min="1" max="30" name="number_of_requirements" value={formData.number_of_requirements} onChange={handleSimChange} required />
                                    <Input label="Number of Features" type="number" min="1" max="20" name="number_of_features" value={formData.number_of_features} onChange={handleSimChange} required />
                                    <Input label="Previous Experience (Years)" type="number" step="0.5" min="0.0" max="50.0" name="previous_experience" value={formData.previous_experience} onChange={handleSimChange} required />
                                    <Input label="Estimated Effort (Hours)" type="number" step="5.0" min="1.0" max="1000.0" name="estimated_effort" value={formData.estimated_effort} onChange={handleSimChange} required />
                                </div>

                                <div className="pt-2">
                                    <Button type="submit" loading={loading} className="w-full min-h-[44px]">
                                        {loading ? 'Evaluating Model...' : 'Predict Feasibility (Simulation)'}
                                    </Button>
                                </div>
                            </form>
                        </Card>

                        <div className="space-y-4">
                            {error && <ErrorState title="Simulation status" message={error} />}

                            {simResult ? (
                                <Card padding="md" className="space-y-4">
                                    <div className="text-center pb-4 border-b border-divider">
                                        <span className="text-[11px] uppercase text-ink-muted-text font-bold">Predicted Outcome</span>
                                        <div className="mt-1.5">
                                            <Badge size="md" variant={simResult.prediction === 'FEASIBLE' ? 'success' : 'danger'}>
                                                {simResult.prediction === 'FEASIBLE' ? 'FEASIBLE' : 'NOT FEASIBLE'}
                                            </Badge>
                                        </div>
                                        <p className="text-xs text-ink-secondary mt-1.5">
                                            Model: {simResult.modelVersion || 'Active'} ({simResult.algorithm || 'Classifier'})
                                        </p>
                                    </div>

                                    {simResult.probability !== null && (
                                        <div className="space-y-1.5">
                                            <div className="flex justify-between text-xs font-bold">
                                                <span className="text-ink-secondary">Confidence:</span>
                                                <span className="text-primary">{(simResult.probability * 100).toFixed(1)}%</span>
                                            </div>
                                            <div className="h-2.5 bg-surface-subtle rounded-full overflow-hidden">
                                                <div
                                                    className={`h-full rounded-full ${simResult.prediction === 'FEASIBLE' ? 'bg-success' : 'bg-danger'}`}
                                                    style={{ width: `${Math.min(100, simResult.probability * 100)}%` }}
                                                />
                                            </div>
                                        </div>
                                    )}

                                    {simResult.riskFactors?.length > 0 && (
                                        <div className="space-y-2">
                                            <span className="text-[11px] uppercase font-bold text-ink-secondary">Key Risk Signals</span>
                                            <ul className="text-xs space-y-1 bg-warning-bg p-3 rounded-card border border-warning/30 text-warning-fg">
                                                {simResult.riskFactors.map((r, i) => (
                                                    <li key={i}>• {r}</li>
                                                ))}
                                            </ul>
                                        </div>
                                    )}
                                </Card>
                            ) : (
                                <EmptyState
                                    icon="cpu"
                                    title="Simulator Ready"
                                    description="Adjust the 10 parameters and run prediction to view model response."
                                />
                            )}
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default ProjectFeasibilityPredictor;
