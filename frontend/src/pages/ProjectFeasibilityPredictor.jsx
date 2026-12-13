import React, { useState, useEffect, useCallback, useContext } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import mlModelService from '../services/mlModelService';
import studentService from '../services/studentService';
import mlDatasetService from '../services/mlDatasetService';

const VALID_FEASIBILITY_TABS = new Set(['profile', 'submit_outcome', 'my_submissions', 'simulator']);

const ProjectFeasibilityPredictor = () => {
    const [searchParams, setSearchParams] = useSearchParams();
    const initialTab = VALID_FEASIBILITY_TABS.has(searchParams.get('tab')) ? searchParams.get('tab') : 'profile';
    const [activeTab, setActiveTabState] = useState(initialTab); // 'profile' | 'submit_outcome' | 'my_submissions' | 'simulator'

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

    // ── Simulation / What-If Form State ──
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
        estimated_effort: 160.0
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

    // ── Outcome Submission Form State ──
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
        submissionNotes: ''
    });
    const [submittingOutcome, setSubmittingOutcome] = useState(false);
    const [submissionError, setSubmissionError] = useState(null);
    const [submissionSuccess, setSubmissionSuccess] = useState(null);

    // ── Student Submissions History State ──
    const [mySubmissions, setMySubmissions] = useState([]);
    const [submissionsLoading, setSubmissionsLoading] = useState(false);

    // ── Initial Data Load ──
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
                        requiredRecordsCount: 50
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
                        team_size: p.teamSize || prev.team_size
                    }));
                }
            } catch {
                // ignore
            } finally {
                setStatusLoading(false);
            }
        };

        initData();
    }, []);

    useEffect(() => {
        if (activeProjectId) {
            setSubmissionData(prev => prev.projectId ? prev : { ...prev, projectId: String(activeProjectId) });
        }
    }, [activeProjectId]);

    // ── Fetch Profile-based Feasibility ──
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

    useEffect(() => {
        if (selectedProjectId && activeTab === 'profile') {
            fetchProfileFeasibility(selectedProjectId);
        } else if (!selectedProjectId) {
            setProfilePrediction(null);
        }
    }, [selectedProjectId, activeTab, fetchProfileFeasibility]);

    // ── Fetch My Submissions ──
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

    // ── Handle Outcome Submission ──
    const handleOutcomeSubmit = async (e) => {
        e.preventDefault();
        setSubmittingOutcome(true);
        setSubmissionError(null);
        setSubmissionSuccess(null);

        if (!submissionData.projectId) {
            setSubmissionError('Please select a project to submit outcome for.');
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
                submissionNotes: submissionData.submissionNotes
            };

            await mlDatasetService.submitOutcome(payload);
            setSubmissionSuccess('Project outcome successfully submitted for evaluation and verification! An authorized evaluator will review your evidence.');
            setSubmissionData(prev => ({
                ...prev,
                evidence: '',
                technicalDifficulties: '',
                resourceLimitations: '',
                delayReasons: '',
                submissionNotes: ''
            }));
            loadMySubmissions();
        } catch (err) {
            setSubmissionError(err.response?.data?.message || err.message || 'Failed to submit outcome.');
        } finally {
            setSubmittingOutcome(false);
        }
    };

    // ── Handle Simulation Predict ──
    const handleSimChange = (e) => {
        const { name, value } = e.target;
        setFormData(prev => ({
            ...prev,
            [name]: name === 'project_complexity'
                ? value
                : (['team_size', 'number_of_requirements', 'number_of_features'].includes(name)
                    ? parseInt(value, 10) || 0
                    : parseFloat(value) || 0)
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
                estimated_effort: Number(formData.estimated_effort)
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
                setError('No trained ML model is currently active in the registry. Production training is pending authentic verified dataset collection (Minimum 50 records required).');
            } else if (err.response?.status === 503 || err.response?.data?.status === 'UNREACHABLE') {
                setError('ML Service is currently offline or unreachable. Please verify Python FastAPI service is running on port 8000.');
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
            estimated_effort: 90.0
        });
        setMessage("Loaded benchmark data for 'Non-Invasive Industrial Machine Health Monitoring'");
        setError(null);
    };

    return (
        <div className="max-w-5xl mx-auto space-y-8 pb-16 animate-fadeIn">
            {/* Header */}
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b pb-6">
                <div>
                    <div className="flex items-center gap-2">
                        <span className="px-2.5 py-1 text-xs font-bold rounded-full bg-indigo-100 text-indigo-800">Feasibility</span>
                        <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">Project Feasibility Intelligence</h1>
                    </div>
                    <p className="text-slate-600 text-sm mt-1">
                        Evaluate real project viability from authentic student profile baselines, submit verified outcomes, and explore what-if scenarios.
                    </p>
                </div>

                {/* Model Status Pill */}
                <div className="flex items-center gap-2 bg-slate-50 border border-slate-200 px-3 py-1.5 rounded-xl text-xs font-medium w-fit">
                    <span className={`w-2 h-2 rounded-full ${modelStatus?.modelAvailable ? 'bg-emerald-500 animate-pulse' : 'bg-amber-500'}`} />
                    <span className="text-slate-700">
                        {statusLoading
                            ? 'Checking model...'
                            : modelStatus?.modelAvailable
                                ? `Active: ${modelStatus.activeVersion} (${modelStatus.algorithm})`
                                : typeof modelStatus?.verifiedRecordsCount === 'number'
                                    ? `Model training pending (${modelStatus.verifiedRecordsCount}/${modelStatus.requiredRecordsCount || 50} verified outcomes)`
                                    : (modelStatus?.message || 'Model training pending (needs 50 verified outcomes)')}
                    </span>
                </div>
            </div>

            {/* Navigation Tabs */}
            <div className="flex border-b border-gray-200 gap-2 overflow-x-auto">
                <button
                    onClick={() => setActiveTab('profile')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        activeTab === 'profile'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>🎯</span> Authentic Profile Feasibility
                </button>
                <button
                    onClick={() => setActiveTab('submit_outcome')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        activeTab === 'submit_outcome'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>📝</span> Submit Project Outcome
                </button>
                <button
                    onClick={() => setActiveTab('my_submissions')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        activeTab === 'my_submissions'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>📋</span> My Submissions ({mySubmissions.length})
                </button>
                <button
                    onClick={() => setActiveTab('simulator')}
                    className={`py-3 px-4 text-xs sm:text-sm font-bold border-b-2 transition-all whitespace-nowrap flex items-center gap-2 ${
                        activeTab === 'simulator'
                            ? 'border-indigo-600 text-indigo-600'
                            : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                >
                    <span>🧪</span> What-If Simulator
                </button>
            </div>

            {/* ══════════════════════════════════════════════════════════════════════ */}
            {/* TAB 1: AUTHENTIC PROFILE FEASIBILITY                                  */}
            {/* ══════════════════════════════════════════════════════════════════════ */}
            {activeTab === 'profile' && (
                <div className="space-y-6">
                    {/* Project Selector Bar */}
                    <div className="p-4 bg-white rounded-2xl border border-gray-100 shadow-sm flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
                        <div className="w-full sm:w-auto flex-1">
                            <ProjectPicker
                                label="Select Project to Evaluate"
                                value={activeProjectId}
                                onChange={(pid) => setActiveProjectId(pid)}
                                className="sm:max-w-md"
                            />
                        </div>

                        {profilePrediction && (
                            <div className="text-right">
                                <span className="text-2xs uppercase tracking-wide font-bold text-slate-400">Complexity</span>
                                <div className="text-sm font-bold text-indigo-700">{profilePrediction.projectComplexity}</div>
                            </div>
                        )}
                    </div>

                    {!selectedProjectId && !profileLoading && user?.role === 'STUDENT' && (
                        <EmptyProjectState />
                    )}

                    {profileLoading && (
                        <div className="p-12 text-center bg-white rounded-2xl border border-gray-100 text-slate-500 text-sm">
                            <div className="inline-block animate-spin text-2xl mb-2">⏳</div>
                            <p>Analyzing student competencies, skill gaps, and project complexity...</p>
                        </div>
                    )}

                    {profileError && (
                        <div className="p-4 bg-red-50 border border-red-200 rounded-2xl text-xs text-red-700">
                            {profileError}
                        </div>
                    )}

                    {profilePrediction && !profileLoading && (
                        <div className="space-y-6">
                            {/* Feasibility Result Banner */}
                            <div className={`p-6 rounded-2xl border ${
                                profilePrediction.status === 'MODEL_TRAINING_PENDING'
                                || profilePrediction.status === 'INSUFFICIENT_PROFILE_DATA'
                                || profilePrediction.status === 'INSUFFICIENT_INPUT'
                                || profilePrediction.inputStatus === 'INSUFFICIENT_INPUT'
                                    ? 'bg-amber-50/80 border-amber-200'
                                    : profilePrediction.prediction === 'FEASIBLE'
                                        ? 'bg-emerald-50/80 border-emerald-200'
                                        : 'bg-rose-50/80 border-rose-200'
                            }`}>
                                <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
                                    <div>
                                        <div className="flex flex-wrap items-center gap-2">
                                            <span className="text-xs font-bold uppercase tracking-wider text-slate-600">Feasibility Outcome</span>
                                            {profilePrediction.status === 'MODEL_TRAINING_PENDING' && (
                                                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-200 text-amber-900">
                                                    Training Pending
                                                </span>
                                            )}
                                            {(profilePrediction.inputStatus === 'INSUFFICIENT_INPUT'
                                                || profilePrediction.status === 'INSUFFICIENT_PROFILE_DATA'
                                                || profilePrediction.status === 'INSUFFICIENT_INPUT') && (
                                                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-200 text-amber-900">
                                                    Insufficient Inputs
                                                </span>
                                            )}
                                            {profilePrediction.status === 'SUCCESS' && profilePrediction.prediction && (
                                                <span className={`px-2.5 py-0.5 rounded-full text-xs font-extrabold ${
                                                    profilePrediction.prediction === 'FEASIBLE' ? 'bg-emerald-200 text-emerald-900' : 'bg-rose-200 text-rose-900'
                                                }`}>
                                                    {profilePrediction.prediction}
                                                </span>
                                            )}
                                        </div>
                                        <h3 className="text-xl font-black text-slate-900 mt-1">
                                            {profilePrediction.projectTitle}
                                        </h3>
                                        <p className="text-xs text-slate-600 mt-1 max-w-2xl leading-relaxed">
                                            {profilePrediction.message}
                                        </p>
                                        {Array.isArray(profilePrediction.missingFeatures) && profilePrediction.missingFeatures.length > 0 && (
                                            <p className="text-xs font-medium text-amber-900 mt-2">
                                                Missing or out-of-range inputs: {profilePrediction.missingFeatures.join(', ')}
                                            </p>
                                        )}
                                    </div>

                                    {profilePrediction.status === 'SUCCESS' && profilePrediction.probability !== null && (
                                        <div className="text-center sm:text-right bg-white p-3 rounded-xl border border-gray-100 shadow-sm min-w-[120px]">
                                            <span className="text-2xs uppercase text-slate-400 font-bold">Probability</span>
                                            <div className="text-2xl font-black text-indigo-600">
                                                {(profilePrediction.probability * 100).toFixed(1)}%
                                            </div>
                                        </div>
                                    )}
                                </div>
                            </div>

                            {/* 10 Baseline Features Snapshot */}
                            {profilePrediction.featureSnapshot && (
                                <div className="bg-white p-6 rounded-2xl border border-gray-100 shadow-sm space-y-4">
                                    <div className="flex items-center justify-between">
                                        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                                            Authentic Feature Snapshot (Baseline Inputs)
                                        </h4>
                                        <span className="text-2xs text-slate-400">10 supervised features extracted from database</span>
                                    </div>

                                    <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Skill Level</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.student_skill_level != null
                                                    ? `${profilePrediction.featureSnapshot.student_skill_level} / 4.0`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Skill Gap</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.skill_gap != null
                                                    ? `${profilePrediction.featureSnapshot.skill_gap} pts`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Tech Familiarity</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.technology_familiarity != null
                                                    ? `${profilePrediction.featureSnapshot.technology_familiarity} / 4.0`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Available Time</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.available_hours_per_week != null
                                                    ? `${profilePrediction.featureSnapshot.available_hours_per_week} hrs/wk`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Team Size</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.team_size != null
                                                    ? `${profilePrediction.featureSnapshot.team_size} member(s)`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Requirements</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.number_of_requirements != null
                                                    ? profilePrediction.featureSnapshot.number_of_requirements
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Features</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.number_of_features != null
                                                    ? profilePrediction.featureSnapshot.number_of_features
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Estimated Effort</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.estimated_effort != null
                                                    ? `${profilePrediction.featureSnapshot.estimated_effort} hrs`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Experience</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.previous_experience != null
                                                    ? `${profilePrediction.featureSnapshot.previous_experience} yrs`
                                                    : 'Not recorded'}
                                            </div>
                                        </div>
                                        <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-center">
                                            <div className="text-xs text-slate-500">Complexity</div>
                                            <div className="text-base font-black text-slate-800 mt-0.5">
                                                {profilePrediction.featureSnapshot.project_complexity || 'Not recorded'}
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            )}

                            {/* Explainability Factors & Recommendations */}
                            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                                {/* Positive Factors */}
                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <div className="flex items-center gap-2">
                                        <span className="text-emerald-600 font-bold text-lg">✓</span>
                                        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">Positive Signals</h4>
                                    </div>
                                    <ul className="space-y-2 text-xs text-slate-600">
                                        {profilePrediction.positiveFactors?.length > 0 ? (
                                            profilePrediction.positiveFactors.map((f, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-emerald-500">•</span>
                                                    <span>{f}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-slate-400 italic">No strong positive factors identified.</li>
                                        )}
                                    </ul>
                                </div>

                                {/* Risk Factors */}
                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <div className="flex items-center gap-2">
                                        <span className="text-amber-600 font-bold text-lg">⚠️</span>
                                        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">Risk Factors</h4>
                                    </div>
                                    <ul className="space-y-2 text-xs text-slate-600">
                                        {profilePrediction.riskFactors?.length > 0 ? (
                                            profilePrediction.riskFactors.map((r, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-amber-500">•</span>
                                                    <span>{r}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-slate-400 italic">No elevated risks identified.</li>
                                        )}
                                    </ul>
                                </div>

                                {/* Actionable Recommendations */}
                                <div className="bg-white p-5 rounded-2xl border border-gray-100 shadow-sm space-y-3">
                                    <div className="flex items-center gap-2">
                                        <span className="text-indigo-600 font-bold text-lg">💡</span>
                                        <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">Recommendations</h4>
                                    </div>
                                    <ul className="space-y-2 text-xs text-slate-600">
                                        {profilePrediction.recommendations?.length > 0 ? (
                                            profilePrediction.recommendations.map((rec, i) => (
                                                <li key={i} className="flex items-start gap-1.5 leading-relaxed">
                                                    <span className="text-indigo-500">•</span>
                                                    <span>{rec}</span>
                                                </li>
                                            ))
                                        ) : (
                                            <li className="text-slate-400 italic">Continue milestone tracking in execution dashboard.</li>
                                        )}
                                    </ul>
                                </div>
                            </div>

                            {/* Honest Disclaimer */}
                            {profilePrediction.disclaimer && (
                                <div className="p-3 bg-slate-50 rounded-xl text-2xs text-slate-500 leading-relaxed border border-slate-200">
                                    <strong>Advisory Notice:</strong> {profilePrediction.disclaimer}
                                </div>
                            )}
                        </div>
                    )}
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════════ */}
            {/* TAB 2: SUBMIT COMPLETED PROJECT OUTCOME                               */}
            {/* ══════════════════════════════════════════════════════════════════════ */}
            {activeTab === 'submit_outcome' && (
                <div className="bg-white p-6 sm:p-8 rounded-2xl border border-gray-100 shadow-sm space-y-6">
                    <div>
                        <span className="text-xs font-bold uppercase text-indigo-600">Feasibility Real-World Data Collection</span>
                        <h2 className="text-xl font-bold text-slate-900 mt-0.5">Submit Project Execution Outcome</h2>
                        <p className="text-xs text-slate-500 mt-1">
                            Record your actual post-execution project results. Submitted records are verified by evaluators to train the production ML model.
                        </p>
                    </div>

                    {submissionSuccess && (
                        <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-800 font-medium">
                            {submissionSuccess}
                        </div>
                    )}

                    {submissionError && (
                        <div className="p-4 bg-rose-50 border border-rose-200 rounded-xl text-xs text-rose-800 font-medium">
                            {submissionError}
                        </div>
                    )}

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
                                    <>
                                        <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Project *</label>
                                        <input
                                            type="number"
                                            placeholder="Project ID"
                                            value={submissionData.projectId}
                                            onChange={(e) => setSubmissionData(prev => ({ ...prev, projectId: e.target.value }))}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </>
                                )}
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Completion Date *</label>
                                <input
                                    type="date"
                                    value={submissionData.actualCompletionDate}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, actualCompletionDate: e.target.value }))}
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                    required
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Actual Effort Hours *</label>
                                <input
                                    type="number"
                                    step="0.5"
                                    min="1"
                                    value={submissionData.actualEffortHours}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, actualEffortHours: e.target.value }))}
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                    required
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Final Completion Status *</label>
                                <select
                                    value={submissionData.finalCompletionStatus}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, finalCompletionStatus: e.target.value }))}
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5 font-medium"
                                    required
                                >
                                    <option value="COMPLETED">COMPLETED (All core features delivered)</option>
                                    <option value="PARTIALLY_COMPLETED">PARTIALLY COMPLETED (Some deliverables omitted)</option>
                                    <option value="FAILED">FAILED (Non-functional or critical failure)</option>
                                    <option value="ABANDONED">ABANDONED (Discontinued)</option>
                                </select>
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Requirements Achieved *</label>
                                <input
                                    type="number"
                                    min="0"
                                    value={submissionData.requirementsAchieved}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, requirementsAchieved: e.target.value }))}
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                    required
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Features Completed *</label>
                                <input
                                    type="number"
                                    min="0"
                                    value={submissionData.featuresCompleted}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, featuresCompleted: e.target.value }))}
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                    required
                                />
                            </div>

                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Timeline Variance (Days)</label>
                                <input
                                    type="number"
                                    value={submissionData.timelineVarianceDays}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, timelineVarianceDays: e.target.value }))}
                                    placeholder="0 = on time, +days = delayed"
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                />
                            </div>
                        </div>

                        <div>
                            <label className="block text-xs font-bold uppercase text-slate-700 mb-1">
                                Quality & Acceptance Evidence * (Repository link, live demo, report, or test run)
                            </label>
                            <textarea
                                rows={3}
                                value={submissionData.evidence}
                                onChange={(e) => setSubmissionData(prev => ({ ...prev, evidence: e.target.value }))}
                                placeholder="e.g. GitHub repository: https://github.com/myteam/proj, 100% test pass rate, deployed on AWS with working demonstration."
                                className="w-full text-xs rounded-xl border border-gray-300 p-3 focus:ring-2 focus:ring-indigo-500"
                                required
                            />
                            <p className="text-2xs text-slate-400 mt-0.5">Minimum 10 characters required. Evaluators verify this evidence before validation.</p>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Technical Difficulties Encountered</label>
                                <textarea
                                    rows={2}
                                    value={submissionData.technicalDifficulties}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, technicalDifficulties: e.target.value }))}
                                    placeholder="Unfamiliar libraries, integration hurdles, API deprecations..."
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                />
                            </div>
                            <div>
                                <label className="block text-xs font-bold uppercase text-slate-700 mb-1">Resource Limitations / Delay Reasons</label>
                                <textarea
                                    rows={2}
                                    value={submissionData.resourceLimitations}
                                    onChange={(e) => setSubmissionData(prev => ({ ...prev, resourceLimitations: e.target.value }))}
                                    placeholder="Hardware availability, schedule compression, team absence..."
                                    className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                />
                            </div>
                        </div>

                        <div className="flex items-center justify-end gap-3 pt-4 border-t">
                            <button
                                type="submit"
                                disabled={submittingOutcome}
                                className="px-6 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold shadow-md shadow-indigo-200 transition-all disabled:opacity-50"
                            >
                                {submittingOutcome ? 'Submitting...' : 'Submit Outcome for Verification'}
                            </button>
                        </div>
                    </form>
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════════ */}
            {/* TAB 3: MY SUBMISSIONS HISTORY                                         */}
            {/* ══════════════════════════════════════════════════════════════════════ */}
            {activeTab === 'my_submissions' && (
                <div className="bg-white p-6 sm:p-8 rounded-2xl border border-gray-100 shadow-sm space-y-6">
                    <div className="flex items-center justify-between">
                        <div>
                            <h2 className="text-xl font-bold text-slate-900">My Submitted Outcomes</h2>
                            <p className="text-xs text-slate-500 mt-0.5">Track verification status and reviewer notes for your project records.</p>
                        </div>
                        <button
                            onClick={loadMySubmissions}
                            className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-bold"
                        >
                            🔄 Refresh
                        </button>
                    </div>

                    {submissionsLoading ? (
                        <div className="p-8 text-center text-xs text-slate-400">Loading submitted records...</div>
                    ) : mySubmissions.length === 0 ? (
                        <div className="p-12 text-center text-slate-400 space-y-2">
                            <span className="text-3xl">📭</span>
                            <p className="text-sm font-medium">No project outcomes submitted yet.</p>
                            <p className="text-xs">When you complete a project, submit your outcome deliverables in the "Submit Project Outcome" tab.</p>
                        </div>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full text-left text-xs">
                                <thead>
                                    <tr className="border-b border-gray-100 text-slate-400 uppercase tracking-wider text-2xs">
                                        <th className="pb-3 font-bold">Project</th>
                                        <th className="pb-3 font-bold">Effort</th>
                                        <th className="pb-3 font-bold">Requirements</th>
                                        <th className="pb-3 font-bold">Status</th>
                                        <th className="pb-3 font-bold">Verified Outcome</th>
                                        <th className="pb-3 font-bold">Auditor Notes</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-gray-100">
                                    {mySubmissions.map((sub) => (
                                        <tr key={sub.id} className="hover:bg-slate-50/50">
                                            <td className="py-3 font-bold text-slate-800">
                                                {sub.projectTitle || `Project #${sub.projectId}`}
                                            </td>
                                            <td className="py-3 text-slate-600">
                                                {sub.actualEffortHours ? `${sub.actualEffortHours} hrs` : `${sub.estimatedEffort || '-'} hrs (est)`}
                                            </td>
                                            <td className="py-3 text-slate-600">
                                                {sub.requirementsAchieved != null ? `${sub.requirementsAchieved} / ${sub.numberOfRequirements || '-'}` : '-'}
                                            </td>
                                            <td className="py-3">
                                                <span className={`px-2 py-0.5 rounded-full text-2xs font-bold ${
                                                    sub.validationStatus === 'VALIDATED'
                                                        ? 'bg-emerald-100 text-emerald-800'
                                                        : sub.validationStatus === 'SUBMITTED_FOR_VERIFICATION'
                                                            ? 'bg-blue-100 text-blue-800'
                                                            : sub.validationStatus === 'REJECTED'
                                                                ? 'bg-rose-100 text-rose-800'
                                                                : 'bg-amber-100 text-amber-800'
                                                }`}>
                                                    {sub.validationStatus}
                                                </span>
                                            </td>
                                            <td className="py-3 font-bold">
                                                {sub.actualOutcome ? (
                                                    <span className={sub.actualOutcome === 'FEASIBLE' ? 'text-emerald-600' : 'text-rose-600'}>
                                                        {sub.actualOutcome}
                                                    </span>
                                                ) : (
                                                    <span className="text-slate-400 italic">Pending Review</span>
                                                )}
                                            </td>
                                            <td className="py-3 text-slate-500 max-w-xs truncate">
                                                {sub.rejectionReason || sub.verificationNotes || sub.labelNotes || '-'}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            )}

            {/* ══════════════════════════════════════════════════════════════════════ */}
            {/* TAB 4: WHAT-IF SIMULATOR STUDIO                                       */}
            {/* ══════════════════════════════════════════════════════════════════════ */}
            {activeTab === 'simulator' && (
                <div className="space-y-6">
                    <div className="flex items-center justify-between bg-slate-50 p-4 rounded-2xl border border-slate-200">
                        <div>
                            <span className="text-xs font-bold text-slate-700">What-If Simulation Studio</span>
                            <p className="text-2xs text-slate-500">Manually tune individual feature inputs to observe model behavior.</p>
                        </div>
                        <button
                            type="button"
                            onClick={loadDemoProject}
                            className="px-3 py-1.5 bg-white border border-gray-200 hover:bg-gray-50 text-slate-700 font-bold rounded-xl text-xs transition"
                        >
                            ⚡ Load Benchmark Data
                        </button>
                    </div>

                    {message && (
                        <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-800 font-medium">
                            {message}
                        </div>
                    )}

                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                        {/* Form Column */}
                        <div className="lg:col-span-2 bg-white rounded-2xl border border-gray-100 shadow-sm p-6 space-y-6">
                            <form onSubmit={handleSimPredict} className="space-y-4">
                                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Student Skill Level (1.0 - 4.0)
                                        </label>
                                        <input
                                            type="number"
                                            step="0.1"
                                            min="1.0"
                                            max="4.0"
                                            name="student_skill_level"
                                            value={formData.student_skill_level}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Skill Gap (0.0 - 25.0)
                                        </label>
                                        <input
                                            type="number"
                                            step="0.1"
                                            min="0.0"
                                            max="25.0"
                                            name="skill_gap"
                                            value={formData.skill_gap}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Project Complexity
                                        </label>
                                        <select
                                            name="project_complexity"
                                            value={formData.project_complexity}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5 font-medium"
                                        >
                                            <option value="EASY">EASY</option>
                                            <option value="MEDIUM">MEDIUM</option>
                                            <option value="HARD">HARD</option>
                                        </select>
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Team Size
                                        </label>
                                        <input
                                            type="number"
                                            min="1"
                                            max="20"
                                            name="team_size"
                                            value={formData.team_size}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Weekly Hours Available
                                        </label>
                                        <input
                                            type="number"
                                            step="0.5"
                                            min="1.0"
                                            max="80.0"
                                            name="available_hours_per_week"
                                            value={formData.available_hours_per_week}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Technology Familiarity (1.0 - 4.0)
                                        </label>
                                        <input
                                            type="number"
                                            step="0.1"
                                            min="1.0"
                                            max="4.0"
                                            name="technology_familiarity"
                                            value={formData.technology_familiarity}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Number of Requirements
                                        </label>
                                        <input
                                            type="number"
                                            min="1"
                                            max="30"
                                            name="number_of_requirements"
                                            value={formData.number_of_requirements}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Number of Features
                                        </label>
                                        <input
                                            type="number"
                                            min="1"
                                            max="20"
                                            name="number_of_features"
                                            value={formData.number_of_features}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Previous Experience (Years)
                                        </label>
                                        <input
                                            type="number"
                                            step="0.5"
                                            min="0.0"
                                            max="50.0"
                                            name="previous_experience"
                                            value={formData.previous_experience}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                    <div>
                                        <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                                            Estimated Effort (Hours)
                                        </label>
                                        <input
                                            type="number"
                                            step="5.0"
                                            min="1.0"
                                            max="1000.0"
                                            name="estimated_effort"
                                            value={formData.estimated_effort}
                                            onChange={handleSimChange}
                                            className="w-full text-xs rounded-xl border border-gray-300 p-2.5"
                                            required
                                        />
                                    </div>
                                </div>

                                <div className="pt-2">
                                    <button
                                        type="submit"
                                        disabled={loading}
                                        className="w-full py-3 bg-indigo-600 hover:bg-indigo-700 text-white font-bold rounded-xl text-xs transition shadow-md shadow-indigo-200 disabled:opacity-50"
                                    >
                                        {loading ? 'Evaluating Model...' : 'Predict Feasibility (Simulation)'}
                                    </button>
                                </div>
                            </form>
                        </div>

                        {/* Result Column */}
                        <div className="space-y-4">
                            {error && (
                                <div className="p-4 bg-rose-50 border border-rose-200 rounded-2xl text-xs text-rose-800 leading-relaxed font-medium">
                                    {error}
                                </div>
                            )}

                            {simResult ? (
                                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 space-y-4">
                                    <div className="text-center pb-4 border-b">
                                        <span className="text-2xs uppercase text-slate-400 font-bold">Predicted Outcome</span>
                                        <div className={`text-2xl font-black mt-1 ${
                                            simResult.prediction === 'FEASIBLE' ? 'text-emerald-600' : 'text-rose-600'
                                        }`}>
                                            {simResult.prediction === 'FEASIBLE' ? '✅ FEASIBLE' : '⚠️ NOT FEASIBLE'}
                                        </div>
                                        <p className="text-2xs text-slate-500 mt-1">
                                            Model: {simResult.modelVersion || 'Active'} ({simResult.algorithm || 'Classifier'})
                                        </p>
                                    </div>

                                    {simResult.probability !== null && (
                                        <div className="space-y-1.5">
                                            <div className="flex justify-between text-xs font-bold">
                                                <span className="text-slate-600">Confidence:</span>
                                                <span className="text-indigo-600">{(simResult.probability * 100).toFixed(1)}%</span>
                                            </div>
                                            <div className="h-2.5 bg-gray-100 rounded-full overflow-hidden">
                                                <div
                                                    className={`h-full rounded-full transition-all ${
                                                        simResult.prediction === 'FEASIBLE' ? 'bg-emerald-500' : 'bg-rose-500'
                                                    }`}
                                                    style={{ width: `${Math.min(100, simResult.probability * 100)}%` }}
                                                />
                                            </div>
                                        </div>
                                    )}

                                    {simResult.riskFactors?.length > 0 && (
                                        <div className="space-y-2">
                                            <span className="text-2xs uppercase font-bold text-slate-500">Key Risk Signals</span>
                                            <ul className="text-xs space-y-1 bg-amber-50 p-3 rounded-xl border border-amber-200/60 text-amber-900">
                                                {simResult.riskFactors.map((r, i) => (
                                                    <li key={i}>• {r}</li>
                                                ))}
                                            </ul>
                                        </div>
                                    )}
                                </div>
                            ) : (
                                <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-8 text-center text-slate-400 space-y-2">
                                    <span className="text-3xl">🔮</span>
                                    <p className="text-sm font-semibold text-slate-600">Simulator Ready</p>
                                    <p className="text-xs">Adjust the 10 parameters and run prediction to view model response.</p>
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default ProjectFeasibilityPredictor;
