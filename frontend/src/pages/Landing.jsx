import React, { useContext } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';

// Editable institution or team attribution shown in the landing footer.
const INSTITUTION_TEXT = 'Academic Engineering Project Workspace';

const PROBLEM_POINTS = [
    {
        title: 'Choosing a feasible project',
        description:
            'Selecting a topic matched to your current programming skills, team size, and available weekly hours instead of guessing scope.',
    },
    {
        title: 'Planning and tracking it',
        description:
            'Turning broad objectives into verified technology checks, realistic effort estimates, milestones, tasks, and risk warnings.',
    },
    {
        title: 'Being ready for the viva',
        description:
            'Connecting requirements to design, code, and tests while preparing project-specific answers before final evaluation.',
    },
];

const JOURNEY_STAGES = [
    {
        step: '01',
        name: 'Set up',
        feature: 'Build your student profile and complete skill assessments.',
    },
    {
        step: '02',
        name: 'Choose',
        feature: 'Inspect personalized recommendations, skill gaps, and feasibility status.',
    },
    {
        step: '03',
        name: 'Plan',
        feature: 'Run tech check, effort estimation, and personalized roadmap generation.',
    },
    {
        step: '04',
        name: 'Build',
        feature: 'Manage execution tasks, effort logs, risk warnings, team roles, and learning paths.',
    },
    {
        step: '05',
        name: 'Control',
        feature: 'Evaluate requirement change impact across schedule, effort, and risks.',
    },
    {
        step: '06',
        name: 'Verify',
        feature: 'Maintain requirement traceability links and run weighted quality evaluation.',
    },
    {
        step: '07',
        name: 'Defend',
        feature: 'Practice viva prep questions and generate a unified readiness report.',
    },
];

const FEATURE_CARDS = [
    {
        title: 'Profile & Skill Assessments',
        description:
            'Record engineering branch, preferred domain, prior experience, and assessed proficiency levels from beginner to expert.',
    },
    {
        title: 'Personalized Recommendations & Gaps',
        description:
            'Compare real-world project ideas against your assessed profile, view suitability reasons, and link gaps directly to learning resources.',
    },
    {
        title: 'Tech Check, Effort & Roadmap',
        description:
            'Validate technology stack fit, calculate effort hours with explicit assumptions, and generate structured milestones and tasks.',
    },
    {
        title: 'Execution, Risk Center & Teams',
        description:
            'Create milestones and tasks, log actual effort hours, monitor early risk warnings, and collaborate across student team roles.',
    },
    {
        title: 'Change Impact & Traceability',
        description:
            'Analyze scope changes before approval and trace requirements across design notes, implementation components, and test evidence.',
    },
    {
        title: 'Quality, Viva Prep & Readiness Report',
        description:
            'Run quality checks, answer tailored beginner-to-advanced viva questions, and export your project readiness report.',
    },
];

const TECH_STACK = [
    'React',
    'Spring Boot',
    'MySQL',
    'FastAPI + scikit-learn',
];

