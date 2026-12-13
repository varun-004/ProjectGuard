import React, { useContext } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';

const PLAN_TAB_LABELS = {
    tech: 'Tech Stack Validation',
    'skill-gap': 'Skill Gap Analysis',
    effort: 'Effort Estimation',
    roadmap: 'Project Roadmap',
    learning: 'Learning Assistant',
};

const FINISH_TAB_LABELS = {
    traceability: 'Traceability Matrix',
    quality: 'Quality Checks',
    evaluation: 'Quality Score',
    defense: 'Viva Prep & Defense',
    readiness: 'Readiness Report',
};

const PREDICT_TAB_LABELS = {
    profile: 'Project Feasibility',
    simulator: 'What-if Simulator',
    submit_outcome: 'Outcome Submission',
    my_submissions: 'My Submissions',
};

export default function Breadcrumbs() {
    const { user } = useContext(AuthContext);
    const location = useLocation();
    const [searchParams] = useSearchParams();

    if (!user) return null;
    const { pathname } = location;
    if (['/', '/login', '/register', '/oauth2/redirect'].includes(pathname)) {
        return null;
    }

    const isAdmin = user.role === 'ADMIN' || user.role === 'ROLE_ADMIN';
    const rootCrumb = {
        label: isAdmin ? 'Admin Dashboard' : 'Dashboard',
        to: isAdmin ? '/admin' : '/dashboard',
    };

    const crumbs = [rootCrumb];

    if (pathname === '/dashboard') {
        return null; // Already at home
    } else if (pathname === '/profile') {
        crumbs.push({ label: 'Get Started' }, { label: 'Student Profile' });
    } else if (pathname === '/assessments') {
        crumbs.push({ label: 'Get Started' }, { label: 'Skill Assessment' });
    } else if (pathname === '/recommendations') {
        crumbs.push({ label: 'Projects' }, { label: 'Personalized Recommendations' });
    } else if (pathname.startsWith('/predict')) {
        const tab = searchParams.get('tab') || 'profile';
        crumbs.push({ label: 'Projects' }, { label: 'Feasibility', to: '/predict' });
        if (PREDICT_TAB_LABELS[tab]) crumbs.push({ label: PREDICT_TAB_LABELS[tab] });
    } else if (pathname.startsWith('/plan') || pathname.startsWith('/roadmap') || pathname.startsWith('/projects/') || pathname === '/learning') {
        const tab = searchParams.get('tab') || (pathname === '/learning' ? 'learning' : (pathname.startsWith('/roadmap') || pathname.startsWith('/projects/') ? 'roadmap' : 'tech'));
        crumbs.push({ label: 'Plan', to: '/plan' });
        crumbs.push({ label: PLAN_TAB_LABELS[tab] || 'Planning Workspace' });
    } else if (pathname.startsWith('/workspace')) {
        crumbs.push({ label: 'Build', to: '/workspace' }, { label: 'Active Project Workspace' });
    } else if (pathname.startsWith('/risks')) {
        crumbs.push({ label: 'Build', to: '/workspace' }, { label: 'Execution, Effort & Risks' });
    } else if (pathname === '/teams') {
        crumbs.push({ label: 'Build', to: '/workspace' }, { label: 'Team Collaboration' });
    } else if (pathname === '/changes') {
        crumbs.push({ label: 'Build', to: '/workspace' }, { label: 'Change & Impact' });
    } else if (pathname.startsWith('/finish') || ['/traceability', '/quality', '/readiness'].includes(pathname)) {
        const fallback = pathname === '/quality' ? 'quality' : pathname === '/readiness' ? 'readiness' : 'traceability';
        const tab = searchParams.get('tab') || fallback;
        crumbs.push({ label: 'Finish', to: '/finish' });
        crumbs.push({ label: FINISH_TAB_LABELS[tab] || 'Finish Workspace' });
    } else if (pathname === '/admin') {
        return null;
    } else if (pathname === '/admin/risks') {
        crumbs.push({ label: 'Admin Risk Center' });
    } else if (pathname === '/admin/ml-dataset' || pathname === '/ml-dataset') {
        crumbs.push({ label: 'ML Dataset' });
    } else if (pathname === '/admin/ml-model' || pathname === '/ml-model') {
        crumbs.push({ label: 'ML Models' });
    } else if (pathname === '/admin/platform') {
        crumbs.push({ label: 'Platform Admin' });
    }

    if (crumbs.length <= 1) return null;

    return (
        <nav aria-label="Breadcrumb" className="mb-4 print:hidden">
            <ol className="flex flex-wrap items-center gap-1.5 text-xs text-gray-500">
                {crumbs.map((c, idx) => {
                    const isLast = idx === crumbs.length - 1;
                    return (
                        <li key={`${c.label}-${idx}`} className="flex items-center gap-1.5">
                            {idx > 0 && <span className="text-gray-300" aria-hidden="true">/</span>}
                            {isLast || !c.to ? (
                                <span
                                    aria-current={isLast ? 'page' : undefined}
                                    className={isLast ? 'font-semibold text-gray-800' : 'text-gray-500'}
                                >
                                    {c.label}
                                </span>
                            ) : (
                                <Link to={c.to} className="hover:text-indigo-600 transition-colors">
                                    {c.label}
                                </Link>
                            )}
                        </li>
                    );
                })}
            </ol>
        </nav>
    );
}
