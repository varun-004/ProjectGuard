import React, { useState, useEffect, useContext } from 'react';
import { Link } from 'react-router-dom';
import { ActiveProjectContext } from '../context/ActiveProjectContext';
import recommendationService from '../services/recommendationService';
import mlDatasetService from '../services/mlDatasetService';

// ─── Helpers ──────────────────────────────────────────────────────────────────

const scoreColor = (score) => {
    if (score >= 80) return 'text-emerald-700 bg-emerald-50 border-emerald-200';
    if (score >= 65) return 'text-indigo-700 bg-indigo-50 border-indigo-200';
    if (score >= 50) return 'text-amber-700 bg-amber-50 border-amber-200';
    return 'text-rose-700 bg-rose-50 border-rose-200';
};

const scoreRingGradient = (score) => {
    if (score >= 80) return 'from-emerald-500 to-teal-600';
    if (score >= 65) return 'from-indigo-600 to-violet-600';
    if (score >= 50) return 'from-amber-500 to-orange-600';
    return 'from-rose-500 to-red-600';
};

const complexityColor = (comp) => {
    switch (comp?.toUpperCase()) {
        case 'ADVANCED': return 'bg-purple-100 text-purple-700 border-purple-200';
        case 'INTERMEDIATE': return 'bg-blue-100 text-blue-700 border-blue-200';
        case 'BEGINNER': return 'bg-emerald-100 text-emerald-700 border-emerald-200';
        default: return 'bg-gray-100 text-gray-700 border-gray-200';
    }
};

const levelBadgeColor = (level) => {
    switch (level?.toUpperCase()) {
        case 'ADVANCED': return 'bg-emerald-100 text-emerald-800';
        case 'INTERMEDIATE': return 'bg-blue-100 text-blue-800';
        case 'BEGINNER': return 'bg-amber-100 text-amber-800';
        default: return 'bg-gray-100 text-gray-600';
    }
};