const Landing = () => {
    const { user, token, isLoading } = useContext(AuthContext);

    if (isLoading) {
        return null;
    }

    if (token && user) {
        return <Navigate to="/dashboard" replace />;
    }

    return (
        <div className="max-w-6xl mx-auto space-y-16 py-4 sm:py-8">
            {/* Hero */}
            <header className="relative overflow-hidden rounded-2xl bg-gradient-to-br from-indigo-600 via-indigo-700 to-violet-700 px-6 py-12 sm:px-10 sm:py-16 text-white shadow-xl shadow-indigo-200/70">
                <div className="relative max-w-3xl space-y-6">
                    <p className="inline-flex items-center rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide text-indigo-50 ring-1 ring-white/25">
                        Academic Project Planning &amp; Readiness Workspace
                    </p>
                    <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight leading-tight text-white">
                        ProjectGuard
                    </h1>
                    <p className="text-base sm:text-xl text-indigo-100 leading-relaxed max-w-2xl">
                        Plan, track, and defend a final-year project from initial skill assessment to your final readiness report.
                    </p>
                    <div className="flex flex-col sm:flex-row sm:items-center gap-3 pt-2">
                        <Link
                            to="/register"
                            className="inline-flex items-center justify-center min-h-[44px] px-6 py-3 rounded-xl bg-white text-indigo-700 font-semibold text-sm sm:text-base shadow-sm hover:bg-indigo-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white transition-colors"
                        >
                            Create account
                        </Link>
                        <Link
                            to="/login"
                            className="inline-flex items-center justify-center min-h-[44px] px-6 py-3 rounded-xl border border-indigo-200/80 bg-indigo-950/35 text-white font-semibold text-sm sm:text-base hover:bg-indigo-950/55 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white transition-colors"
                        >
                            Log in
                        </Link>
                    </div>
                </div>
            </header>

            {/* Problem */}
            <section className="space-y-6">
                <div className="space-y-2">
                    <h2 className="text-2xl sm:text-3xl font-bold text-slate-900">
                        Why Final-Year Projects Break Down
                    </h2>
                    <p className="text-slate-600 text-sm sm:text-base max-w-2xl">
                        Most student project delays come from three avoidable gaps across the semester.
                    </p>
                </div>
                <ul className="grid grid-cols-1 md:grid-cols-3 gap-5">
                    {PROBLEM_POINTS.map((point) => (
                        <li
                            key={point.title}
                            className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-2"
                        >
                            <h3 className="text-base font-semibold text-slate-900">
                                {point.title}
                            </h3>
                            <p className="text-sm text-slate-600 leading-relaxed">
                                {point.description}
                            </p>
                        </li>
                    ))}
                </ul>
            </section>

            {/* How it works */}
            <section className="space-y-6">
                <div className="space-y-2">
                    <h2 className="text-2xl sm:text-3xl font-bold text-slate-900">
                        How It Works
                    </h2>
                    <p className="text-slate-600 text-sm sm:text-base max-w-2xl">
                        Follow a connected seven-stage workflow built directly around your project record.
                    </p>
                </div>

                {/* Inline SVG 7-stage flow overview (hidden from screen readers; full accessible list below) */}
                <div className="hidden md:block bg-white rounded-2xl border border-slate-200 p-5 shadow-sm overflow-x-auto">
                    <svg
                        aria-hidden="true"
                        viewBox="0 0 980 86"
                        className="w-full h-auto min-w-[680px]"
                        fill="none"
                        xmlns="http://www.w3.org/2000/svg"
                    >
                        <line x1="70" y1="30" x2="910" y2="30" stroke="#C7D2FE" strokeWidth="3" strokeLinecap="round" />
                        {JOURNEY_STAGES.map((stage, index) => {
                            const cx = 70 + index * 140;
                            return (
                                <g key={stage.step}>
                                    <circle cx={cx} cy="30" r="18" fill="#4F46E5" />
                                    <text
                                        x={cx}
                                        y="35"
                                        textAnchor="middle"
                                        fill="#FFFFFF"
                                        fontSize="12"
                                        fontWeight="700"
                                        fontFamily="Inter, ui-sans-serif, system-ui, sans-serif"
                                    >
                                        {index + 1}
                                    </text>
                                    <text
                                        x={cx}
                                        y="72"
                                        textAnchor="middle"
                                        fill="#1E293B"
                                        fontSize="13"
                                        fontWeight="600"
                                        fontFamily="Inter, ui-sans-serif, system-ui, sans-serif"
                                    >
                                        {stage.name}
                                    </text>
                                </g>
                            );
                        })}
                    </svg>
                </div>

                <ol className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    {JOURNEY_STAGES.map((stage) => (
                        <li
                            key={stage.step}
                            className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex flex-col gap-2"
                        >
                            <div className="flex items-center gap-2.5">
                                <span className="inline-flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-50 text-indigo-700 text-xs font-bold border border-indigo-200">
                                    {stage.step}
                                </span>
                                <h3 className="text-base font-semibold text-slate-900">
                                    {stage.name}
                                </h3>
                            </div>
                            <p className="text-sm text-slate-600 leading-relaxed">
                                {stage.feature}
                            </p>
                        </li>
                    ))}
                </ol>
            </section>

            {/* Features */}
            <section className="space-y-6">
                <div className="space-y-2">
                    <h2 className="text-2xl sm:text-3xl font-bold text-slate-900">
                        What Exists in ProjectGuard Today
                    </h2>
                    <p className="text-slate-600 text-sm sm:text-base max-w-2xl">
                        Every card below maps to an active student workflow in the application.
                    </p>
                </div>
                <ul className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                    {FEATURE_CARDS.map((card) => (
                        <li
                            key={card.title}
                            className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-2"
                        >
                            <h3 className="text-base font-semibold text-slate-900">
                                {card.title}
                            </h3>
                            <p className="text-sm text-slate-600 leading-relaxed">
                                {card.description}
                            </p>
                        </li>
                    ))}
                </ul>
            </section>

            {/* Honest by design */}
            <section className="bg-slate-900 text-slate-100 rounded-2xl p-6 sm:p-10 shadow-sm space-y-4">
                <p className="text-xs font-semibold uppercase tracking-wider text-indigo-300">
                    Transparency
                </p>
                <h2 className="text-2xl sm:text-3xl font-bold text-white">
                    Honest by Design
                </h2>
                <p className="text-sm sm:text-base text-slate-200 leading-relaxed max-w-3xl">
                    The feasibility ML model trains only on verified real project outcomes — at least 50 validated records covering both feasible and not-feasible outcomes. Until that verified threshold is met, ProjectGuard displays &ldquo;training pending&rdquo; alongside rule-based guidance and never fabricates scores or predictions.
                </p>
            </section>

            {/* For students and evaluators */}
            <section className="space-y-6">
                <h2 className="text-2xl sm:text-3xl font-bold text-slate-900">
                    For Students and Evaluators
                </h2>
                <ul className="grid grid-cols-1 md:grid-cols-2 gap-5">
                    <li className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-1.5">
                        <h3 className="text-base font-semibold text-slate-900">
                            Students
                        </h3>
                        <p className="text-sm text-slate-600 leading-relaxed">
                            Assess skills, select realistic projects, plan milestones, log effort, track risks, verify traceability, and prepare for viva defense in one place.
                        </p>
                    </li>
                    <li className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-1.5">
                        <h3 className="text-base font-semibold text-slate-900">
                            Evaluators &amp; Administrators
                        </h3>
                        <p className="text-sm text-slate-600 leading-relaxed">
                            Monitor cross-project risks, verify submitted project outcomes with evidence, and manage ML dataset quality and model readiness.
                        </p>
                    </li>
                </ul>
            </section>

            {/* Tech strip */}
            <section className="space-y-4">
                <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-500">
                    Built With
                </h2>
                <ul className="flex flex-wrap gap-3">
                    {TECH_STACK.map((tech) => (
                        <li
                            key={tech}
                            className="px-4 py-2 rounded-xl bg-white border border-slate-200 text-sm font-medium text-slate-800 shadow-xs"
                        >
                            {tech}
                        </li>
                    ))}
                </ul>
            </section>

            {/* Footer */}
            <footer className="border-t border-slate-200 pt-8 pb-4 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 text-sm text-slate-600">
                <p className="font-medium text-slate-800">
                    ProjectGuard, MCA final-year project
                </p>
                <p>{INSTITUTION_TEXT}</p>
            </footer>
        </div>
    );
};

export default Landing;
