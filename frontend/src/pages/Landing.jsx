import React, { Suspense, lazy, useContext, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { MotionConfig, motion, useReducedMotion } from 'framer-motion';
import { AuthContext } from '../context/AuthContext';
import { HIDE_ML_TRAINING_STATUS } from '../config/demoMode';
import HeroNeuralStaticFallback from '../components/landing/HeroNeuralStaticFallback';
import {
    Badge,
    Card,
    FooterBrandMark,
    Icon,
    LogoMark,
    buttonClasses,
} from '../components/ui';

const HeroNeuralVisual = lazy(() => import('../components/landing/HeroNeuralVisual'));

const FOOTER_DESCRIPTION = 'ProjectGuard \u2013 Intelligent Project Planning & Risk Analysis.';

const PROBLEM_SOLUTION_ITEMS = [
    {
        icon: 'compass',
        title: 'Feasible Project Choice',
        problem: 'Teams pick capstone titles from trends without checking real skill or capacity limits.',
        solution: 'Matches projects against assessed proficiency, team size, and weekly engineering hours.',
    },
    {
        icon: 'target',
        title: 'Skill Gaps',
        problem: 'Missing prerequisites surface mid-semester after architecture choices are locked in.',
        solution: 'Surfaces unassessed and missing skills upfront and routes them to tailored learning milestones.',
    },
    {
        icon: 'clock',
        title: 'Unclear Timelines',
        problem: 'Ad-hoc schedules undercount integration, testing, and documentation hours.',
        solution: 'Computes structured phase effort assumptions and converts them into executable roadmaps.',
    },
    {
        icon: 'shield',
        title: 'Hidden Risks',
        problem: 'Delayed deliverables, scope creep, and bottlenecks stay invisible until review week.',
        solution: 'Evaluates Schedule, Technical, Resource, Requirement, and Quality risks continuously.',
    },
    {
        icon: 'layers',
        title: 'Progress Tracking',
        problem: 'Tasks, hours, traceability notes, and viva answers sit scattered across disconnected tools.',
        solution: 'Unifies tasks, effort logs, traceability links, quality checks, and defense readiness in one workspace.',
    },
];

const WORKFLOW_STAGES = [
    {
        key: 'GET STARTED',
        title: 'Profile & Assessments',
        icon: 'user',
        summary: 'Capture academic branch, available weekly hours, domain focus, and baseline skill quiz scores.',
    },
    {
        key: 'PROJECTS',
        title: 'Discovery & Feasibility',
        icon: 'sparkles',
        summary: 'Compare catalog recommendations, review baseline feasibility signals, and check public-data risk.',
    },
    {
        key: 'PLAN',
        title: 'Stack, Effort & Roadmap',
        icon: 'map',
        summary: 'Validate stack prerequisites, calculate 7-phase effort bounds, resolve gaps, and build milestones.',
    },
    {
        key: 'BUILD',
        title: 'Execution, Teams & Risks',
        icon: 'shield',
        summary: 'Coordinate shared team tasks, log effort hours, monitor 5D risks, and analyze scope changes.',
    },
    {
        key: 'FINISH',
        title: 'Verify & Defend',
        icon: 'fileCheck',
        summary: 'Map requirement-to-test traceability, verify quality evidence, practice viva prep, and export readiness.',
    },
];

const BENTO_TILES = [
    {
        icon: 'user',
        title: 'Profile & Skill Assessment',
        description: 'Structured student engineering profile and domain diagnostic quizzes across core stacks.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'sparkles',
        title: 'Personalized Recommendations',
        description: 'Ranked project candidates matched by domain alignment, skills, complexity, and team bandwidth.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'trendingUp',
        title: 'Profile Baseline Feasibility',
        description: 'Honest heuristic feasibility analysis anchored strictly to real student capacity and requirements.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'info',
        title: 'Public-Data Risk Research',
        description: 'Isolated statistical comparison built from public IT-project datasets with transparent accuracy bounds.',
        badge: 'Estimated from public IT-project data. Not a ProjectGuard-verified model.',
        span: 'lg:col-span-6',
    },
    {
        icon: 'wrench',
        title: 'Tech Stack Compatibility',
        description: 'Checks frontend, backend, database, AI/ML, and DevOps layer readiness before coding starts.',
        span: 'lg:col-span-3',
    },
    {
        icon: 'bookOpen',
        title: 'Skill Gaps & Learning Paths',
        description: 'Identifies unverified skills and maps structured daily study budgets and learning milestones.',
        span: 'lg:col-span-3',
    },
    {
        icon: 'map',
        title: 'Personalized Roadmap & Effort',
        description: 'Synchronizes deterministic effort estimates directly into structured project milestones and task sprints.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'users',
        title: 'Execution & Shared Team Tasks',
        description: 'Role-scoped team collaboration, task ownership, effort logging, and before/after scope change impact.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'alertTriangle',
        title: 'Multi-Dimensional Risk Monitoring',
        description: 'Tracks Schedule, Technical, Resource, Requirement, and Quality warnings with mitigation actions.',
        span: 'lg:col-span-4',
    },
    {
        icon: 'graduationCap',
        title: 'Traceability, Quality & Defense',
        description: 'Requirement-to-test trace links, evidence-gated manual/automated checks, viva coach, and final readiness report.',
        span: 'lg:col-span-12',
    },
];

const PRODUCT_SHOWCASE_SCREENS = [
    {
        id: 'dashboard',
        label: 'Dashboard',
        caption: 'Workspace overview synchronizing skills, assessments, time bandwidth, and active journey stage.',
        src: '/screenshots/dashboard.png',
        alt: 'ProjectGuard student dashboard showing skills, weekly capacity, and workflow stage overview',
    },
    {
        id: 'recommendations',
        label: 'Recommendations',
        caption: 'Ranked project candidates paired with domain alignment diagnostics and optional quality-gated synthesis.',
        src: '/screenshots/recommendations.png',
        alt: 'ProjectGuard recommendations view ranking candidate software projects against student fit',
    },
    {
        id: 'skill-analysis',
        label: 'Skill Analysis',
        caption: 'Skill gap detection surfacing unassessed requirements and actionable study focus areas.',
        src: '/screenshots/skill-analysis.png',
        alt: 'ProjectGuard skill gap analysis tab highlighting stack gaps and assessment coverage',
    },
    {
        id: 'feasibility',
        label: 'Feasibility',
        caption: 'Profile baseline feasibility inspection alongside isolated public-data risk estimation.',
        src: '/screenshots/feasibility.png',
        alt: 'ProjectGuard feasibility predictor displaying baseline inputs from student profile and project scope',
    },
    {
        id: 'roadmap',
        label: 'Roadmap',
        caption: 'Generated phase milestones, hour budgets, and executable task checklists.',
        src: '/screenshots/roadmap.png',
        alt: 'ProjectGuard project roadmap displaying milestone timeline and engineering tasks',
    },
    {
        id: 'risk-center',
        label: 'Risk Center',
        caption: 'Institution-wide risk governance tracking active dimensions, severity spread, and overdue deliverables.',
        src: '/screenshots/risk-center.png',
        alt: 'ProjectGuard admin risk center showing active risk categories, severity counts, and flagged projects',
    },
    {
        id: 'readiness-report',
        label: 'Readiness Report',
        caption: 'Evidence-driven final defense readiness evaluation combining traceability, quality checks, and viva prep.',
        src: '/screenshots/readiness-report.png',
        alt: 'ProjectGuard final readiness report aggregating verification dimensions and blockers',
    },
];

const TECH_STACK = ['React', 'Spring Boot', 'MySQL', 'FastAPI + scikit-learn'];

const FOOTER_LINKS = [
    { href: '#problem', label: 'Overview' },
    { href: '#journey', label: 'Workflow' },
    { href: '#features', label: 'Modules' },
    { href: '#showcase', label: 'Showcase' },
    { href: '#intelligence', label: 'Intelligence' },
    { href: '#faq', label: 'FAQ' },
];

const Landing = () => {
    const auth = useContext(AuthContext);
    const shouldReduceMotion = useReducedMotion();
    const [openFaq, setOpenFaq] = useState(0);
    const [activeScreenIdx, setActiveScreenIdx] = useState(0);
    const [useInteractive3D, setUseInteractive3D] = useState(false);
    const [canAnimate, setCanAnimate] = useState(false);

    useEffect(() => {
        if (typeof window === 'undefined') return undefined;

        const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        const desktopWidth = window.matchMedia('(min-width: 768px)').matches;
        const saveData = Boolean(navigator.connection?.saveData);
        const lowCores = typeof navigator.hardwareConcurrency === 'number' && navigator.hardwareConcurrency <= 2;

        setCanAnimate(!reduced);
        setUseInteractive3D(!reduced && desktopWidth && !saveData && !lowCores);

        const mediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
        const onChange = (e) => {
            setCanAnimate(!e.matches);
            setUseInteractive3D(!e.matches && window.matchMedia('(min-width: 768px)').matches && !saveData && !lowCores);
        };
        mediaQuery.addEventListener?.('change', onChange);
        return () => mediaQuery.removeEventListener?.('change', onChange);
    }, []);

    if (auth?.isLoading) {
        return null;
    }

    if (auth?.user) {
        return <Navigate to="/dashboard" replace />;
    }

    const activeScreen = PRODUCT_SHOWCASE_SCREENS[activeScreenIdx];
    const leftFloatScreen = PRODUCT_SHOWCASE_SCREENS[(activeScreenIdx + 1) % PRODUCT_SHOWCASE_SCREENS.length];
    const rightFloatScreen = PRODUCT_SHOWCASE_SCREENS[(activeScreenIdx + 2) % PRODUCT_SHOWCASE_SCREENS.length];

    const faqItems = [
        {
            q: 'What is ProjectGuard?',
            a: 'ProjectGuard is a full-lifecycle engineering project planning, feasibility evaluation, execution risk monitoring, traceability, and technical defense preparation platform.',
        },
        {
            q: 'Who can use ProjectGuard?',
            a: 'Engineering students and project teams manage their profile, selection, planning, tasks, and viva prep under the STUDENT role, while evaluators and faculty coordinators govern oversight under the ADMIN role.',
        },
        {
            q: 'How do recommendations and feasibility baseline checks work?',
            a: 'Recommendations evaluate skill coverage, quiz results, preferred domains, team size, and weekly capacity using deterministic scoring rules. Baseline feasibility inspects real project scope and profile capacity without inventing numbers.',
        },
        {
            q: 'How is risk estimated across the workflow?',
            a: 'During execution, risk telemetry aggregates real milestone delays, overdue tasks, requirement scope changes, and missing evidence. Separately, an optional statistical comparison is clearly labelled: "Estimated from public IT-project data. Not a ProjectGuard-verified model."',
        },
        {
            q: 'Is the feasibility ML model verified in production?',
            a: HIDE_ML_TRAINING_STATUS
                ? 'Feasibility decisions on student workflows currently use deterministic profile-based rules plus clearly labelled public-data statistical context rather than a ProjectGuard-verified predictive ML model.'
                : 'No. Production feasibility ML training remains blocked ("training pending") until at least 50 verified real student project outcomes covering both feasible and not-feasible classes are collected and audited.',
        },
        {
            q: 'What can administrators and coordinators manage?',
            a: 'Administrators inspect platform health, cross-project risk warnings, overdue milestone alerts, outcome verification queues, ML dataset readiness criteria, and user role status.',
        },
    ];

    const revealProps = canAnimate && !shouldReduceMotion
        ? {
            initial: { opacity: 0.92, y: 14 },
            whileInView: { opacity: 1, y: 0 },
            viewport: { once: true, amount: 0.08 },
            transition: { duration: 0.35, ease: 'easeOut' },
        }
        : {};

    return (
        <MotionConfig reducedMotion="user">
            <div className="bg-surface-muted text-ink-primary">
                {/* 1. Dark Navy Hero Section */}
                <header className="relative bg-navy text-ink-on-dark border-b border-sidebar-active overflow-hidden">
                    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 sm:py-20">
                        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-center">
                            <div className="lg:col-span-6 space-y-6">
                                <div className="inline-flex items-center gap-2.5 px-3 py-1.5 rounded-full bg-sidebar-hover border border-sidebar-active text-ink-secondary-on-dark text-xs font-semibold tracking-wide uppercase">
                                    <LogoMark className="w-5 h-5" />
                                    <span>ProjectGuard · Enterprise Project Intelligence</span>
                                </div>

                                <div className="space-y-4">
                                    <h1 className="text-3xl sm:text-5xl font-bold tracking-tight text-ink-on-dark leading-[1.12]">
                                        Turn Project Ideas Into Executable, Risk-Aware Projects.
                                    </h1>
                                    <p className="text-base sm:text-lg text-ink-secondary-on-dark leading-relaxed max-w-xl">
                                        Align project scope with verified skills, estimate deterministic engineering effort, monitor delivery risk, and trace every requirement to technical viva readiness.
                                    </p>
                                </div>

                                <div className="flex flex-wrap items-center gap-3 pt-1">
                                    <Link
                                        to="/register"
                                        className={buttonClasses({ variant: 'primary', size: 'lg' })}
                                    >
                                        Get Started
                                    </Link>
                                    <Link
                                        to="/login"
                                        className="inline-flex items-center justify-center gap-2 rounded-control font-medium transition-colors min-h-[48px] px-5 text-base bg-sidebar-hover text-ink-on-dark border border-sidebar-active hover:bg-sidebar-active focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
                                    >
                                        Sign In
                                    </Link>
                                </div>

                                <div className="pt-2 flex flex-wrap items-center gap-x-6 gap-y-2 text-xs font-medium text-ink-secondary-on-dark">
                                    <span className="inline-flex items-center gap-1.5">
                                        <Icon name="checkCircle" className="w-4 h-4 text-accent" />
                                        5 Connected Lifecycle Stages
                                    </span>
                                    <span className="inline-flex items-center gap-1.5">
                                        <Icon name="lock" className="w-4 h-4 text-accent" />
                                        Role-Isolated RBAC
                                    </span>
                                    <span className="inline-flex items-center gap-1.5">
                                        <Icon name="fileCheck" className="w-4 h-4 text-accent" />
                                        Print-Ready Readiness Report
                                    </span>
                                </div>
                            </div>

                            <div className="lg:col-span-6">
                                {useInteractive3D ? (
                                    <Suspense fallback={<HeroNeuralStaticFallback />}>
                                        <HeroNeuralVisual />
                                    </Suspense>
                                ) : (
                                    <HeroNeuralStaticFallback />
                                )}
                            </div>
                        </div>
                    </div>
                </header>

                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 sm:py-20 space-y-20">
                    {/* 2. Problem & Solution */}
                    <motion.section id="problem" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="space-y-2 max-w-2xl">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Problem &amp; Engineering Solution
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                Replacing Guesswork With Verifiable Structure
                            </h2>
                            <p className="text-ink-secondary text-sm sm:text-base">
                                Capstone and final-year engineering teams typically struggle across five critical planning and control gaps.
                            </p>
                        </div>

                        <ul className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                            {PROBLEM_SOLUTION_ITEMS.map((item) => (
                                <li key={item.title} className="h-full">
                                    <Card hover padding="md" className="h-full flex flex-col justify-between gap-4">
                                        <div className="space-y-3">
                                            <div className="w-10 h-10 rounded-control bg-accent-soft border border-primary/15 text-primary flex items-center justify-center">
                                                <Icon name={item.icon} className="w-5 h-5" />
                                            </div>
                                            <h3 className="text-base font-semibold text-ink-primary">
                                                {item.title}
                                            </h3>
                                            <p className="text-sm text-ink-secondary leading-relaxed">
                                                <span className="font-semibold text-danger-fg">Gap:</span> {item.problem}
                                            </p>
                                        </div>
                                        <div className="pt-3 border-t border-divider text-sm text-ink-primary leading-relaxed">
                                            <span className="font-semibold text-success-fg">Solution:</span> {item.solution}
                                        </div>
                                    </Card>
                                </li>
                            ))}
                        </ul>
                    </motion.section>

                    {/* 3. Connected 5-Stage Journey */}
                    <motion.section id="journey" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="space-y-2 max-w-2xl">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Connected Workflow
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                Five Stages From Idea Selection to Technical Defense
                            </h2>
                            <p className="text-ink-secondary text-sm sm:text-base">
                                Data captured in earlier stages flows automatically into planning, risk checks, and final readiness without manual re-entry.
                            </p>
                        </div>

                        {/* Desktop Horizontal Animated Pipeline */}
                        <div className="hidden lg:block relative">
                            <svg
                                aria-hidden="true"
                                viewBox="0 0 1000 24"
                                className="w-full h-6 px-12"
                                fill="none"
                                preserveAspectRatio="none"
                            >
                                <line
                                    x1="40"
                                    y1="12"
                                    x2="960"
                                    y2="12"
                                    stroke="var(--color-border-strong)"
                                    strokeWidth="2"
                                />
                                <line
                                    x1="40"
                                    y1="12"
                                    x2="960"
                                    y2="12"
                                    stroke="var(--color-primary)"
                                    strokeWidth="2.5"
                                    className="pg-flow-line"
                                />
                            </svg>

                            <ol className="grid grid-cols-5 gap-4 mt-2">
                                {WORKFLOW_STAGES.map((stage, idx) => (
                                    <li key={stage.key}>
                                        <Card hover padding="md" className="h-full space-y-2.5">
                                            <div className="flex items-center justify-between gap-2">
                                                <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-control bg-accent-soft text-primary text-xs font-bold border border-primary/20">
                                                    0{idx + 1} · {stage.key}
                                                </span>
                                                <Icon name={stage.icon} className="w-4 h-4 text-ink-muted-text" />
                                            </div>
                                            <h3 className="text-sm font-semibold text-ink-primary">
                                                {stage.title}
                                            </h3>
                                            <p className="text-xs text-ink-secondary leading-relaxed">
                                                {stage.summary}
                                            </p>
                                        </Card>
                                    </li>
                                ))}
                            </ol>
                        </div>

                        {/* Mobile & Tablet Vertical Connected Pipeline */}
                        <ol className="lg:hidden relative space-y-4 pl-6 border-l-2 border-dashed border-primary/40">
                            {WORKFLOW_STAGES.map((stage, idx) => (
                                <li key={stage.key} className="relative">
                                    <span
                                        aria-hidden="true"
                                        className="absolute -left-[31px] top-5 w-4 h-4 rounded-full bg-primary border-2 border-surface"
                                    />
                                    <Card padding="md" className="space-y-2">
                                        <div className="flex items-center justify-between gap-2">
                                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-control bg-accent-soft text-primary text-xs font-bold">
                                                0{idx + 1} · {stage.key}
                                            </span>
                                            <Icon name={stage.icon} className="w-4 h-4 text-ink-muted-text" />
                                        </div>
                                        <h3 className="text-base font-semibold text-ink-primary">
                                            {stage.title}
                                        </h3>
                                        <p className="text-sm text-ink-secondary leading-relaxed">
                                            {stage.summary}
                                        </p>
                                    </Card>
                                </li>
                            ))}
                        </ol>
                    </motion.section>

                    {/* 4. Bento Grid (10 Implemented Modules) */}
                    <motion.section id="features" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="space-y-2 max-w-2xl">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Platform Capabilities
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                End-to-End Engineering Modules
                            </h2>
                            <p className="text-ink-secondary text-sm sm:text-base">
                                Every tile maps directly to implemented backend services, persisted database records, and live workspace views.
                            </p>
                        </div>

                        <ul className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-4">
                            {BENTO_TILES.map((tile) => (
                                <li key={tile.title} className={`col-span-1 ${tile.span}`}>
                                    <Card hover padding="md" className="h-full flex flex-col justify-between gap-3">
                                        <div className="space-y-2.5">
                                            <div className="w-9 h-9 rounded-control bg-surface-secondary border border-border text-primary flex items-center justify-center">
                                                <Icon name={tile.icon} className="w-4 h-4" />
                                            </div>
                                            <h3 className="text-base font-semibold text-ink-primary">
                                                {tile.title}
                                            </h3>
                                            <p className="text-sm text-ink-secondary leading-relaxed">
                                                {tile.description}
                                            </p>
                                        </div>
                                        {tile.badge && (
                                            <div className="pt-1">
                                                <Badge variant="info" icon="info">
                                                    {tile.badge}
                                                </Badge>
                                            </div>
                                        )}
                                    </Card>
                                </li>
                            ))}
                        </ul>
                    </motion.section>

                    {/* 5. Product Showcase (Real Captures from Test DB) */}
                    <motion.section id="showcase" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
                            <div className="space-y-2 max-w-2xl">
                                <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                    Product Showcase
                                </p>
                                <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                    Live Application Screens
                                </h2>
                                <p className="text-ink-secondary text-sm sm:text-base">
                                    Authentic interfaces captured directly from the running ProjectGuard workspace using sample test records.
                                </p>
                            </div>
                            <Badge variant="neutral" icon="database" className="w-fit shrink-0">
                                Demo workspace: sample test data
                            </Badge>
                        </div>

                        {/* Screen Switcher Controls */}
                        <div
                            role="tablist"
                            aria-label="Product workspace screenshots"
                            className="flex flex-wrap gap-2"
                        >
                            {PRODUCT_SHOWCASE_SCREENS.map((screen, idx) => {
                                const active = idx === activeScreenIdx;
                                return (
                                    <button
                                        key={screen.id}
                                        type="button"
                                        role="tab"
                                        aria-selected={active}
                                        onClick={() => setActiveScreenIdx(idx)}
                                        className={`min-h-[44px] px-3.5 py-2 rounded-control text-sm sm:text-xs font-semibold border transition-colors cursor-pointer ${
                                            active
                                                ? 'bg-primary text-ink-on-dark border-primary shadow-card'
                                                : 'bg-surface text-ink-secondary border-border hover:text-ink-primary hover:bg-surface-secondary'
                                        }`}
                                    >
                                        {screen.label}
                                    </button>
                                );
                            })}
                        </div>

                        {/* Floating Frame Composition */}
                        <div className="relative rounded-panel bg-navy p-4 sm:p-6 lg:p-8 border border-sidebar-active shadow-elevated overflow-hidden">
                            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-center">
                                {/* Primary Featured Screen */}
                                <div className="lg:col-span-8 bg-surface rounded-card border border-border shadow-elevated overflow-hidden">
                                    <div className="px-4 py-2.5 bg-surface-secondary border-b border-border flex flex-wrap items-center justify-between gap-2">
                                        <span className="text-xs font-semibold text-ink-primary">
                                            {activeScreen.label}
                                        </span>
                                        <span className="text-xs font-medium text-ink-muted-text">
                                            Demo workspace: sample test data
                                        </span>
                                    </div>
                                    <img
                                        src={activeScreen.src}
                                        alt={activeScreen.alt}
                                        width="1280"
                                        height="800"
                                        loading="lazy"
                                        className="w-full h-auto block bg-surface-muted"
                                    />
                                    <div className="px-4 py-3 bg-surface border-t border-divider">
                                        <p className="text-sm text-ink-secondary">
                                            {activeScreen.caption}
                                        </p>
                                    </div>
                                </div>

                                {/* Floating Side Composition Cards */}
                                <div className="lg:col-span-4 space-y-4">
                                    {[leftFloatScreen, rightFloatScreen].map((preview) => {
                                        const targetIdx = PRODUCT_SHOWCASE_SCREENS.findIndex((s) => s.id === preview.id);
                                        return (
                                            <button
                                                key={preview.id}
                                                type="button"
                                                onClick={() => setActiveScreenIdx(targetIdx)}
                                                className="w-full text-left bg-sidebar-hover hover:bg-sidebar-active border border-sidebar-active rounded-card overflow-hidden transition-colors cursor-pointer focus-visible:outline-2 focus-visible:outline-accent"
                                            >
                                                <div className="px-3.5 py-2 border-b border-sidebar-active flex items-center justify-between gap-2">
                                                    <span className="text-xs font-semibold text-ink-on-dark">
                                                        {preview.label}
                                                    </span>
                                                    <span className="text-[11px] text-ink-secondary-on-dark">
                                                        Inspect
                                                    </span>
                                                </div>
                                                <img
                                                    src={preview.src}
                                                    alt={preview.alt}
                                                    width="1280"
                                                    height="800"
                                                    loading="lazy"
                                                    className="w-full h-auto block opacity-95"
                                                />
                                            </button>
                                        );
                                    })}
                                </div>
                            </div>
                        </div>
                    </motion.section>

                    {/* 6. How the Intelligence Works (Honest) */}
                    <motion.section id="intelligence" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="space-y-2 max-w-2xl">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Transparent Analytics
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                How the Intelligence Works
                            </h2>
                            <p className="text-ink-secondary text-sm sm:text-base">
                                Every score displays its exact computation source—never blending deterministic rubrics with unverified predictions.
                            </p>
                        </div>

                        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
                            <Card padding="lg" className="lg:col-span-7 space-y-4">
                                <ul className="space-y-3 text-sm text-ink-secondary leading-relaxed">
                                    <li className="flex items-start gap-2.5">
                                        <Icon name="checkCircle" className="w-4 h-4 text-primary shrink-0 mt-1" />
                                        <span>
                                            <strong className="text-ink-primary">Rule-based analysis &amp; skill assessment:</strong> Evaluates domain match, stack prerequisites, quiz results, and deterministic quality/traceability checks.
                                        </span>
                                    </li>
                                    <li className="flex items-start gap-2.5">
                                        <Icon name="trendingUp" className="w-4 h-4 text-primary shrink-0 mt-1" />
                                        <span>
                                            <strong className="text-ink-primary">Profile-based baseline feasibility:</strong> Derives baseline readiness directly from student skill level, skill gap, team count, and weekly hours.
                                        </span>
                                    </li>
                                    <li className="flex items-start gap-2.5">
                                        <Icon name="info" className="w-4 h-4 text-info-fg shrink-0 mt-1" />
                                        <span>
                                            <strong className="text-ink-primary">Public-data risk research:</strong> Runs separately in FastAPI alongside documented accuracy limits and carries the mandatory label below.
                                        </span>
                                    </li>
                                </ul>
                                <div className="pt-1">
                                    <Badge variant="info" icon="info">
                                        Estimated from public IT-project data. Not a ProjectGuard-verified model.
                                    </Badge>
                                </div>
                            </Card>

                            {!HIDE_ML_TRAINING_STATUS ? (
                                <div className="lg:col-span-5 bg-navy text-ink-on-dark rounded-panel p-6 sm:p-8 border border-sidebar-active shadow-card flex flex-col justify-between space-y-4">
                                    <div className="space-y-3">
                                        <p className="text-xs font-semibold uppercase tracking-wider text-ink-secondary-on-dark">
                                            Honest by Design
                                        </p>
                                        <h3 className="text-2xl font-bold text-ink-on-dark">
                                            Strict Production ML Gate
                                        </h3>
                                        <p className="text-sm sm:text-base text-ink-secondary-on-dark leading-relaxed">
                                            The feasibility ML model trains only once verified real outcomes exist—at least 50 validated student outcomes covering both feasible and not-feasible classes. Until then, ProjectGuard displays &ldquo;training pending&rdquo; with rule-based baseline guidance and never fabricates ML scores.
                                        </p>
                                    </div>
                                    <div className="flex flex-wrap items-center gap-2 pt-2">
                                        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-sidebar-active text-xs font-medium text-ink-on-dark">
                                            <Icon name="lock" className="w-3.5 h-3.5 text-accent" />
                                            50-Outcome Verification Gate
                                        </span>
                                        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-sidebar-active text-xs font-medium text-ink-secondary-on-dark">
                                            Both Outcome Classes Required
                                        </span>
                                    </div>
                                </div>
                            ) : (
                                <Card padding="lg" className="lg:col-span-5 space-y-3 flex flex-col justify-between">
                                    <div className="space-y-3">
                                        <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                            Rule-Based Transparency
                                        </p>
                                        <h3 className="text-2xl font-bold text-ink-primary">
                                            Profile-Anchored Guidance
                                        </h3>
                                        <p className="text-sm sm:text-base text-ink-secondary leading-relaxed">
                                            Every recommendation, effort estimate, and risk check traces directly back to recorded profile metrics, assessed skills, and live workspace evidence without fabricated numbers.
                                        </p>
                                    </div>
                                    <Badge variant="neutral" icon="shield">
                                        Auditable Baseline Computation
                                    </Badge>
                                </Card>
                            )}
                        </div>
                    </motion.section>

                    {/* 7. Students vs. Administrators & Coordinators */}
                    <motion.section id="roles" className="space-y-6 scroll-mt-20" {...revealProps}>
                        <div className="space-y-2 max-w-2xl">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Role-Isolated Workspaces
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                Built for Students and Academic Coordinators
                            </h2>
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                            <Card hover padding="lg" className="space-y-4">
                                <div className="flex items-center gap-3">
                                    <div className="w-10 h-10 rounded-control bg-accent-soft text-primary flex items-center justify-center">
                                        <Icon name="users" className="w-5 h-5" />
                                    </div>
                                    <div>
                                        <h3 className="text-lg font-bold text-ink-primary">Students &amp; Project Teams</h3>
                                        <p className="text-xs text-ink-secondary">Guided execution from selection to viva</p>
                                    </div>
                                </div>
                                <ul className="space-y-2 text-sm text-ink-secondary">
                                    <li>• Complete technical profile and diagnostic skill assessments</li>
                                    <li>• Evaluate recommended project candidates and baseline feasibility</li>
                                    <li>• Validate tech stack fit, generate roadmaps, and manage shared team tasks</li>
                                    <li>• Maintain traceability links, quality checks, viva prep, and readiness PDF</li>
                                </ul>
                            </Card>

                            <Card hover padding="lg" className="space-y-4">
                                <div className="flex items-center gap-3">
                                    <div className="w-10 h-10 rounded-control bg-accent-soft text-primary flex items-center justify-center">
                                        <Icon name="shield" className="w-5 h-5" />
                                    </div>
                                    <div>
                                        <h3 className="text-lg font-bold text-ink-primary">Administrators &amp; Evaluators</h3>
                                        <p className="text-xs text-ink-secondary">Cohort governance and audit oversight</p>
                                    </div>
                                </div>
                                <ul className="space-y-2 text-sm text-ink-secondary">
                                    <li>• Monitor institution-wide risk alerts and overdue project milestones</li>
                                    <li>• Review submitted project outcomes against objective evidence criteria</li>
                                    <li>• Inspect service health, deployment checks, audit logs, and user accounts</li>
                                    <li>• Govern dataset completeness and model readiness metrics securely</li>
                                </ul>
                            </Card>
                        </div>
                    </motion.section>

                    {/* 8. FAQ Accordion */}
                    <motion.section id="faq" className="space-y-5 scroll-mt-20" {...revealProps}>
                        <div className="space-y-1.5">
                            <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">
                                Common Questions
                            </p>
                            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-ink-primary">
                                Frequently Asked Questions
                            </h2>
                        </div>
                        <div className="space-y-2.5">
                            {faqItems.map((item, idx) => {
                                const isOpen = openFaq === idx;
                                return (
                                    <Card key={item.q} padding="none" className="overflow-hidden">
                                        <button
                                            type="button"
                                            onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                                            aria-expanded={isOpen}
                                            className="w-full px-5 py-4 text-left flex items-center justify-between gap-4 min-h-[48px] hover:bg-surface-secondary transition-colors cursor-pointer"
                                        >
                                            <span className="text-sm sm:text-base font-semibold text-ink-primary">
                                                {item.q}
                                            </span>
                                            <Icon
                                                name="chevronDown"
                                                className={`w-4 h-4 text-ink-secondary shrink-0 transition-transform ${
                                                    isOpen ? 'rotate-180' : ''
                                                }`}
                                            />
                                        </button>
                                        {isOpen && (
                                            <div className="px-5 pb-4 pt-1 text-sm text-ink-secondary leading-relaxed border-t border-divider">
                                                {item.a}
                                            </div>
                                        )}
                                    </Card>
                                );
                            })}
                        </div>
                    </motion.section>

                    {/* 9. Tech Stack & Final CTA */}
                    <motion.section className="space-y-6" {...revealProps}>
                        <div className="space-y-3">
                            <h2 className="text-xs font-semibold uppercase tracking-wider text-ink-muted-text">
                                Built With
                            </h2>
                            <ul className="flex flex-wrap gap-3">
                                {TECH_STACK.map((tech) => (
                                    <li
                                        key={tech}
                                        className="px-4 py-2 rounded-control bg-surface border border-border text-sm font-medium text-ink-primary shadow-card"
                                    >
                                        {tech}
                                    </li>
                                ))}
                            </ul>
                        </div>

                        <Card padding="lg" className="bg-surface border-border">
                            <div className="flex flex-col md:flex-row md:items-center justify-between gap-5">
                                <div className="space-y-1">
                                    <h2 className="text-xl sm:text-2xl font-bold text-ink-primary">
                                        Plan With Clarity. Build With Confidence.
                                    </h2>
                                    <p className="text-sm text-ink-secondary">
                                        Create an account to evaluate your skill fit and generate your structured engineering workspace.
                                    </p>
                                </div>
                                <div className="flex flex-wrap items-center gap-3 shrink-0">
                                    <Link to="/register" className={buttonClasses({ variant: 'primary', size: 'md' })}>
                                        Get Started
                                    </Link>
                                    <Link to="/login" className={buttonClasses({ variant: 'outline', size: 'md' })}>
                                        Sign In
                                    </Link>
                                </div>
                            </div>
                        </Card>
                    </motion.section>
                </div>

                {/* 10. Original SVG Branded Footer */}
                <footer className="bg-navy text-ink-on-dark border-t border-sidebar-active">
                    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 lg:py-14 space-y-10">
                        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-8 lg:gap-12 items-start">
                            <div className="sm:col-span-2 lg:col-span-5 space-y-4">
                                <div className="flex items-center gap-3">
                                    <FooterBrandMark className="w-10 h-10 shrink-0" />
                                    <div className="min-w-0">
                                        <p className="text-base font-bold text-ink-on-dark tracking-tight">ProjectGuard</p>
                                        <p className="text-xs font-medium text-ink-secondary-on-dark">
                                            Project Intelligence &amp; Risk Platform
                                        </p>
                                    </div>
                                </div>
                                <p className="text-sm text-ink-secondary-on-dark leading-relaxed max-w-md">
                                    {FOOTER_DESCRIPTION}
                                </p>
                            </div>

                            <div className="lg:col-span-4 space-y-3">
                                <p className="text-xs font-semibold uppercase tracking-wider text-ink-secondary-on-dark">
                                    Navigation
                                </p>
                                <ul className="grid grid-cols-2 gap-x-6 gap-y-1.5 text-sm">
                                    {FOOTER_LINKS.map((lnk) => (
                                        <li key={lnk.href}>
                                            <a
                                                href={lnk.href}
                                                className="inline-flex items-center min-h-[44px] min-w-[44px] px-1.5 lg:min-h-[36px] text-ink-secondary-on-dark hover:text-ink-on-dark transition-colors rounded-control focus-visible:outline-2 focus-visible:outline-accent"
                                            >
                                                {lnk.label}
                                            </a>
                                        </li>
                                    ))}
                                </ul>
                            </div>

                            <div className="lg:col-span-3 space-y-3">
                                <p className="text-xs font-semibold uppercase tracking-wider text-ink-secondary-on-dark">
                                    Workspace Access
                                </p>
                                <div className="flex flex-col gap-1.5">
                                    <Link
                                        to="/register"
                                        className="inline-flex items-center min-h-[44px] lg:min-h-[36px] px-1.5 text-sm font-semibold text-ink-on-dark hover:underline rounded-control w-fit focus-visible:outline-2 focus-visible:outline-accent"
                                    >
                                        Get Started
                                    </Link>
                                    <Link
                                        to="/login"
                                        className="inline-flex items-center min-h-[44px] lg:min-h-[36px] px-1.5 text-sm font-medium text-ink-secondary-on-dark hover:text-ink-on-dark transition-colors rounded-control w-fit focus-visible:outline-2 focus-visible:outline-accent"
                                    >
                                        Sign In
                                    </Link>
                                </div>
                            </div>
                        </div>

                        <div className="pt-6 border-t border-sidebar-active flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 text-xs text-ink-secondary-on-dark">
                            <p>{FOOTER_DESCRIPTION}</p>
                            <p>© 2026 ProjectGuard. All rights reserved.</p>
                        </div>
                    </div>
                </footer>
            </div>
        </MotionConfig>
    );
};

export default Landing;
