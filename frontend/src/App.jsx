import React, { Suspense, lazy, useContext, useEffect, useState } from 'react';
import { BrowserRouter as Router, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { AuthContext, AuthProvider } from './context/AuthContext';
import { ActiveProjectProvider } from './context/ActiveProjectContext';
import Navbar from './components/Navbar';
import ProtectedRoute from './components/ProtectedRoute';
import Breadcrumbs from './components/Breadcrumbs';
import ErrorBoundary from './components/ErrorBoundary';
import { Icon, SkeletonCard, ToastProvider } from './components/ui';

const Landing = lazy(() => import('./pages/Landing'));
const Login = lazy(() => import('./pages/Login'));
const Register = lazy(() => import('./pages/Register'));
const OAuth2RedirectHandler = lazy(() => import('./pages/OAuth2RedirectHandler'));
const NotFound = lazy(() => import('./pages/NotFound'));

const Dashboard = lazy(() => import('./pages/Dashboard'));
const StudentProfile = lazy(() => import('./pages/StudentProfile'));
const Assessments = lazy(() => import('./pages/Assessments'));
const ProjectRecommendations = lazy(() => import('./pages/ProjectRecommendations'));
const ProjectFeasibilityPredictor = lazy(() => import('./pages/ProjectFeasibilityPredictor'));
const PlanWorkspace = lazy(() => import('./pages/PlanWorkspace'));
const ActiveProjectWorkspace = lazy(() => import('./pages/ActiveProjectWorkspace'));
const ProjectRiskDashboard = lazy(() => import('./pages/ProjectRiskDashboard'));
const TeamCollaboration = lazy(() => import('./pages/TeamCollaboration'));
const ChangeImpactAnalysis = lazy(() => import('./pages/ChangeImpactAnalysis'));
const FinishWorkspace = lazy(() => import('./pages/FinishWorkspace'));

const AdminDashboard = lazy(() => import('./pages/AdminDashboard'));
const AdminRiskOverview = lazy(() => import('./pages/AdminRiskOverview'));
const MlDatasetManagement = lazy(() => import('./pages/MlDatasetManagement'));
const MlModelManagement = lazy(() => import('./pages/MlModelManagement'));
const PlatformAdmin = lazy(() => import('./pages/PlatformAdmin'));

const PUBLIC_SHELL_PATHS = new Set(['/', '/login', '/register', '/oauth2/redirect']);

const ROUTE_META = [
    {
        match: (p) => p === '/',
        title: 'ProjectGuard — Enterprise Project Intelligence & Risk Management Platform',
        description:
            'Plan, validate feasibility, track engineering risk, verify requirements traceability, and prepare technical defense with ProjectGuard.',
    },
    { match: (p) => p === '/login', title: 'Sign in · ProjectGuard', description: 'Sign in to your ProjectGuard workspace.' },
    { match: (p) => p === '/register', title: 'Create account · ProjectGuard', description: 'Register an account to access ProjectGuard.' },
    { match: (p) => p === '/dashboard', title: 'Workspace Dashboard · ProjectGuard', description: 'Overview of project stage progress, feasibility, risks, and next actions.' },
    { match: (p) => p === '/profile', title: 'Profile & Skills · ProjectGuard', description: 'Manage academic profile, technical skills, and capacity settings.' },
    { match: (p) => p === '/assessments', title: 'Skill Assessments · ProjectGuard', description: 'Evaluate engineering proficiency and review historical assessment results.' },
    { match: (p) => p === '/recommendations', title: 'Project Recommendations · ProjectGuard', description: 'Compare ranked project candidates, match fit, and AI-assisted proposals.' },
    { match: (p) => p.startsWith('/predict'), title: 'Feasibility & Outcomes · ProjectGuard', description: 'Evaluate baseline project feasibility, public-data risk estimate, and outcomes.' },
    {
        match: (p) => p.startsWith('/plan') || p.startsWith('/roadmap') || p.startsWith('/projects/'),
        title: 'Planning Workspace · ProjectGuard',
        description: 'Validate technology stack, resolve skill gaps, estimate effort, and build execution roadmaps.',
    },
    { match: (p) => p.startsWith('/workspace'), title: 'Active Project Workspace · ProjectGuard', description: 'Monitor milestone progress, logged effort, risk posture, and pending actions.' },
    { match: (p) => p.startsWith('/risks'), title: 'Execution & Risk Control · ProjectGuard', description: 'Track multi-dimensional project risk telemetry, early warnings, and tasks.' },
    { match: (p) => p === '/teams', title: 'Team Collaboration · ProjectGuard', description: 'Coordinate shared milestones, tasks, and engineering team roles.' },
    { match: (p) => p === '/changes', title: 'Change & Impact Analysis · ProjectGuard', description: 'Review scope modifications, impact severity, and revision approvals.' },
    { match: (p) => p.startsWith('/finish'), title: 'Verification & Readiness · ProjectGuard', description: 'Audit requirements traceability, quality checks, viva readiness, and final report.' },
    { match: (p) => p === '/admin', title: 'Admin Console · ProjectGuard', description: 'Administrative oversight for platform health, catalog management, and governance.' },
    { match: (p) => p === '/admin/risks', title: 'Risk Center · ProjectGuard Admin', description: 'Organization-wide engineering risk monitoring and intervention tracking.' },
    { match: (p) => p.includes('ml-dataset'), title: 'ML Dataset Operations · ProjectGuard Admin', description: 'Inspect verified outcome datasets and training gate readiness.' },
    { match: (p) => p.includes('ml-model'), title: 'ML Model Governance · ProjectGuard Admin', description: 'Inspect feasibility model registry, activation status, and validation metrics.' },
    { match: (p) => p === '/admin/platform', title: 'Platform Operations · ProjectGuard Admin', description: 'Monitor service health, provider configuration, and audit events.' },
];

function RouteMetaUpdater() {
    const location = useLocation();
    useEffect(() => {
        const matched = ROUTE_META.find((entry) => entry.match(location.pathname));
        document.title = matched?.title || 'ProjectGuard';
        const descEl = document.querySelector('meta[name="description"]');
        if (descEl && matched?.description) {
            descEl.setAttribute('content', matched.description);
        }
    }, [location.pathname]);
    return null;
}

function PageFallback() {
    return (
        <div className="space-y-4 py-2" aria-label="Loading workspace view">
            <SkeletonCard lines={3} />
            <SkeletonCard lines={4} />
        </div>
    );
}

function AppShell() {
    const { user, isLoading } = useContext(AuthContext);
    const location = useLocation();
    const [sidebarCollapsed, setSidebarCollapsed] = useState(false);

    const isPublicRoute = PUBLIC_SHELL_PATHS.has(location.pathname);
    const showSidebarShell = Boolean(user) && !isLoading && !isPublicRoute;
    const isAdmin = user?.role === 'ADMIN' || user?.role === 'ROLE_ADMIN';
    const isFullBleedPublic = location.pathname === '/' && !user;

    return (
        <div
            className={`min-h-screen flex flex-col bg-surface-muted text-ink-primary ${
                showSidebarShell ? 'lg:flex-row' : ''
            }`}
        >
            <a
                href="#main-content"
                className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-50 focus:px-4 focus:py-2 focus:rounded-control focus:bg-primary focus:text-ink-on-dark focus:text-sm focus:font-semibold focus:shadow-elevated"
            >
                Skip to main content
            </a>

            <Navbar
                sidebarCollapsed={sidebarCollapsed}
                onToggleCollapse={() => setSidebarCollapsed((prev) => !prev)}
            />

            <div className="flex-1 min-w-0 flex flex-col">
                {showSidebarShell && (
                    <header className="hidden lg:flex sticky top-0 z-30 h-14 bg-surface/95 backdrop-blur-xs border-b border-border px-6 items-center justify-between gap-4 print:hidden">
                        <div className="flex items-center gap-3 min-w-0">
                            <Breadcrumbs />
                            {(location.pathname === '/dashboard' || location.pathname === '/admin') && (
                                <span className="text-sm font-semibold text-ink-primary truncate">
                                    {isAdmin ? 'Admin Console' : 'Workspace Overview'}
                                </span>
                            )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0 text-xs font-medium text-ink-secondary">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-surface-secondary border border-border text-ink-secondary">
                                <Icon name={isAdmin ? 'lock' : 'shield'} className="w-3.5 h-3.5 text-primary" />
                                <span>{isAdmin ? 'Admin Environment' : 'Enterprise Workspace'}</span>
                            </span>
                        </div>
                    </header>
                )}

                <main
                    id="main-content"
                    className={
                        isFullBleedPublic
                            ? 'flex-1 w-full min-w-0'
                            : 'flex-1 w-full max-w-7xl min-w-0 mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8'
                    }
                >
                    {showSidebarShell && <Breadcrumbs className="mb-4 lg:hidden" />}
                    <Suspense fallback={<PageFallback />}>
                        <Routes>
                            {/* Public Routes */}
                            <Route path="/" element={<Landing />} />
                            <Route path="/login" element={<Login />} />
                            <Route path="/register" element={<Register />} />
                            <Route path="/oauth2/redirect" element={<OAuth2RedirectHandler />} />

                            {/* Shared Authenticated Routes */}
                            <Route element={<ProtectedRoute />}>
                                <Route path="/dashboard" element={<Dashboard />} />
                                <Route path="/predict" element={<ProjectFeasibilityPredictor />} />
                                <Route path="/risks" element={<ProjectRiskDashboard />} />
                                <Route path="/risks/:projectId" element={<ProjectRiskDashboard />} />
                                <Route path="/plan" element={<PlanWorkspace />} />
                                <Route path="/plan/:projectId" element={<PlanWorkspace />} />
                                <Route path="/roadmap" element={<PlanWorkspace defaultTab="roadmap" />} />
                                <Route path="/roadmap/:projectId" element={<PlanWorkspace defaultTab="roadmap" />} />
                                <Route path="/projects/:projectId/roadmap" element={<PlanWorkspace defaultTab="roadmap" />} />
                                <Route path="/teams" element={<TeamCollaboration />} />
                            </Route>

                            {/* Student-Only Routes (redirect admins cleanly to /admin) */}
                            <Route element={<ProtectedRoute allowedRoles={['STUDENT', 'ROLE_STUDENT']} redirectTo="/admin" />}>
                                <Route path="/profile" element={<StudentProfile />} />
                                <Route path="/assessments" element={<Assessments />} />
                                <Route path="/recommendations" element={<ProjectRecommendations />} />
                                <Route path="/learning" element={<Navigate to="/plan?tab=learning" replace />} />
                                <Route path="/workspace" element={<ActiveProjectWorkspace />} />
                                <Route path="/workspace/:projectId" element={<ActiveProjectWorkspace />} />
                                <Route path="/changes" element={<ChangeImpactAnalysis />} />
                                <Route path="/finish" element={<FinishWorkspace />} />
                                <Route path="/finish/:projectId" element={<FinishWorkspace />} />
                                <Route path="/traceability" element={<Navigate to="/finish?tab=traceability" replace />} />
                                <Route path="/quality" element={<Navigate to="/finish?tab=quality" replace />} />
                                <Route path="/readiness" element={<Navigate to="/finish?tab=readiness" replace />} />
                            </Route>

                            {/* Admin-Only Routes */}
                            <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'ROLE_ADMIN']} redirectTo="/dashboard" />}>
                                <Route path="/admin" element={<AdminDashboard />} />
                                <Route path="/admin/ml-dataset" element={<MlDatasetManagement />} />
                                <Route path="/ml-dataset" element={<MlDatasetManagement />} />
                                <Route path="/admin/ml-model" element={<MlModelManagement />} />
                                <Route path="/ml-model" element={<MlModelManagement />} />
                                <Route path="/admin/risks" element={<AdminRiskOverview />} />
                                <Route path="/admin/platform" element={<PlatformAdmin />} />
                            </Route>

                            {/* 404 Not Found */}
                            <Route path="*" element={<NotFound />} />
                        </Routes>
                    </Suspense>
                </main>
            </div>
        </div>
    );
}

function App() {
    return (
        <AuthProvider>
            <ActiveProjectProvider>
                <ToastProvider>
                    <Router>
                        <ErrorBoundary>
                            <RouteMetaUpdater />
                            <AppShell />
                        </ErrorBoundary>
                    </Router>
                </ToastProvider>
            </ActiveProjectProvider>
        </AuthProvider>
    );
}

export default App;