// ─── Project Detail Dossier Modal ─────────────────────────────────────────────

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

    if (!project) return null;

    const handleRegister = async () => {
        setIsRegistering(true);
        setRegMessage('');
        setRegError('');
        try {
            await mlDatasetService.registerProject({
                projectId: project.projectId,
                availableHoursPerWeek: Number(regHours)
            });
            activeProjectCtx?.setActiveProjectId?.(project.projectId);
            activeProjectCtx?.refreshProjects?.();
            setRegMessage('✓ Project selected and snapshot saved for feasibility tracking.');
        } catch (err) {
            setRegError(err.response?.data?.message || 'Failed to register project.');
        } finally {
            setIsRegistering(false);
        }
    };

    return (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 sm:p-6 animate-fadeIn">
            <div
                className="bg-white rounded-2xl max-w-4xl w-full max-h-[92vh] flex flex-col shadow-2xl border border-gray-100 overflow-hidden transform transition-all"
                role="dialog"
                aria-modal="true"
                aria-labelledby="modal-title"
            >
                {/* Modal Header */}
                <div className="px-6 py-5 bg-gradient-to-r from-slate-900 via-indigo-950 to-slate-900 text-white flex items-start justify-between gap-4 border-b border-indigo-900/40">
                    <div>
                        <div className="flex items-center gap-2 mb-2 flex-wrap">
                            <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-500/30 text-indigo-200 border border-indigo-400/30">
                                Rank #{project.rankOrder}
                            </span>
                            {project.isFreshAlternative && (
                                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-400/20 text-amber-200 border border-amber-400/30">
                                    ✨ Fresh Alternative
                                </span>
                            )}
                            {project.isGeneratedIdea && (
                                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-purple-400/20 text-purple-200 border border-purple-400/30">
                                    💡 AI Generated
                                </span>
                            )}
                            <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                                project.qualityScore != null
                                    ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400/30'
                                    : 'bg-gray-700/60 text-gray-300 border-gray-500/40'
                            }`}>
                                Quality Score: {project.qualityScore != null ? `${Math.round(project.qualityScore)}/100` : 'Not available'}
                            </span>
                            <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-white/10 text-white/90">
                                {project.domainName || 'General Engineering'}
                            </span>
                        </div>
                        <h2 id="modal-title" className="text-xl sm:text-2xl font-bold leading-tight text-white">
                            {project.title}
                        </h2>
                    </div>
                    <button
                        onClick={onClose}
                        className="text-gray-400 hover:text-white bg-white/10 hover:bg-white/20 p-2 rounded-xl transition-colors shrink-0"
                        aria-label="Close modal"
                    >
                        ✕
                    </button>
                </div>

                {/* Modal Body */}
                <div className="overflow-y-auto p-6 space-y-6 text-sm text-gray-700 divide-y divide-gray-100">

                    {/* Compatibility & Score Explanation Banner */}
                    <div className="bg-indigo-50/80 border border-indigo-100 rounded-xl p-4 space-y-3">
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                            <span className="font-bold text-indigo-950 text-sm">Personalized Student Compatibility & Profile Match</span>
                            <div className="flex items-center gap-2 flex-wrap">
                                <span className="px-2.5 py-1 rounded-lg text-xs font-extrabold bg-indigo-100 text-indigo-800 border border-indigo-200">
                                    Suitability: {Math.round(project.suitabilityScore || project.matchScore)}%
                                </span>
                                <span className={`px-2.5 py-1 rounded-lg text-xs font-extrabold border ${
                                    project.feasibilityScore != null
                                        ? 'bg-emerald-100 text-emerald-800 border-emerald-200'
                                        : 'bg-gray-100 text-gray-600 border-gray-200'
                                }`}>
                                    Feasibility: {project.feasibilityScore != null ? `${Math.round(project.feasibilityScore)}%` : 'Not available'}
                                </span>
                                <span className="px-2.5 py-1 rounded-lg text-xs font-extrabold bg-slate-900 text-white shadow-sm">
                                    Overall: {Math.round(project.matchScore)}% Match
                                </span>
                            </div>
                        </div>
                        <p className="text-xs text-indigo-900 leading-relaxed font-medium">
                            {project.scoreExplanation}
                        </p>
                        {project.recommendationReasons && project.recommendationReasons.length > 0 && (
                            <div className="pt-2 border-t border-indigo-100/80 space-y-1">
                                <span className="text-[11px] font-bold text-indigo-900 uppercase tracking-wide block">Why this project matches your profile:</span>
                                <ul className="space-y-1 text-xs text-indigo-900">
                                    {project.recommendationReasons.map((reason, i) => (
                                        <li key={i} className="flex items-start gap-1.5">
                                            <span className="text-emerald-600 font-bold shrink-0">✓</span>
                                            <span>{reason}</span>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                        )}
                        {project.scoreBreakdown && (
                            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 text-xs">
                                <div className="bg-white/90 p-2 rounded-lg border border-indigo-100">
                                    <span className="text-gray-500 block">Domain Fit</span>
                                    <span className="font-semibold text-gray-800">{project.scoreBreakdown.domainFitScore} / 25</span>
                                </div>
                                <div className="bg-white/90 p-2 rounded-lg border border-indigo-100">
                                    <span className="text-gray-500 block">Tech Fit</span>
                                    <span className="font-semibold text-gray-800">{project.scoreBreakdown.techFitScore} / 20</span>
                                </div>
                                <div className="bg-white/90 p-2 rounded-lg border border-indigo-100">
                                    <span className="text-gray-500 block">Skills Compatibility</span>
                                    <span className="font-semibold text-gray-800">{project.scoreBreakdown.skillFitScore} / 25</span>
                                </div>
                                <div className="bg-white/90 p-2 rounded-lg border border-indigo-100">
                                    <span className="text-gray-500 block">Assessed Mastery</span>
                                    <span className="font-semibold text-gray-800">{project.scoreBreakdown.proficiencyScore} / 15</span>
                                </div>
                            </div>
                        )}
                    </div>

                    {/* Section 1: Real-World Problem & Stakeholders */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>🚨</span> Problem Context & Operational Pain Point
                        </h3>
                        <p className="leading-relaxed text-gray-800 bg-gray-50 p-4 rounded-xl border border-gray-100">
                            {project.problemStatement || project.description}
                        </p>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
                            <div className="bg-blue-50/60 border border-blue-100 p-3.5 rounded-xl">
                                <span className="text-xs font-bold text-blue-900 uppercase block mb-1">Target Stakeholders & Users</span>
                                <p className="text-xs text-blue-950">{project.targetStakeholders || 'Industry practitioners and domain specialists.'}</p>
                            </div>
                            <div className="bg-emerald-50/60 border border-emerald-100 p-3.5 rounded-xl">
                                <span className="text-xs font-bold text-emerald-900 uppercase block mb-1">Measurable Outcome & KPIs</span>
                                <p className="text-xs text-emerald-950">{project.expectedOutcomeKpis || 'Measurable engineering performance indicators.'}</p>
                            </div>
                        </div>
                    </div>

                    {/* Section 2: Solution & Operational Workflow */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>⚙️</span> Proposed Solution & Operational Workflow
                        </h3>
                        <p className="leading-relaxed text-gray-800 bg-gray-50 p-4 rounded-xl border border-gray-100">
                            {project.proposedSolution || 'System architecture and end-to-end execution flow.'}
                        </p>
                        {project.innovationDifferentiator && (
                            <div className="p-3.5 rounded-xl bg-purple-50/70 border border-purple-100 text-xs text-purple-950">
                                <span className="font-bold block uppercase mb-0.5 text-purple-900">Innovation & Differentiation</span>
                                {project.innovationDifferentiator}
                            </div>
                        )}
                    </div>

                    {/* Section 3: Industry & Social Value */}
                    {project.industryValue && (
                        <div className="pt-4 space-y-2">
                            <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                <span>🌐</span> Industry, Economic & Social Value
                            </h3>
                            <p className="leading-relaxed text-gray-700 bg-gray-50 p-3.5 rounded-xl border border-gray-100">
                                {project.industryValue}
                            </p>
                        </div>
                    )}

                    {/* Section 4: Data & Requirements */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>📋</span> Requirements & Data Specifications
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-1">
                                <span className="font-bold text-gray-900 uppercase block">Functional Requirements</span>
                                <p className="text-gray-700">{project.functionalRequirements || 'Core functional milestones.'}</p>
                            </div>
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-1">
                                <span className="font-bold text-gray-900 uppercase block">Non-Functional & Quality</span>
                                <p className="text-gray-700">{project.nonFunctionalRequirements || 'Latency, reliability and scalability criteria.'}</p>
                            </div>
                        </div>
                        {project.dataRequirements && (
                            <div className="bg-amber-50/60 border border-amber-100 p-3 rounded-xl text-xs text-amber-950">
                                <span className="font-bold uppercase block mb-0.5 text-amber-900">Required Datasets & Sensor Sources</span>
                                {project.dataRequirements}
                            </div>
                        )}
                    </div>

                    {/* Section 5: Testing, Validation & Safety */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>🛡️</span> Validation, Testing & Safety Considerations
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-1">
                                <span className="font-bold text-gray-900 uppercase block">Testing & Validation Methodology</span>
                                <p className="text-gray-700">{project.testingValidation || 'Verification and bench testing.'}</p>
                            </div>
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-1">
                                <span className="font-bold text-gray-900 uppercase block">Security, Safety & Privacy</span>
                                <p className="text-gray-700">{project.securityPrivacySafety || 'Failsafe protection, access control and encryption.'}</p>
                            </div>
                        </div>
                    </div>

                    {/* Section 6: Required Technologies & Interdisciplinary Skills */}
                    <div className="pt-4 space-y-3">
                        <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                            <span>💻</span> Required Technologies & Technical Skills
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-2">
                                <span className="font-bold text-gray-900 uppercase block">Required Technologies</span>
                                <div className="flex flex-wrap gap-1.5">
                                    {project.technologies && project.technologies.length > 0 ? (
                                        project.technologies.map((t, i) => (
                                            <span key={i} className="px-2.5 py-1 rounded-lg bg-blue-50 text-blue-800 border border-blue-200 font-semibold text-xs">
                                                {t}
                                            </span>
                                        ))
                                    ) : (
                                        <span className="text-gray-500 italic">Core engineering stack</span>
                                    )}
                                </div>
                            </div>
                            <div className="bg-gray-50 p-3.5 rounded-xl border border-gray-100 space-y-2">
                                <span className="font-bold text-gray-900 uppercase block">Required Skills</span>
                                <div className="flex flex-wrap gap-1.5">
                                    {project.requiredSkills && project.requiredSkills.length > 0 ? (
                                        project.requiredSkills.map((s, i) => (
                                            <span key={i} className="px-2.5 py-1 rounded-lg bg-purple-50 text-purple-800 border border-purple-200 font-semibold text-xs">
                                                {s}
                                            </span>
                                        ))
                                    ) : (
                                        <span className="text-gray-500 italic">Interdisciplinary competencies</span>
                                    )}
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Identified Skill Gaps & Action Items */}
                    {project.identifiedGaps && project.identifiedGaps.length > 0 && (
                        <div className="pt-4 space-y-2">
                            <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
                                <span>⚠️</span> Identified Skill Gaps & Action Items
                            </h3>
                            <div className="bg-amber-50/70 border border-amber-200 rounded-xl p-4 text-xs space-y-2">
                                <p className="text-amber-900 font-medium">
                                    Before undertaking this project, the system identified the following technical gaps based on your profile and assessments:
                                </p>
                                <ul className="space-y-1.5 text-amber-950">
                                    {project.identifiedGaps.map((gap, i) => (
                                        <li key={i} className="flex items-start justify-between gap-2">
                                            <Link
                                                to="/plan?tab=learning"
                                                onClick={onClose}
                                                className="flex items-start gap-2 text-amber-950 hover:text-indigo-700 hover:underline font-medium transition-colors"
                                            >
                                                <span className="text-amber-600 font-bold shrink-0">•</span>
                                                <span>{gap}</span>
                                                <span className="text-indigo-600 text-[11px] font-semibold shrink-0 ml-1">Learn →</span>
                                            </Link>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                        </div>
                    )}

                    {/* Section 7: Constraints & Metadata */}
                    <div className="pt-4 grid grid-cols-2 sm:grid-cols-4 gap-3 text-center text-xs">
                        <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                            <span className="text-gray-400 block mb-0.5">Complexity</span>
                            <span className="font-bold text-gray-800">{project.complexityLevel}</span>
                        </div>
                        <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                            <span className="text-gray-400 block mb-0.5">Team Size</span>
                            <span className="font-bold text-gray-800">{project.minTeamSize} – {project.maxTeamSize} members</span>
                        </div>
                        <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                            <span className="text-gray-400 block mb-0.5">Estimated Duration</span>
                            <span className="font-bold text-gray-800">{project.estimatedWeeks} weeks</span>
                        </div>
                        <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                            <span className="text-gray-400 block mb-0.5">Academic Level</span>
                            <span className="font-bold text-gray-800">{project.academicLevelSuitability || 'UG / PG'}</span>
                        </div>
                    </div>
                </div>

                {/* Registration Alerts */}
                {regMessage && (
                    <div className="mx-6 my-2 p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <span>{regMessage}</span>
                        <Link
                            to={`/roadmap/${project.projectId}`}
                            onClick={onClose}
                            className="px-3.5 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs transition-colors shrink-0 text-center"
                        >
                            Go to Roadmap →
                        </Link>
                    </div>
                )}
                {regError && (
                    <div className="mx-6 my-2 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold">
                        {regError}
                    </div>
                )}

                {/* Modal Footer */}
                <div className="px-6 py-4 bg-gray-50 border-t border-gray-100 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                    <div className="space-y-1">
                        <div className="flex items-center gap-3 flex-wrap">
                            <div className="flex items-center gap-1.5 text-xs text-slate-600">
                                <label htmlFor="avail-hrs-input" className="font-semibold text-slate-700">Avail Hrs/Wk:</label>
                                <input
                                    id="avail-hrs-input"
                                    type="number"
                                    min={1}
                                    max={80}
                                    value={regHours}
                                    onChange={(e) => setRegHours(e.target.value)}
                                    className="w-16 px-2 py-1 text-xs border rounded-lg bg-white font-medium"
                                />
                            </div>
                            <button
                                onClick={handleRegister}
                                disabled={isRegistering}
                                className="px-4 py-2 text-xs font-bold rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white shadow-sm transition-colors disabled:opacity-50 flex items-center gap-1"
                            >
                                <span>{isRegistering ? 'Selecting...' : 'Select this project and start planning'}</span>
                            </button>
                        </div>
                        <p className="text-[11px] text-slate-500">
                            Selecting a project saves a snapshot used for feasibility tracking.
                        </p>
                    </div>

                    <button
                        onClick={onClose}
                        className="px-5 py-2 text-xs font-semibold bg-gray-900 text-white rounded-xl hover:bg-gray-800 transition-colors self-end sm:self-auto"
                    >
                        Close Dossier
                    </button>
                </div>
            </div>
        </div>
    );
};

// ─── Generation History Modal ─────────────────────────────────────────────────

const GenerationHistoryModal = ({ isOpen, onClose, onSelectProjectId }) => {
    const [history, setHistory] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        if (!isOpen) return;
        setLoading(true);
        setError(null);
        recommendationService.getHistory()
            .then(res => {
                setHistory(res.data || []);
            })
            .catch(err => {
                console.error('Failed to load history:', err);
                setError('Unable to load saved generation history.');
            })
            .finally(() => setLoading(false));
    }, [isOpen]);

    if (!isOpen) return null;

    return (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 sm:p-6 animate-fadeIn">
            <div className="bg-white rounded-2xl max-w-3xl w-full max-h-[85vh] flex flex-col shadow-2xl border border-gray-100 overflow-hidden">
                <div className="px-6 py-4 bg-gradient-to-r from-slate-900 via-indigo-950 to-slate-900 text-white flex items-center justify-between">
                    <div className="flex items-center gap-2">
                        <span className="text-lg">📜</span>
                        <h2 className="text-lg font-bold text-white">Saved Recommendation & Generation History</h2>
                    </div>
                    <button
                        onClick={onClose}
                        className="text-gray-400 hover:text-white p-1 rounded-lg"
                        aria-label="Close modal"
                    >
                        ✕
                    </button>
                </div>

                <div className="overflow-y-auto p-6 space-y-3">
                    {loading && (
                        <div className="space-y-2">
                            {[1, 2, 3].map(n => (
                                <div key={n} className="h-16 bg-gray-100 rounded-xl animate-pulse" />
                            ))}
                        </div>
                    )}

                    {!loading && error && (
                        <div className="p-4 bg-rose-50 text-rose-700 rounded-xl text-xs">{error}</div>
                    )}

                    {!loading && !error && history.length === 0 && (
                        <div className="text-center py-10 text-gray-500 text-sm">
                            <span className="text-3xl block mb-2">📂</span>
                            No saved generation history found yet.
                        </div>
                    )}

                    {!loading && !error && history.map((item) => (
                        <div
                            key={item.id}
                            className="p-4 rounded-xl border border-gray-100 bg-gray-50 hover:bg-indigo-50/50 hover:border-indigo-200 transition-all flex items-start justify-between gap-4"
                        >
                            <div className="space-y-1 flex-1">
                                <div className="flex items-center gap-2 flex-wrap">
                                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-slate-200 text-slate-800">
                                        Rank #{item.rankOrder}
                                    </span>
                                    {item.generatedIdea && (
                                        <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-purple-100 text-purple-700 border border-purple-200">
                                            ✨ AI Generated
                                        </span>
                                    )}
                                    {item.complexityLevel && (
                                        <span className="text-[10px] font-medium px-2 py-0.5 rounded bg-gray-200/80 text-gray-700">
                                            {item.complexityLevel}
                                        </span>
                                    )}
                                    {item.domainName && (
                                        <span className="text-[10px] font-medium text-gray-500">
                                            {item.domainName}
                                        </span>
                                    )}
                                </div>
                                <h3 className="text-sm font-bold text-gray-900 leading-snug">
                                    {item.projectTitle}
                                </h3>
                                <p className="text-[11px] text-gray-400">
                                    Recommended: {item.recommendedAt}
                                </p>
                            </div>

                            <div className="flex flex-col items-end gap-2 shrink-0">
                                <div className="flex items-center gap-1">
                                    <span className="text-xs text-gray-500 font-semibold">Match:</span>
                                    <span className="text-sm font-black text-indigo-700">
                                        {Math.round(item.matchScore)}%
                                    </span>
                                </div>
                                <button
                                    onClick={() => {
                                        onSelectProjectId(item.projectId);
                                        onClose();
                                    }}
                                    className="px-3 py-1 text-xs font-semibold bg-gray-900 text-white rounded-lg hover:bg-indigo-600 transition-colors"
                                >
                                    View Dossier →
                                </button>
                            </div>
                        </div>
                    ))}
                </div>

                <div className="px-6 py-3 bg-gray-50 border-t border-gray-100 flex justify-end">
                    <button
                        onClick={onClose}
                        className="px-4 py-2 text-xs font-semibold bg-gray-200 hover:bg-gray-300 text-gray-700 rounded-xl transition-colors"
                    >
                        Close History
                    </button>
                </div>
            </div>
        </div>
    );
};

// ─── Main Unified Recommendations Component ──────────────────────────────────

const ProjectRecommendations = () => {
    const activeProjectCtx = useContext(ActiveProjectContext);
    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [selectedProject, setSelectedProject] = useState(null);
    const [showHistoryModal, setShowHistoryModal] = useState(false);

    // Filters and sorting
    const [searchTerm, setSearchTerm] = useState('');
    const [selectedComplexity, setSelectedComplexity] = useState('ALL');
    const [minMatch, setMinMatch] = useState(0);
    const [sortBy, setSortBy] = useState('RANK');

    // ── Generate Fresh (Gemini) state ────────────────────────────────────────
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

    const handleGenerateFresh = async () => {
        if (generating) return; // Prevent duplicate in-flight requests
        setGenerating(true);
        setGenerationStatus(null);

        try {
            const res = await recommendationService.generateFresh(generateCount);
            const freshData = res.data;

            if (freshData.geminiContributed && freshData.recommendations?.length > 0) {
                // Merge freshly generated recommendations into active list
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
                        totalRecommendations: merged.length
                    };
                });

                if (freshData.savedCount === freshData.requestedCount && !(freshData.rejectedIdeas?.length > 0)) {
                    setGenerationStatus({
                        type: 'SUCCESS',
                        title: 'Recommendations Generated Successfully',
                        message: freshData.message
                    });
                } else {
                    setGenerationStatus({
                        type: 'PARTIAL',
                        title: 'Partial Generation Success',
                        message: freshData.message,
                        errorDetail: freshData.errorDetail,
                        rejectedIdeas: freshData.rejectedIdeas || []
                    });
                }
            } else if (freshData.geminiContributed && freshData.rejectedIdeas?.length > 0) {
                setGenerationStatus({
                    type: 'ERROR',
                    title: 'Generated Ideas Did Not Pass Quality Gate',
                    message: freshData.message || 'Generated ideas did not meet quality gate checks.',
                    errorDetail: freshData.errorDetail,
                    rejectedIdeas: freshData.rejectedIdeas
                });
            } else if (freshData.geminiContributed && freshData.recommendations?.length === 0) {
                setGenerationStatus({
                    type: 'DUPLICATE',
                    title: 'Duplicate Titles Encountered',
                    message: freshData.message || 'AI-assisted generation produced ideas, but all matched existing project titles. Please try generating again.'
                });
            } else {
                setGenerationStatus({
                    type: 'ERROR',
                    title: 'Generation Unavailable',
                    message: freshData.message || 'Unable to generate fresh projects.',
                    errorDetail: freshData.errorDetail
                });
            }
        } catch (err) {
            console.error('Error generating fresh projects:', err);
            const msg = err.response?.data?.message || err.response?.data?.error || err.message ||
                'Failed to generate projects. Please try again later.';
            setGenerationStatus({
                type: 'ERROR',
                title: 'Generation Request Failed',
                message: msg
            });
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

    // Filter and sort items
    const rawList = data?.recommendations || [];
    const isExternalAiAvailable = Boolean(
        (data?.aiConfigurationStatus && /^Active external AI provider/i.test(data.aiConfigurationStatus)) ||
        rawList.some((item) => item.isGeneratedIdea)
    );

    const filteredList = rawList
        .filter((item) => {
            if (selectedComplexity !== 'ALL' && item.complexityLevel !== selectedComplexity) {
                return false;
            }
            if (item.matchScore < minMatch) {
                return false;
            }
            if (searchTerm.trim()) {
                const term = searchTerm.toLowerCase();
                const matchTitle = item.title?.toLowerCase().includes(term);
                const matchDomain = item.domainName?.toLowerCase().includes(term);
                const matchProblem = item.problemStatement?.toLowerCase().includes(term);
                const matchTech = item.technologies?.some(t => t.toLowerCase().includes(term));
                if (!matchTitle && !matchDomain && !matchProblem && !matchTech) {
                    return false;
                }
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

    return (
        <div className="max-w-7xl mx-auto space-y-6 pb-12">

            {/* ─── Unified Hero Header ────────────────────────────────────────── */}
            <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900 p-8 sm:p-10 text-white shadow-xl shadow-slate-950/20 border border-indigo-900/30">
                <div className="absolute top-0 right-0 w-96 h-96 bg-indigo-500/10 rounded-full blur-3xl pointer-events-none" />
                <div className="absolute bottom-0 left-1/4 w-80 h-80 bg-violet-600/10 rounded-full blur-3xl pointer-events-none" />

                <div className="relative flex flex-col md:flex-row md:items-center justify-between gap-6">
                    <div className="space-y-2 max-w-2xl">
                        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-violet-500/20 text-violet-300 border border-violet-500/30">
                            <span>{isExternalAiAvailable ? '✨ AI-assisted generation' : 'Profile-matched recommendations'}</span>
                            <span>•</span>
                            <span>Quality checks applied</span>
                        </div>
                        <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight">
                            Personalized AI Project Recommendations
                        </h1>
                        <p className="text-indigo-200/90 text-sm sm:text-base leading-relaxed">
                            {data ? (
                                <>
                                    Engineered for <span className="text-white font-medium">{data.studentName}</span> ({data.branchName || 'Engineering'}) in{' '}
                                    <span className="text-white font-medium">{data.domainName || 'Selected Domain'}</span>. Ranked using your assessed skills and competencies.
                                </>
                            ) : (
                                'Evaluating industry-vetted project proposals aligned with your assessed competencies and constraints.'
                            )}
                        </p>
                    </div>

                    <div className="flex items-center gap-3 shrink-0">
                        <button
                            onClick={() => setShowHistoryModal(true)}
                            className="flex items-center gap-2 px-4 py-2.5 text-xs sm:text-sm font-semibold rounded-xl bg-white/10 hover:bg-white/20 text-white border border-white/10 shadow-sm transition-all active:scale-95"
                        >
                            <span>📜</span>
                            <span>Saved Generation History</span>
                        </button>
                    </div>
                </div>

                {/* Transparency Notice */}
                <div className="mt-6 pt-4 border-t border-indigo-900/50 flex items-start gap-3 text-xs text-indigo-300/80">
                    <span className="text-base text-indigo-400">💡</span>
                    <p className="leading-relaxed">
                        <strong className="text-indigo-200">Recommendation Transparency:</strong> The match percentage reflects candidate-project fit based on your branch, academic level, and your assessed skills. Projects are independently evaluated against industry quality gates requiring verified real-world problems and measurable outcomes.
                    </p>
                </div>
            </div>

            {/* ─── Unified AI Generation Control Bar ──────────────────────────── */}
            <div className="bg-gradient-to-r from-violet-950 via-slate-900 to-indigo-950 rounded-2xl p-5 sm:p-6 border border-violet-800/40 shadow-xl flex flex-col md:flex-row items-stretch md:items-center justify-between gap-4 text-white">
                <div className="space-y-1">
                    <div className="flex items-center gap-2">
                        <span className="text-lg">✨</span>
                        <span className="text-sm sm:text-base font-bold text-white">
                            Fresh AI Project Generation
                        </span>
                        <span
                            className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-violet-500/20 text-violet-300 border border-violet-500/30"
                            title={data?.aiConfigurationStatus || ''}
                        >
                            {data?.aiConfigurationStatus
                                ? (isExternalAiAvailable
                                    ? data.aiConfigurationStatus
                                    : 'AI provider disabled — external LLM unavailable')
                                : 'AI provider status loading'}
                        </span>
                    </div>
                    <p className="text-xs text-violet-200/70">
                        Generates novel, industry-grade projects tailored to your branch, technology stack, declared skills, and quiz scores. Duplicate titles are avoided.
                    </p>
                </div>

                <div className="flex items-center gap-3 shrink-0">
                    <div className="flex items-center gap-2 bg-white/10 px-3 py-2 rounded-xl border border-violet-500/30">
                        <label htmlFor="gen-count" className="text-xs font-semibold text-violet-200">
                            Count:
                        </label>
                        <select
                            id="gen-count"
                            value={generateCount}
                            onChange={(e) => setGenerateCount(Number(e.target.value))}
                            disabled={generating}
                            className="bg-transparent text-xs font-bold text-white focus:outline-none cursor-pointer"
                        >
                            {[1, 2, 3, 4, 5].map((n) => (
                                <option key={n} value={n} className="bg-slate-900 text-white">
                                    {n} Project{n > 1 ? 's' : ''}
                                </option>
                            ))}
                        </select>
                    </div>

                    <button
                        id="btn-generate-ai"
                        onClick={handleGenerateFresh}
                        disabled={generating}
                        className={`flex items-center gap-2 px-5 py-2.5 text-xs sm:text-sm font-bold rounded-xl transition-all shadow-lg ${
                            generating
                                ? 'bg-violet-700/50 cursor-not-allowed opacity-70 text-violet-200'
                                : 'bg-gradient-to-r from-violet-500 to-indigo-500 hover:from-violet-600 hover:to-indigo-600 active:scale-95 text-white shadow-violet-500/25'
                        }`}
                    >
                        {generating ? (
                            <>
                                <svg className="w-4 h-4 animate-spin" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
                                </svg>
                                <span>Generating…</span>
                            </>
                        ) : (
                            <>
                                <span>✨</span>
                                <span>Generate AI Recommendations</span>
                            </>
                        )}
                    </button>
                </div>
            </div>

            {/* ─── Clear Generation Status Banners ─────────────────────────────── */}
            {generating && (
                <div className="bg-violet-950/40 border border-violet-800/40 rounded-2xl p-5 text-violet-200 flex items-center gap-4 animate-pulse">
                    <div className="h-5 w-5 border-2 border-violet-400 border-t-transparent rounded-full animate-spin shrink-0" />
                    <div className="space-y-0.5">
                        <p className="text-xs font-bold text-violet-100">
                            Generating {generateCount} personalized engineering project idea{generateCount > 1 ? 's' : ''} via AI-assisted generation…
                        </p>
                        <p className="text-[11px] text-violet-300/80">
                            Synthesizing real-world problems, checking duplicates against your history, linking technologies, and computing genuine assessment match scores.
                        </p>
                    </div>
                </div>
            )}

            {!generating && generationStatus && (
                <div className={`rounded-2xl p-4 sm:p-5 flex items-start justify-between gap-3 text-xs border ${
                    generationStatus.type === 'SUCCESS' ? 'bg-emerald-950/40 border-emerald-700/50 text-emerald-200' :
                    generationStatus.type === 'PARTIAL' ? 'bg-indigo-950/40 border-indigo-700/50 text-indigo-200' :
                    generationStatus.type === 'DUPLICATE' ? 'bg-amber-950/40 border-amber-700/50 text-amber-200' :
                    'bg-rose-950/40 border-rose-700/50 text-rose-200'
                }`}>
                    <div className="flex items-start gap-3">
                        <span className="text-xl">
                            {generationStatus.type === 'SUCCESS' ? '✅' :
                             generationStatus.type === 'PARTIAL' ? 'ℹ️' :
                             generationStatus.type === 'DUPLICATE' ? '🔁' : '⚠️'}
                        </span>
                        <div className="space-y-1">
                            <p className="font-bold text-sm text-white">
                                {generationStatus.title}
                            </p>
                            <p className="leading-relaxed opacity-90">
                                {generationStatus.message}
                            </p>
                            {generationStatus.errorDetail && (
                                <p className="font-mono text-[11px] opacity-75 bg-black/20 p-2 rounded-lg mt-1">
                                    Detail: {generationStatus.errorDetail}
                                </p>
                            )}
                            {generationStatus.rejectedIdeas && generationStatus.rejectedIdeas.length > 0 && (
                                <div className="mt-2 space-y-1.5 bg-black/20 p-2.5 rounded-lg">
                                    <p className="text-[11px] font-bold uppercase tracking-wide text-amber-300">
                                        Quality Gate Feedback ({generationStatus.rejectedIdeas.length} rejected)
                                    </p>
                                    {generationStatus.rejectedIdeas.map((rej, idx) => (
                                        <div key={idx} className="text-[11px] border-t border-white/10 pt-1 first:border-t-0 first:pt-0">
                                            <span className="font-semibold text-white">{rej.title}</span>
                                            {typeof rej.qualityScore === 'number' && rej.qualityScore > 0 && (
                                                <span className="text-amber-300 ml-1.5">({Math.round(rej.qualityScore)}/100)</span>
                                            )}
                                            {rej.reasons && rej.reasons.length > 0 && (
                                                <ul className="list-disc pl-4 mt-0.5 space-y-0.5 opacity-85">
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
                        {generationStatus.type === 'ERROR' && (
                            <button
                                onClick={handleGenerateFresh}
                                className="px-3 py-1 rounded-lg bg-rose-600 hover:bg-rose-500 text-white font-bold text-xs"
                            >
                                Try Again
                            </button>
                        )}
                        <button
                            onClick={() => setGenerationStatus(null)}
                            className="p-1 rounded-lg hover:bg-white/10 text-white/70 hover:text-white"
                            aria-label="Dismiss message"
                        >
                            ✕
                        </button>
                    </div>
                </div>
            )}

            {/* ─── Controls: Search, Filters & Sorting ───────────────────────── */}
            <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-4 sm:p-5 flex flex-col md:flex-row gap-4 items-stretch md:items-center justify-between">
                <div className="relative flex-1">
                    <span className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-gray-400">
                        🔍
                    </span>
                    <input
                        type="text"
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        placeholder="Search by title, technology, problem keyword..."
                        className="w-full pl-10 pr-4 py-2 text-sm bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-500 transition-all placeholder:text-gray-400"
                    />
                </div>

                <div className="flex flex-wrap items-center gap-3">
                    {/* Complexity Filter */}
                    <select
                        value={selectedComplexity}
                        onChange={(e) => setSelectedComplexity(e.target.value)}
                        className="px-3.5 py-2 text-xs font-medium text-gray-700 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-500 transition-all"
                    >
                        <option value="ALL">All Complexities</option>
                        <option value="BEGINNER">Beginner</option>
                        <option value="INTERMEDIATE">Intermediate</option>
                        <option value="ADVANCED">Advanced</option>
                    </select>

                    {/* Min Score Filter */}
                    <select
                        value={minMatch}
                        onChange={(e) => setMinMatch(Number(e.target.value))}
                        className="px-3.5 py-2 text-xs font-medium text-gray-700 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-500 transition-all"
                    >
                        <option value={0}>All Matches (35%+)</option>
                        <option value={60}>Strong Matches (60%+)</option>
                        <option value={75}>Top Matches (75%+)</option>
                    </select>

                    {/* Sort By */}
                    <select
                        value={sortBy}
                        onChange={(e) => setSortBy(e.target.value)}
                        className="px-3.5 py-2 text-xs font-medium text-gray-700 bg-gray-50 border border-gray-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-indigo-500/20 focus:border-indigo-500 transition-all"
                    >
                        <option value="RANK">Sort by Best Match</option>
                        <option value="MATCH_DESC">Highest Match %</option>
                        <option value="QUALITY_DESC">Highest Quality Score</option>
                        <option value="DURATION_ASC">Shortest Duration</option>
                    </select>
                </div>
            </div>

            {/* ─── Loading Skeletons ─────────────────────────────────────────── */}
            {loading && (
                <div className="space-y-4">
                    {[1, 2, 3].map((n) => (
                        <div key={n} className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm animate-pulse space-y-4">
                            <div className="flex justify-between items-start">
                                <div className="space-y-2 w-2/3">
                                    <div className="h-4 bg-gray-200 rounded-md w-1/4" />
                                    <div className="h-6 bg-gray-200 rounded-md w-3/4" />
                                </div>
                                <div className="h-12 w-12 bg-gray-200 rounded-full" />
                            </div>
                            <div className="h-16 bg-gray-100 rounded-xl w-full" />
                            <div className="flex gap-2">
                                <div className="h-6 bg-gray-200 rounded-full w-20" />
                                <div className="h-6 bg-gray-200 rounded-full w-24" />
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* ─── Error State ──────────────────────────────────────────────── */}
            {!loading && error && (
                <div className="bg-rose-50 border border-rose-200 rounded-2xl p-6 text-center space-y-3 shadow-sm">
                    <span className="text-3xl">⚠️</span>
                    <h3 className="text-base font-bold text-rose-900">{error.title || 'Unable to Load Recommendations'}</h3>
                    <p className="text-sm text-rose-700 max-w-lg mx-auto">{error.message || error}</p>
                    <div className="flex flex-wrap justify-center gap-3 pt-2">
                        {error.missing === 'profile' ? (
                            <Link
                                to="/profile"
                                className="px-4 py-2 text-xs font-semibold bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors"
                            >
                                Complete Your Profile →
                            </Link>
                        ) : error.missing === 'assessments' ? (
                            <Link
                                to="/assessments"
                                className="px-4 py-2 text-xs font-semibold bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors"
                            >
                                Take Skill Assessments →
                            </Link>
                        ) : (
                            <>
                                <Link
                                    to="/profile"
                                    className="px-4 py-2 text-xs font-semibold bg-white border border-rose-200 text-rose-800 rounded-xl hover:bg-rose-100 transition-colors"
                                >
                                    Review Profile
                                </Link>
                                <Link
                                    to="/assessments"
                                    className="px-4 py-2 text-xs font-semibold bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors"
                                >
                                    Take Skill Assessments
                                </Link>
                            </>
                        )}
                    </div>
                </div>
            )}

            {/* ─── Empty State ──────────────────────────────────────────────── */}
            {!loading && !error && filteredList.length === 0 && (
                <div className="bg-white rounded-2xl border border-gray-100 p-12 text-center space-y-4 shadow-sm">
                    <span className="text-5xl">🎯</span>
                    <h3 className="text-lg font-bold text-gray-800">No Projects Found Matching Current Criteria</h3>
                    <p className="text-sm text-gray-500 max-w-md mx-auto">
                        {data?.message || 'Try widening your search keywords or resetting your minimum match percentage filter.'}
                    </p>
                    <button
                        onClick={() => {
                            setSearchTerm('');
                            setSelectedComplexity('ALL');
                            setMinMatch(0);
                        }}
                        className="px-5 py-2.5 text-xs font-semibold bg-indigo-50 text-indigo-700 rounded-xl hover:bg-indigo-100 transition-colors"
                    >
                        Reset All Filters
                    </button>
                </div>
            )}

            {/* ─── One Ranked Recommendations List ──────────────────────────── */}
            {!loading && !error && filteredList.length > 0 && (
                <div className="space-y-6">
                    <div className="flex items-center justify-between text-xs text-gray-500 px-1">
                        <span>Showing <strong>{filteredList.length}</strong> vetted real-world project recommendations</span>
                        <span>{filteredList.every(p => p.qualityApproved) ? 'Quality gate verified for shown results' : 'Quality status shown per project'}</span>
                    </div>

                    {filteredList.map((item) => (
                        <div
                            key={item.projectId}
                            className="bg-white rounded-2xl border border-gray-100 hover:border-indigo-200 shadow-sm hover:shadow-md transition-all overflow-hidden flex flex-col md:flex-row divide-y md:divide-y-0 md:divide-x divide-gray-100"
                        >
                            {/* Left Score Column */}
                            <div className="p-6 md:w-56 shrink-0 flex flex-col items-center justify-center text-center bg-gradient-to-b from-gray-50/50 to-white">
                                <div className="mb-2 flex flex-col items-center gap-1">
                                    <span className="px-3 py-1 rounded-full text-xs font-extrabold uppercase bg-slate-900 text-white tracking-wide shadow-sm">
                                        Rank #{item.rankOrder}
                                    </span>
                                    {item.isFreshAlternative && (
                                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800 border border-amber-300">
                                            ✨ Fresh Alternative
                                        </span>
                                    )}
                                    {item.isGeneratedIdea && (
                                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-purple-100 text-purple-800 border border-purple-300">
                                            💡 AI Generated
                                        </span>
                                    )}
                                </div>

                                {/* Circular Score Display */}
                                <div className="relative my-2 h-20 w-20 flex items-center justify-center">
                                    <div className={`absolute inset-0 rounded-full bg-gradient-to-tr ${scoreRingGradient(item.matchScore)} opacity-20`} />
                                    <div className="relative flex flex-col items-center">
                                        <span className="text-2xl font-black text-gray-900 leading-none">
                                            {Math.round(item.matchScore)}%
                                        </span>
                                        <span className="text-[10px] font-bold text-gray-500 uppercase mt-0.5 tracking-tight">
                                            Match
                                        </span>
                                    </div>
                                </div>

                                {/* Feasibility & Suitability Scores */}
                                <div className="mt-2 space-y-1.5 w-full px-1">
                                    <div className="flex items-center justify-between text-[11px] font-semibold bg-indigo-50 text-indigo-800 border border-indigo-200 px-2 py-1 rounded-lg">
                                        <span>Suitability:</span>
                                        <span className="font-extrabold">{Math.round(item.suitabilityScore || item.matchScore)}%</span>
                                    </div>
                                    <div className={`flex items-center justify-between text-[11px] font-semibold border px-2 py-1 rounded-lg ${
                                        item.feasibilityScore != null
                                            ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                            : 'bg-gray-100 text-gray-600 border-gray-200'
                                    }`}>
                                        <span>Feasibility:</span>
                                        <span className="font-extrabold">
                                            {item.feasibilityScore != null ? `${Math.round(item.feasibilityScore)}%` : 'Not available'}
                                        </span>
                                    </div>
                                    <span className="inline-block w-full text-center px-2 py-0.5 rounded-md text-[10px] font-medium bg-gray-100 text-gray-600">
                                        Quality: {item.qualityScore != null ? `${Math.round(item.qualityScore)}/100` : 'Not available'}
                                    </span>
                                </div>
                            </div>

                            {/* Center Project Info */}
                            <div className="p-6 flex-1 space-y-4">
                                <div>
                                    <div className="flex items-center gap-2 mb-2 flex-wrap">
                                        <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold border ${complexityColor(item.complexityLevel)}`}>
                                            {item.complexityLevel}
                                        </span>
                                        <span className="px-2.5 py-0.5 rounded-full text-xs font-medium bg-gray-100 text-gray-700">
                                            {item.domainName}
                                        </span>
                                        <span className="text-xs text-gray-500 flex items-center gap-1">
                                            👥 {item.minTeamSize}–{item.maxTeamSize} members
                                        </span>
                                        <span className="text-xs text-gray-500 flex items-center gap-1">
                                            ⏱ ~{item.estimatedWeeks} weeks
                                        </span>
                                        {item.academicLevelSuitability && (
                                            <span className="text-xs text-gray-500 flex items-center gap-1">
                                                🎓 {item.academicLevelSuitability}
                                            </span>
                                        )}
                                    </div>

                                    <h2 className="text-lg sm:text-xl font-bold text-gray-900 hover:text-indigo-600 transition-colors">
                                        {item.title}
                                    </h2>

                                    {item.recommendationReasons && item.recommendationReasons.length > 0 && (
                                        <div className="mt-2">
                                            <span className="text-[10px] font-bold text-gray-500 uppercase tracking-wider block mb-1">Why Recommended:</span>
                                            <div className="flex flex-wrap gap-1.5">
                                                {item.recommendationReasons.slice(0, 3).map((reason, i) => (
                                                    <span key={i} className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded-md bg-indigo-50 text-indigo-700 border border-indigo-100">
                                                        <span>✓</span> {reason}
                                                    </span>
                                                ))}
                                            </div>
                                        </div>
                                    )}
                                </div>

                                {/* Problem Summary */}
                                <div className="bg-gray-50 rounded-xl p-3.5 border border-gray-100 text-xs text-gray-700 leading-relaxed">
                                    <strong className="text-gray-900 block mb-1">🚨 Real-World Problem Context:</strong>
                                    {item.problemStatement ? (
                                        <p className="line-clamp-2">{item.problemStatement}</p>
                                    ) : (
                                        <p className="line-clamp-2">{item.description}</p>
                                    )}
                                </div>

                                {/* Proposed Solution & Industry Use Case Snippet */}
                                {item.proposedSolution && (
                                    <div className="bg-slate-50 rounded-xl p-3 border border-slate-200/70 text-xs text-slate-700 leading-relaxed">
                                        <strong className="text-slate-900 block mb-0.5">⚙️ Proposed Solution & Workflow:</strong>
                                        <p className="line-clamp-2">{item.proposedSolution}</p>
                                    </div>
                                )}

                                {item.industryValue && (
                                    <div className="bg-blue-50/60 rounded-xl p-2.5 border border-blue-100 text-xs text-blue-900 leading-relaxed flex items-start gap-1.5">
                                        <strong className="shrink-0 text-blue-800">🌐 Industry Use Case:</strong>
                                        <p className="line-clamp-1">{item.industryValue}</p>
                                    </div>
                                )}

                                {/* Outcome / KPIs Snippet */}
                                {item.expectedOutcomeKpis && (
                                    <div className="text-xs text-emerald-900 bg-emerald-50/60 border border-emerald-100 p-2.5 rounded-lg flex items-start gap-2">
                                        <span className="text-emerald-600 font-bold">🎯 KPIs:</span>
                                        <p className="line-clamp-1">{item.expectedOutcomeKpis}</p>
                                    </div>
                                )}

                                {/* Disclosed Skill Gaps (Clickable Links to Learning) */}
                                {item.identifiedGaps && item.identifiedGaps.length > 0 && (
                                    <div className="space-y-1 pt-1">
                                        <span className="text-[10px] font-bold text-amber-700 uppercase tracking-wider block mb-1">Skill Gaps to Close:</span>
                                        <div className="flex flex-wrap gap-1.5">
                                            {item.identifiedGaps.map((gap, i) => (
                                                <Link
                                                    key={i}
                                                    to="/learning"
                                                    className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded-md bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200 transition-colors"
                                                    title="Open Learning Assistant to close this skill gap"
                                                >
                                                    <span>⚠️</span>
                                                    <span>{gap}</span>
                                                    <span className="text-amber-700 font-semibold">→</span>
                                                </Link>
                                            ))}
                                        </div>
                                    </div>
                                )}

                                {/* Required Technologies & Skills Badges and Action Button */}
                                <div className="pt-2 flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-t border-gray-100">
                                    <div className="flex flex-col gap-1 text-[11px]">
                                        {item.technologies && item.technologies.length > 0 && (
                                            <div className="flex items-center gap-1.5 flex-wrap">
                                                <span className="font-bold text-gray-500 text-[10px] uppercase">Tech:</span>
                                                {item.technologies.slice(0, 4).map((t, i) => (
                                                    <span key={i} className="text-[10px] font-semibold bg-blue-50 text-blue-700 border border-blue-100 px-2 py-0.5 rounded">
                                                        {t}
                                                    </span>
                                                ))}
                                            </div>
                                        )}
                                        {item.requiredSkills && item.requiredSkills.length > 0 && (
                                            <div className="flex items-center gap-1.5 flex-wrap">
                                                <span className="font-bold text-gray-500 text-[10px] uppercase">Skills:</span>
                                                {item.requiredSkills.slice(0, 4).map((s, i) => (
                                                    <span key={i} className="text-[10px] font-semibold bg-purple-50 text-purple-700 border border-purple-100 px-2 py-0.5 rounded">
                                                        {s}
                                                    </span>
                                                ))}
                                            </div>
                                        )}
                                    </div>

                                    <button
                                        onClick={() => setSelectedProject(item)}
                                        className="px-4 py-2 text-xs font-bold rounded-xl bg-gray-900 hover:bg-indigo-600 text-white shadow-sm transition-colors flex items-center gap-1.5 shrink-0 self-end sm:self-auto"
                                    >
                                        <span>View Full Project Dossier</span>
                                        <span>→</span>
                                    </button>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* ─── Next Step Journey Card ────────────────────────────────────── */}
            <div className="mt-8 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Step</p>
                    <h3 className="text-base font-bold text-gray-900 mt-0.5">Plan your selected project</h3>
                    <p className="text-xs text-gray-600 mt-0.5">
                        Open the Planning &amp; Roadmap workspace to run a technology check, estimate effort, and build your execution schedule.
                    </p>
                </div>
                <Link
                    to={activeProjectCtx?.activeProjectId ? `/roadmap/${activeProjectCtx.activeProjectId}` : '/roadmap'}
                    className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
                >
                    <span>Next: Planning &amp; Roadmap</span>
                    <span>→</span>
                </Link>
            </div>

            {/* ─── Detail Modal ─────────────────────────────────────────────── */}
            <ProjectDetailModal
                project={selectedProject}
                onClose={() => setSelectedProject(null)}
            />

            {/* ─── Generation History Modal ─────────────────────────────────── */}
            <GenerationHistoryModal
                isOpen={showHistoryModal}
                onClose={() => setShowHistoryModal(false)}
                onSelectProjectId={handleSelectProjectId}
            />
        </div>
    );
};

export default ProjectRecommendations;
