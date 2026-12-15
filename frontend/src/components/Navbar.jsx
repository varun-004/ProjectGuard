import React, { useContext, useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { Drawer, Icon, Logo, buttonClasses } from './ui';

const PUBLIC_SHELL_PATHS = new Set(['/', '/login', '/register', '/oauth2/redirect']);

const STUDENT_STAGES = [
    {
        key: 'get-started',
        label: 'Get Started',
        icon: 'compass',
        matchPaths: ['/profile', '/assessments'],
        items: [
            { to: '/profile', label: 'Student Profile', icon: 'user' },
            { to: '/assessments', label: 'Skill Assessment', icon: 'clipboardCheck' },
        ],
    },
    {
        key: 'projects',
        label: 'Projects',
        icon: 'sparkles',
        matchPaths: ['/recommendations', '/predict'],
        items: [
            { to: '/recommendations', label: 'Personalized Recommendations', icon: 'sparkles' },
            { to: '/predict', label: 'Feasibility & Outcomes', icon: 'trendingUp' },
        ],
    },
    {
        key: 'plan',
        label: 'Plan',
        icon: 'map',
        matchPaths: ['/plan', '/roadmap', '/projects', '/learning'],
        items: [
            { to: '/plan?tab=tech', label: 'Tech Stack Validation', icon: 'wrench' },
            { to: '/plan?tab=skill-gap', label: 'Skill Gap Analysis', icon: 'target' },
            { to: '/plan?tab=effort', label: 'Effort Estimation', icon: 'clock' },
            { to: '/plan?tab=roadmap', label: 'Project Roadmap', icon: 'map' },
            { to: '/plan?tab=learning', label: 'Learning Assistant', icon: 'bookOpen' },
        ],
    },
    {
        key: 'build',
        label: 'Build',
        icon: 'layers',
        matchPaths: ['/workspace', '/risks', '/teams', '/changes'],
        items: [
            { to: '/workspace', label: 'Active Project Workspace', icon: 'folderKanban' },
            { to: '/risks', label: 'Execution, Effort & Risks', icon: 'shield' },
            { to: '/teams', label: 'Team Collaboration', icon: 'users' },
            { to: '/changes', label: 'Change & Impact', icon: 'refresh' },
        ],
    },
    {
        key: 'finish',
        label: 'Finish',
        icon: 'flag',
        matchPaths: ['/finish', '/traceability', '/quality', '/readiness'],
        items: [
            { to: '/finish?tab=traceability', label: 'Traceability Matrix', icon: 'link' },
            { to: '/finish?tab=quality', label: 'Quality Checks', icon: 'checkCircle' },
            { to: '/finish?tab=evaluation', label: 'Quality Score', icon: 'scale' },
            { to: '/finish?tab=defense', label: 'Viva Prep & Defense', icon: 'graduationCap' },
            { to: '/finish?tab=readiness', label: 'Readiness Report', icon: 'fileCheck' },
        ],
    },
];

const ADMIN_LINKS = [
    { to: '/dashboard', label: 'Dashboard', icon: 'dashboard' },
    { to: '/admin', label: 'Admin', icon: 'lock' },
    { to: '/admin/risks', label: 'Risk Center', icon: 'shield' },
    { to: '/admin/ml-dataset', label: 'ML Dataset', icon: 'database' },
    { to: '/admin/ml-model', label: 'ML Models', icon: 'cpu' },
    { to: '/admin/platform', label: 'Platform', icon: 'server' },
];

const LANDING_ANCHORS = [
    { href: '#problem', label: 'Overview' },
    { href: '#journey', label: 'Workflow' },
    { href: '#features', label: 'Modules' },
    { href: '#showcase', label: 'Showcase' },
    { href: '#intelligence', label: 'Intelligence' },
    { href: '#faq', label: 'FAQ' },
];

const Navbar = ({ sidebarCollapsed = false, onToggleCollapse }) => {
    const { user, isLoading, logout } = useContext(AuthContext);
    const navigate = useNavigate();
    const location = useLocation();
    const isLanding = location.pathname === '/';
    const isPublicRoute = PUBLIC_SHELL_PATHS.has(location.pathname);

    const [isMenuOpen, setIsMenuOpen] = useState(false);
    const [openGroup, setOpenGroup] = useState(null);
    const [expandedGroups, setExpandedGroups] = useState({
        'get-started': true,
        projects: true,
        plan: true,
        build: true,
        finish: true,
    });

    const navRef = useRef(null);
    const triggerRefs = useRef({});
    const menuContainerRefs = useRef({});
    const mobileTriggerRef = useRef(null);

    const handleLogout = () => {
        setOpenGroup(null);
        setIsMenuOpen(false);
        logout();
        navigate('/login');
    };

    const isActive = (path) => {
        const [pathnameOnly, searchOnly] = path.split('?');
        if (searchOnly) {
            return location.pathname === pathnameOnly && location.search === `?${searchOnly}`;
        }
        if (pathnameOnly === '/admin') {
            return location.pathname === '/admin';
        }
        return location.pathname === pathnameOnly || location.pathname.startsWith(pathnameOnly + '/');
    };

    const isGroupActive = (stage) => {
        if (stage.matchPaths?.some((p) => location.pathname === p || location.pathname.startsWith(p + '/'))) {
            return true;
        }
        return stage.items?.some((item) => isActive(item.to));
    };

    const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';
    const homePath = user ? (isAdmin ? '/admin' : '/dashboard') : '/';

    useEffect(() => {
        setOpenGroup(null);
        setIsMenuOpen(false);
    }, [location.pathname, location.search]);

    useEffect(() => {
        const handleOutside = (event) => {
            if (navRef.current && !navRef.current.contains(event.target)) {
                setOpenGroup(null);
            }
        };
        const handleEscape = (event) => {
            if (event.key === 'Escape') {
                const current = openGroup;
                const drawerWasOpen = isMenuOpen;
                setOpenGroup(null);
                setIsMenuOpen(false);
                if (current && triggerRefs.current[current]) {
                    triggerRefs.current[current].focus();
                } else if (drawerWasOpen && mobileTriggerRef.current) {
                    mobileTriggerRef.current.focus();
                }
            }
        };
        document.addEventListener('mousedown', handleOutside);
        document.addEventListener('keydown', handleEscape);
        return () => {
            document.removeEventListener('mousedown', handleOutside);
            document.removeEventListener('keydown', handleEscape);
        };
    }, [openGroup, isMenuOpen]);

    const focusMenuItem = (groupKey, index) => {
        requestAnimationFrame(() => {
            const container = menuContainerRefs.current[groupKey];
            if (!container) return;
            const items = container.querySelectorAll('[role="menuitem"]');
            if (!items.length) return;
            const targetIdx = index < 0 ? items.length - 1 : index % items.length;
            items[targetIdx]?.focus();
        });
    };

    const toggleGroup = (stageKey) => {
        if (sidebarCollapsed) {
            setOpenGroup((prev) => (prev === stageKey ? null : stageKey));
        } else {
            setExpandedGroups((prev) => ({ ...prev, [stageKey]: !prev[stageKey] }));
            setOpenGroup((prev) => (prev === stageKey ? null : stageKey));
        }
    };

    const handleTriggerKeyDown = (e, stageKey) => {
        const isOpen = sidebarCollapsed ? openGroup === stageKey : expandedGroups[stageKey];
        if (e.key === 'ArrowDown') {
            e.preventDefault();
            if (sidebarCollapsed) setOpenGroup(stageKey);
            else setExpandedGroups((prev) => ({ ...prev, [stageKey]: true }));
            focusMenuItem(stageKey, 0);
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            if (sidebarCollapsed) setOpenGroup(stageKey);
            else setExpandedGroups((prev) => ({ ...prev, [stageKey]: true }));
            focusMenuItem(stageKey, -1);
        } else if ((e.key === 'Enter' || e.key === ' ') && !isOpen) {
            e.preventDefault();
            if (sidebarCollapsed) setOpenGroup(stageKey);
            else setExpandedGroups((prev) => ({ ...prev, [stageKey]: true }));
            focusMenuItem(stageKey, 0);
        }
    };

    const handleMenuKeyDown = (e, stageKey) => {
        const container = menuContainerRefs.current[groupKeyOrStage(stageKey)];
        if (!container) return;
        const items = Array.from(container.querySelectorAll('[role="menuitem"]'));
        const currentIdx = items.indexOf(document.activeElement);

        if (e.key === 'ArrowDown') {
            e.preventDefault();
            items[(currentIdx + 1) % items.length]?.focus();
        } else if (e.key === 'ArrowUp') {
            e.preventDefault();
            items[(currentIdx - 1 + items.length) % items.length]?.focus();
        } else if (e.key === 'Home') {
            e.preventDefault();
            items[0]?.focus();
        } else if (e.key === 'End') {
            e.preventDefault();
            items[items.length - 1]?.focus();
        } else if (e.key === 'Tab') {
            setOpenGroup(null);
        }
    };

    const groupKeyOrStage = (key) => key;

    // 1. Public & Auth Top Navbar
    if (isLoading || !user || isPublicRoute) {
        return (
            <nav
                ref={navRef}
                aria-label="Primary navigation"
                className="sticky top-0 z-40 bg-surface/95 backdrop-blur-sm border-b border-border shadow-card print:hidden"
            >
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                    <div className="flex items-center justify-between gap-4 h-16">
                        <Link
                            to={homePath}
                            className="inline-flex items-center min-h-[44px] rounded-control px-1 py-1"
                        >
                            <Logo theme="light" />
                        </Link>

                        {isLanding && !user && (
                            <div className="hidden lg:flex items-center gap-4 xl:gap-6">
                                {LANDING_ANCHORS.map((anchor) => (
                                    <a
                                        key={anchor.href}
                                        href={anchor.href}
                                        className="text-sm font-medium text-ink-secondary hover:text-primary transition-colors py-2 whitespace-nowrap"
                                    >
                                        {anchor.label}
                                    </a>
                                ))}
                            </div>
                        )}

                        <div className="hidden lg:flex lg:items-center lg:gap-2.5">
                            {isLoading ? null : user ? (
                                <Link to={homePath} className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                                    Open Workspace
                                </Link>
                            ) : (
                                <>
                                    <Link to="/login" className={buttonClasses({ variant: 'ghost', size: 'sm' })}>
                                        Sign In
                                    </Link>
                                    <Link to="/register" className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                                        Get Started
                                    </Link>
                                </>
                            )}
                        </div>

                        <div className="flex items-center lg:hidden">
                            <button
                                ref={mobileTriggerRef}
                                type="button"
                                onClick={() => setIsMenuOpen((prev) => !prev)}
                                className="inline-flex items-center justify-center min-w-[44px] min-h-[44px] rounded-control text-ink-secondary hover:text-ink-primary hover:bg-surface-secondary transition-colors cursor-pointer"
                                aria-label="Toggle navigation menu"
                                aria-controls="mobile-slide-over-menu"
                                aria-expanded={isMenuOpen}
                            >
                                <Icon name={isMenuOpen ? 'x' : 'menu'} className="w-5 h-5" />
                            </button>
                        </div>
                    </div>
                </div>

                <Drawer
                    id="mobile-slide-over-menu"
                    open={isMenuOpen}
                    onClose={() => setIsMenuOpen(false)}
                    title="ProjectGuard"
                    ariaLabel="Navigation menu"
                    tone="light"
                    side="right"
                >
                    <div className="flex flex-col gap-3">
                        {isLanding && !user && (
                            <div className="space-y-1 pb-3 border-b border-divider">
                                {LANDING_ANCHORS.map((anchor) => (
                                    <a
                                        key={anchor.href}
                                        href={anchor.href}
                                        onClick={() => setIsMenuOpen(false)}
                                        className="flex items-center min-h-[44px] px-3 py-2 rounded-control text-sm font-medium text-ink-secondary hover:text-primary hover:bg-accent-soft transition-colors"
                                    >
                                        {anchor.label}
                                    </a>
                                ))}
                            </div>
                        )}
                        {user ? (
                            <Link
                                to={homePath}
                                onClick={() => setIsMenuOpen(false)}
                                className={buttonClasses({ variant: 'primary', size: 'md', className: 'w-full' })}
                            >
                                Open Workspace
                            </Link>
                        ) : (
                            <div className="flex flex-col gap-2.5 pt-1">
                                <Link
                                    to="/login"
                                    onClick={() => setIsMenuOpen(false)}
                                    className={buttonClasses({ variant: 'outline', size: 'md', className: 'w-full' })}
                                >
                                    Sign In
                                </Link>
                                <Link
                                    to="/register"
                                    onClick={() => setIsMenuOpen(false)}
                                    className={buttonClasses({ variant: 'primary', size: 'md', className: 'w-full' })}
                                >
                                    Get Started
                                </Link>
                            </div>
                        )}
                    </div>
                </Drawer>
            </nav>
        );
    }

    // 2. Authenticated Enterprise Dark Navy Sidebar + Mobile Top Bar / Drawer
    return (
        <>
            {/* Mobile & Tablet (<1024px) Sticky Top Header */}
            <header className="lg:hidden sticky top-0 z-40 bg-sidebar text-ink-on-dark border-b border-sidebar-active px-4 h-14 flex items-center justify-between gap-2 print:hidden">
                <Link
                    to={homePath}
                    className="inline-flex items-center min-h-[44px] rounded-control px-1"
                >
                    <Logo theme="dark" />
                </Link>
                <button
                    ref={mobileTriggerRef}
                    type="button"
                    onClick={() => setIsMenuOpen((prev) => !prev)}
                    className="inline-flex items-center justify-center min-w-[44px] min-h-[44px] rounded-control text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover transition-colors cursor-pointer"
                    aria-label="Toggle navigation menu"
                    aria-controls="mobile-slide-over-menu"
                    aria-expanded={isMenuOpen}
                >
                    <Icon name={isMenuOpen ? 'x' : 'menu'} className="w-5 h-5" />
                </button>
            </header>

            {/* Desktop Collapsible Navy Sidebar (1024px+) */}
            <aside
                ref={navRef}
                className={`hidden lg:flex lg:flex-col shrink-0 bg-sidebar text-ink-on-dark border-r border-sidebar-active sticky top-0 h-dvh select-none print:hidden transition-[width] duration-150 z-40 ${
                    sidebarCollapsed ? 'w-[72px]' : 'w-[248px]'
                }`}
            >
                <div
                    className={`h-14 border-b border-sidebar-hover flex items-center shrink-0 ${
                        sidebarCollapsed ? 'justify-center px-2' : 'justify-between px-3.5'
                    }`}
                >
                    <Link
                        to={homePath}
                        className="inline-flex items-center min-w-0 rounded-control p-1 focus-visible:outline-2 focus-visible:outline-accent"
                        title="ProjectGuard"
                    >
                        <Logo collapsed={sidebarCollapsed} theme="dark" />
                    </Link>
                    {!sidebarCollapsed && typeof onToggleCollapse === 'function' && (
                        <button
                            type="button"
                            onClick={onToggleCollapse}
                            aria-label="Collapse sidebar"
                            title="Collapse sidebar"
                            className="inline-flex items-center justify-center w-8 h-8 rounded-control text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover transition-colors cursor-pointer shrink-0"
                        >
                            <Icon name="panelLeft" className="w-4 h-4" />
                        </button>
                    )}
                </div>

                {sidebarCollapsed && typeof onToggleCollapse === 'function' && (
                    <div className="px-2 pt-2 flex justify-center">
                        <button
                            type="button"
                            onClick={onToggleCollapse}
                            aria-label="Expand sidebar"
                            title="Expand sidebar"
                            className="inline-flex items-center justify-center w-10 h-9 rounded-control text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover transition-colors cursor-pointer"
                        >
                            <Icon name="panelLeft" className="w-4 h-4" />
                        </button>
                    </div>
                )}

                <nav
                    aria-label="Primary navigation"
                    className="flex-1 overflow-y-auto overflow-x-visible px-2.5 py-3 space-y-2"
                >
                    {isAdmin ? (
                        <div className="space-y-1">
                            {ADMIN_LINKS.map(({ to, label, icon }) => {
                                const active = isActive(to);
                                return (
                                    <Link
                                        key={to}
                                        to={to}
                                        aria-current={active ? 'page' : undefined}
                                        title={sidebarCollapsed ? label : undefined}
                                        className={`relative flex items-center gap-2.5 min-h-[38px] px-2.5 py-2 rounded-control text-[13px] font-medium transition-colors ${
                                            sidebarCollapsed ? 'justify-center' : ''
                                        } ${
                                            active
                                                ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                                : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                        }`}
                                    >
                                        {active && !sidebarCollapsed && (
                                            <span className="absolute left-0 top-1.5 bottom-1.5 w-[3px] rounded-r-full bg-accent" aria-hidden="true" />
                                        )}
                                        <Icon name={icon} className="w-4 h-4 shrink-0" />
                                        {!sidebarCollapsed && <span className="truncate">{label}</span>}
                                    </Link>
                                );
                            })}
                        </div>
                    ) : (
                        <>
                            <Link
                                to="/dashboard"
                                aria-current={isActive('/dashboard') ? 'page' : undefined}
                                title={sidebarCollapsed ? 'Dashboard' : undefined}
                                className={`relative flex items-center gap-2.5 min-h-[38px] px-2.5 py-2 rounded-control text-[13px] font-medium transition-colors ${
                                    sidebarCollapsed ? 'justify-center' : ''
                                } ${
                                    isActive('/dashboard')
                                        ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                        : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                }`}
                            >
                                {isActive('/dashboard') && !sidebarCollapsed && (
                                    <span className="absolute left-0 top-1.5 bottom-1.5 w-[3px] rounded-r-full bg-accent" aria-hidden="true" />
                                )}
                                <Icon name="dashboard" className="w-4 h-4 shrink-0" />
                                {!sidebarCollapsed && <span className="truncate">Dashboard</span>}
                            </Link>

                            {STUDENT_STAGES.map((stage) => {
                                const groupActive = isGroupActive(stage);
                                const isExpanded = sidebarCollapsed
                                    ? openGroup === stage.key
                                    : Boolean(expandedGroups[stage.key]);

                                return (
                                    <div key={stage.key} className="relative pt-1">
                                        <button
                                            ref={(el) => {
                                                triggerRefs.current[stage.key] = el;
                                            }}
                                            type="button"
                                            onClick={() => toggleGroup(stage.key)}
                                            onKeyDown={(e) => handleTriggerKeyDown(e, stage.key)}
                                            aria-expanded={isExpanded}
                                            aria-haspopup="menu"
                                            title={sidebarCollapsed ? stage.label : undefined}
                                            className={`w-full flex items-center gap-2 px-2.5 py-1.5 rounded-control text-[11px] font-semibold uppercase tracking-wider transition-colors cursor-pointer ${
                                                sidebarCollapsed ? 'justify-center min-h-[38px]' : 'justify-between'
                                            } ${
                                                groupActive
                                                    ? 'text-ink-on-dark bg-sidebar-hover/60'
                                                    : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                            }`}
                                        >
                                            <span className="flex items-center gap-2 min-w-0">
                                                <Icon name={stage.icon} className="w-3.5 h-3.5 shrink-0 text-accent" />
                                                {!sidebarCollapsed && <span className="truncate">{stage.label}</span>}
                                            </span>
                                            {!sidebarCollapsed && (
                                                <Icon
                                                    name="chevronDown"
                                                    className={`w-3.5 h-3.5 shrink-0 transition-transform ${
                                                        isExpanded ? 'rotate-180' : ''
                                                    }`}
                                                />
                                            )}
                                        </button>

                                        <div
                                            ref={(el) => {
                                                menuContainerRefs.current[stage.key] = el;
                                            }}
                                            role="menu"
                                            aria-label={`${stage.label} navigation`}
                                            onKeyDown={(e) => handleMenuKeyDown(e, stage.key)}
                                            hidden={!isExpanded}
                                            className={
                                                sidebarCollapsed
                                                    ? 'absolute left-full top-0 ml-2 w-60 rounded-card bg-sidebar border border-sidebar-active shadow-elevated py-1.5 px-1.5 z-50 space-y-0.5'
                                                    : 'mt-1 space-y-0.5 pl-1.5'
                                            }
                                        >
                                            {stage.items.map((item) => {
                                                const itemActive = isActive(item.to);
                                                return (
                                                    <Link
                                                        key={item.to}
                                                        to={item.to}
                                                        role="menuitem"
                                                        aria-current={itemActive ? 'page' : undefined}
                                                        onClick={() => {
                                                            if (sidebarCollapsed) setOpenGroup(null);
                                                        }}
                                                        className={`relative flex items-center gap-2.5 min-h-[34px] px-2.5 py-1.5 rounded-control text-[13px] font-medium transition-colors ${
                                                            itemActive
                                                                ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                                                : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                                        }`}
                                                    >
                                                        {itemActive && (
                                                            <span
                                                                className="absolute left-0 top-1.5 bottom-1.5 w-[3px] rounded-r-full bg-accent"
                                                                aria-hidden="true"
                                                            />
                                                        )}
                                                        <Icon name={item.icon} className="w-3.5 h-3.5 shrink-0 opacity-85" />
                                                        <span className="truncate">{item.label}</span>
                                                    </Link>
                                                );
                                            })}
                                        </div>
                                    </div>
                                );
                            })}
                        </>
                    )}
                </nav>

                {/* Sidebar Footer: Account & Sign out */}
                <div className="p-2.5 border-t border-sidebar-hover shrink-0 space-y-1.5">
                    <div
                        className={`flex items-center gap-2.5 px-2 py-1.5 rounded-control bg-sidebar-hover/60 ${
                            sidebarCollapsed ? 'justify-center' : ''
                        }`}
                    >
                        <div className="h-7 w-7 rounded-full bg-primary text-ink-on-dark flex items-center justify-center text-xs font-bold uppercase shrink-0">
                            {user.username?.charAt(0)}
                        </div>
                        {!sidebarCollapsed && (
                            <div className="min-w-0 flex-1">
                                <p className="text-xs font-semibold text-ink-on-dark truncate" title={user.username}>
                                    {user.username}
                                </p>
                                <p className="text-[11px] text-ink-secondary-on-dark truncate">
                                    {isAdmin ? 'Administrator' : 'Student'}
                                </p>
                            </div>
                        )}
                    </div>
                    <button
                        type="button"
                        onClick={handleLogout}
                        title={sidebarCollapsed ? 'Sign out' : undefined}
                        className={`w-full flex items-center gap-2 min-h-[38px] px-2.5 py-1.5 rounded-control text-xs font-medium text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover transition-colors cursor-pointer ${
                            sidebarCollapsed ? 'justify-center' : ''
                        }`}
                    >
                        <Icon name="logOut" className="w-4 h-4 shrink-0" />
                        {!sidebarCollapsed && <span>Sign out</span>}
                    </button>
                </div>
            </aside>

            {/* Mobile & Tablet (<1024px) Slide-Over Drawer */}
            <Drawer
                id="mobile-slide-over-menu"
                open={isMenuOpen}
                onClose={() => setIsMenuOpen(false)}
                title="ProjectGuard"
                ariaLabel="Navigation menu"
                tone="dark"
                side="left"
            >
                <div className="space-y-3">
                    <div className="flex items-center gap-3 px-3 py-2.5 bg-sidebar-hover border border-sidebar-active rounded-card">
                        <div className="h-9 w-9 rounded-full bg-primary flex items-center justify-center shrink-0">
                            <span className="text-ink-on-dark text-sm font-bold uppercase">
                                {user.username?.charAt(0)}
                            </span>
                        </div>
                        <div className="min-w-0">
                            <p className="text-sm font-semibold text-ink-on-dark truncate">{user.username}</p>
                            <p className="text-xs text-ink-secondary-on-dark">{user.role?.replace('ROLE_', '')}</p>
                        </div>
                    </div>

                    {isAdmin ? (
                        <div className="space-y-1">
                            {ADMIN_LINKS.map(({ to, label, icon }) => {
                                const active = isActive(to);
                                return (
                                    <Link
                                        key={to}
                                        to={to}
                                        aria-current={active ? 'page' : undefined}
                                        onClick={() => setIsMenuOpen(false)}
                                        className={`flex items-center gap-2.5 min-h-[44px] px-3 py-2 rounded-control text-sm font-medium transition-colors ${
                                            active
                                                ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                                : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                        }`}
                                    >
                                        <Icon name={icon} className="w-4 h-4 shrink-0" />
                                        <span>{label}</span>
                                    </Link>
                                );
                            })}
                        </div>
                    ) : (
                        <>
                            <Link
                                to="/dashboard"
                                aria-current={isActive('/dashboard') ? 'page' : undefined}
                                onClick={() => setIsMenuOpen(false)}
                                className={`flex items-center gap-2.5 min-h-[44px] px-3 py-2 rounded-control text-sm font-medium transition-colors ${
                                    isActive('/dashboard')
                                        ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                        : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                }`}
                            >
                                <Icon name="dashboard" className="w-4 h-4 shrink-0" />
                                <span>Dashboard</span>
                            </Link>

                            {STUDENT_STAGES.map((stage) => (
                                <div key={stage.key} className="pt-2">
                                    <div className="px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-ink-secondary-on-dark flex items-center gap-1.5">
                                        <Icon name={stage.icon} className="w-3.5 h-3.5 text-accent" />
                                        <span>{stage.label}</span>
                                    </div>
                                    <div className="space-y-0.5 pl-1.5 mt-1">
                                        {stage.items.map((item) => {
                                            const active = isActive(item.to);
                                            return (
                                                <Link
                                                    key={item.to}
                                                    to={item.to}
                                                    aria-current={active ? 'page' : undefined}
                                                    onClick={() => setIsMenuOpen(false)}
                                                    className={`flex items-center gap-2.5 min-h-[44px] px-3 py-2 rounded-control text-sm font-medium transition-colors ${
                                                        active
                                                            ? 'bg-sidebar-active text-ink-on-dark font-semibold'
                                                            : 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                                    }`}
                                                >
                                                    <Icon name={item.icon} className="w-4 h-4 shrink-0" />
                                                    <span>{item.label}</span>
                                                </Link>
                                            );
                                        })}
                                    </div>
                                </div>
                            ))}
                        </>
                    )}

                    <div className="pt-3 border-t border-sidebar-hover">
                        <button
                            type="button"
                            onClick={handleLogout}
                            className="w-full flex items-center gap-2 min-h-[44px] px-3 py-2.5 rounded-control text-sm font-medium text-ink-on-dark bg-danger/20 hover:bg-danger/30 transition-colors cursor-pointer"
                        >
                            <Icon name="logOut" className="w-4 h-4" />
                            <span>Sign out</span>
                        </button>
                    </div>
                </div>
            </Drawer>
        </>
    );
};

export default Navbar;
