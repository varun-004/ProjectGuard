import React, { useContext, useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';

const Navbar = () => {
    const { user, isLoading, logout } = useContext(AuthContext);
    const navigate = useNavigate();
    const location = useLocation();
    const isLanding = location.pathname === '/';
    const [isMenuOpen, setIsMenuOpen] = useState(false);
    const [openGroup, setOpenGroup] = useState(null);
    const navRef = useRef(null);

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
        return location.pathname === pathnameOnly || location.pathname.startsWith(pathnameOnly + '/');
    };

    const isGroupActive = (stage) => {
        if (stage.matchPaths?.some((p) => location.pathname === p || location.pathname.startsWith(p + '/'))) {
            return true;
        }
        return stage.items?.some((item) => isActive(item.to));
    };

    const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';

    const studentStages = [
        {
            key: 'get-started',
            label: 'Get Started',
            icon: '🧭',
            matchPaths: ['/profile', '/assessments'],
            items: [
                { to: '/profile', label: 'Student Profile', icon: '◎' },
                { to: '/assessments', label: 'Skill Assessment', icon: '✦' },
            ],
        },
        {
            key: 'projects',
            label: 'Projects',
            icon: '✨',
            matchPaths: ['/recommendations', '/predict'],
            items: [
                { to: '/recommendations', label: 'Personalized Recommendations', icon: '✨' },
                { to: '/predict', label: 'Feasibility & Outcomes', icon: '📈' },
            ],
        },
        {
            key: 'plan',
            label: 'Plan',
            icon: '🗺️',
            matchPaths: ['/plan', '/roadmap', '/projects', '/learning'],
            items: [
                { to: '/plan?tab=tech', label: 'Tech Stack Validation', icon: '🛠️' },
                { to: '/plan?tab=skill-gap', label: 'Skill Gap Analysis', icon: '🎯' },
                { to: '/plan?tab=effort', label: 'Effort Estimation', icon: '⏱️' },
                { to: '/plan?tab=roadmap', label: 'Project Roadmap', icon: '🗺️' },
                { to: '/plan?tab=learning', label: 'Learning Assistant', icon: '📚' },
            ],
        },
        {
            key: 'build',
            label: 'Build',
            icon: '⚙️',
            matchPaths: ['/workspace', '/risks', '/teams', '/changes'],
            items: [
                { to: '/workspace', label: 'Active Project Workspace', icon: '📌' },
                { to: '/risks', label: 'Execution, Effort & Risks', icon: '🛡️' },
                { to: '/teams', label: 'Team Collaboration', icon: '👥' },
                { to: '/changes', label: 'Change & Impact', icon: '🔄' },
            ],
        },
        {
            key: 'finish',
            label: 'Finish',
            icon: '🏁',
            matchPaths: ['/finish', '/traceability', '/quality', '/readiness'],
            items: [
                { to: '/finish?tab=traceability', label: 'Traceability Matrix', icon: '🔗' },
                { to: '/finish?tab=quality', label: 'Quality Checks', icon: '✅' },
                { to: '/finish?tab=evaluation', label: 'Quality Score', icon: '⚖️' },
                { to: '/finish?tab=defense', label: 'Viva Prep & Defense', icon: '🎓' },
                { to: '/finish?tab=readiness', label: 'Readiness Report', icon: '📜' },
            ],
        },
    ];

    const adminLinks = [
        { to: '/dashboard', label: 'Dashboard', icon: '⊞' },
        { to: '/admin', label: 'Admin', icon: '🔐' },
        { to: '/admin/risks', label: 'Risk Center', icon: '🛡️' },
        { to: '/admin/ml-dataset', label: 'ML Dataset', icon: '📊' },
        { to: '/admin/ml-model', label: 'ML Models', icon: '🤖' },
        { to: '/admin/platform', label: 'Platform', icon: '🖥️' },
    ];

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
                setOpenGroup(null);
                setIsMenuOpen(false);
            }
        };
        document.addEventListener('mousedown', handleOutside);
        document.addEventListener('keydown', handleEscape);
        return () => {
            document.removeEventListener('mousedown', handleOutside);
            document.removeEventListener('keydown', handleEscape);
        };
    }, []);

    return (
        <nav ref={navRef} className="sticky top-0 z-40 bg-white/90 backdrop-blur-md border-b border-gray-200/80 shadow-sm print:hidden">
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                <div className="flex items-center justify-between gap-2 h-16">
                    {/* Logo */}
                    <div className="flex items-center flex-shrink-0">
                        <Link to={user ? (isAdmin ? '/admin' : '/dashboard') : '/'} className="flex items-center gap-1.5 lg:gap-2 group">
                            <div className="h-8 w-8 rounded-lg bg-gradient-to-br from-indigo-500 to-violet-600 flex items-center justify-center shadow-md shadow-indigo-200 group-hover:shadow-indigo-300 transition-shadow shrink-0">
                                <span className="text-white font-bold text-sm">PG</span>
                            </div>
                            <span className="text-sm lg:text-lg font-bold bg-gradient-to-r from-indigo-600 to-violet-600 bg-clip-text text-transparent whitespace-nowrap">
                                ProjectGuard
                            </span>
                        </Link>
                    </div>

                    {/* Desktop Menu */}
                    <div className="hidden md:flex md:items-center md:justify-end md:flex-1 md:min-w-0 md:gap-1 lg:gap-2">
                        {isLoading ? null : user ? (
                            <>
                                {isAdmin ? (
                                    <div className="flex items-center gap-0.5 min-w-0 overflow-x-auto">
                                        {adminLinks.map(({ to, label, icon }) => (
                                            <Link
                                                key={to}
                                                to={to}
                                                className={`relative flex items-center gap-1 px-2.5 py-2 rounded-lg text-xs font-medium whitespace-nowrap transition-all duration-200
                                                    ${isActive(to)
                                                        ? 'text-indigo-700 bg-indigo-50'
                                                        : 'text-gray-600 hover:text-indigo-600 hover:bg-gray-50'
                                                    }`}
                                            >
                                                <span aria-hidden="true">{icon}</span>
                                                <span>{label}</span>
                                                {isActive(to) && (
                                                    <span className="absolute bottom-0 left-1/2 -translate-x-1/2 w-4 h-0.5 rounded-full bg-indigo-500" />
                                                )}
                                            </Link>
                                        ))}
                                    </div>
                                ) : (
                                    <div className="flex items-center gap-0.5 lg:gap-1">
                                        {studentStages.map((stage) => {
                                            if (stage.to) {
                                                const active = isActive(stage.to);
                                                return (
                                                    <Link
                                                        key={stage.key}
                                                        to={stage.to}
                                                        className={`relative flex items-center gap-1 px-1.5 lg:px-2.5 py-2 rounded-lg text-[11px] lg:text-xs font-medium whitespace-nowrap transition-all duration-200
                                                            ${active
                                                                ? 'text-indigo-700 bg-indigo-50'
                                                                : 'text-gray-600 hover:text-indigo-600 hover:bg-gray-50'
                                                            }`}
                                                    >
                                                        <span aria-hidden="true" className="hidden lg:inline">{stage.icon}</span>
                                                        <span>{stage.label}</span>
                                                        {active && (
                                                            <span className="absolute bottom-0 left-1/2 -translate-x-1/2 w-4 h-0.5 rounded-full bg-indigo-500" />
                                                        )}
                                                    </Link>
                                                );
                                            }

                                            const groupActive = isGroupActive(stage);
                                            const isOpen = openGroup === stage.key;
                                            return (
                                                <div key={stage.key} className="relative">
                                                    <button
                                                        type="button"
                                                        onClick={() => setOpenGroup(isOpen ? null : stage.key)}
                                                        aria-expanded={isOpen}
                                                        aria-haspopup="menu"
                                                        className={`relative flex items-center gap-0.5 lg:gap-1 px-1.5 lg:px-2.5 py-2 rounded-lg text-[11px] lg:text-xs font-medium whitespace-nowrap transition-all duration-200
                                                            ${groupActive || isOpen
                                                                ? 'text-indigo-700 bg-indigo-50'
                                                                : 'text-gray-600 hover:text-indigo-600 hover:bg-gray-50'
                                                            }`}
                                                    >
                                                        <span aria-hidden="true" className="hidden lg:inline">{stage.icon}</span>
                                                        <span>{stage.label}</span>
                                                        <svg className={`w-3 h-3 transition-transform ${isOpen ? 'rotate-180' : ''}`} fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 9l-7 7-7-7" />
                                                        </svg>
                                                        {groupActive && (
                                                            <span className="absolute bottom-0 left-1/2 -translate-x-1/2 w-4 h-0.5 rounded-full bg-indigo-500" />
                                                        )}
                                                    </button>

                                                    {isOpen && (
                                                        <div
                                                            role="menu"
                                                            className="absolute left-0 mt-1.5 w-52 rounded-xl bg-white border border-gray-200 shadow-lg py-1.5 z-50"
                                                        >
                                                            {stage.items.map((item) => (
                                                                <Link
                                                                    key={item.to}
                                                                    to={item.to}
                                                                    role="menuitem"
                                                                    onClick={() => setOpenGroup(null)}
                                                                    className={`flex items-center gap-2.5 px-3.5 py-2 text-xs font-medium transition-colors
                                                                        ${isActive(item.to)
                                                                            ? 'bg-indigo-50 text-indigo-700'
                                                                            : 'text-gray-700 hover:bg-gray-50 hover:text-indigo-600'
                                                                        }`}
                                                                >
                                                                    <span aria-hidden="true">{item.icon}</span>
                                                                    <span>{item.label}</span>
                                                                </Link>
                                                            ))}
                                                        </div>
                                                    )}
                                                </div>
                                            );
                                        })}
                                    </div>
                                )}

                                <div className="flex-shrink-0 ml-1 lg:ml-2 pl-2 lg:pl-3 border-l border-gray-200 flex items-center gap-1.5 lg:gap-2">
                                    <div className="flex items-center gap-2">
                                        <div className="hidden lg:flex h-8 w-8 rounded-full bg-gradient-to-br from-indigo-400 to-violet-500 items-center justify-center shadow-sm">
                                            <span className="text-white text-xs font-bold uppercase">
                                                {user.username?.charAt(0)}
                                            </span>
                                        </div>
                                        <span className="text-xs lg:text-sm font-medium text-gray-700 max-w-[76px] lg:max-w-[140px] truncate" title={user.username}>
                                            {user.username}
                                        </span>
                                    </div>
                                    <button
                                        onClick={handleLogout}
                                        className="px-2 lg:px-2.5 py-1.5 text-xs lg:text-sm font-medium text-gray-600 whitespace-nowrap rounded-lg border border-gray-200 hover:border-red-200 hover:text-red-600 hover:bg-red-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 transition-all"
                                    >
                                        Sign out
                                    </button>
                                </div>
                            </>
                        ) : (
                            <div className="flex items-center gap-3">
                                <Link
                                    to="/login"
                                    className="px-4 py-2 text-sm font-medium text-gray-600 hover:text-indigo-600 rounded-lg hover:bg-gray-50 transition-colors"
                                >
                                    {isLanding ? 'Login' : 'Sign in'}
                                </Link>
                                <Link
                                    to="/register"
                                    className="px-4 py-2 text-sm font-semibold text-white bg-gradient-to-r from-indigo-600 to-violet-600 rounded-lg hover:from-indigo-700 hover:to-violet-700 shadow-sm shadow-indigo-200 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 transition-all"
                                >
                                    {isLanding ? 'Register' : 'Get Started'}
                                </Link>
                            </div>
                        )}
                    </div>

                    {/* Mobile hamburger */}
                    <div className="flex items-center md:hidden">
                        <button
                            onClick={() => setIsMenuOpen(!isMenuOpen)}
                            className="inline-flex items-center justify-center p-2 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100 focus:outline-none focus:ring-2 focus:ring-inset focus:ring-indigo-500 transition-colors"
                            aria-label="Toggle menu"
                            aria-expanded={isMenuOpen}
                        >
                            {isMenuOpen ? (
                                <svg className="h-5 w-5" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                                </svg>
                            ) : (
                                <svg className="h-5 w-5" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
                                </svg>
                            )}
                        </button>
                    </div>
                </div>
            </div>

            {/* Mobile Menu */}
            <div className={`md:hidden transition-all duration-200 overflow-hidden ${isMenuOpen ? 'max-h-[36rem] opacity-100 overflow-y-auto' : 'max-h-0 opacity-0'}`}>
                <div className="px-4 py-3 space-y-2 bg-white border-t border-gray-100">
                    {isLoading ? null : user ? (
                        <>
                            {/* User badge */}
                            <div className="flex items-center gap-3 px-3 py-3 mb-2 bg-gray-50 rounded-xl">
                                <div className="h-9 w-9 rounded-full bg-gradient-to-br from-indigo-400 to-violet-500 flex items-center justify-center shadow-sm">
                                    <span className="text-white text-sm font-bold uppercase">{user.username?.charAt(0)}</span>
                                </div>
                                <div>
                                    <p className="text-sm font-semibold text-gray-800">{user.username}</p>
                                    <p className="text-xs text-gray-500">{user.role?.replace('ROLE_', '')}</p>
                                </div>
                            </div>

                            {isAdmin ? (
                                adminLinks.map(({ to, label, icon }) => (
                                    <Link
                                        key={to}
                                        to={to}
                                        onClick={() => setIsMenuOpen(false)}
                                        className={`flex items-center gap-2.5 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors
                                            ${isActive(to)
                                                ? 'bg-indigo-50 text-indigo-700'
                                                : 'text-gray-700 hover:bg-gray-50 hover:text-gray-900'
                                            }`}
                                    >
                                        <span aria-hidden="true">{icon}</span>
                                        <span>{label}</span>
                                    </Link>
                                ))
                            ) : (
                                studentStages.map((stage) =>
                                    stage.to ? (
                                        <Link
                                            key={stage.key}
                                            to={stage.to}
                                            onClick={() => setIsMenuOpen(false)}
                                            className={`flex items-center gap-2.5 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors
                                                ${isActive(stage.to)
                                                    ? 'bg-indigo-50 text-indigo-700'
                                                    : 'text-gray-700 hover:bg-gray-50 hover:text-gray-900'
                                                }`}
                                        >
                                            <span aria-hidden="true">{stage.icon}</span>
                                            <span>{stage.label}</span>
                                        </Link>
                                    ) : (
                                        <div key={stage.key} className="pt-1">
                                            <div className="px-4 py-1 text-[11px] font-semibold uppercase tracking-wider text-gray-400 flex items-center gap-1.5">
                                                <span aria-hidden="true">{stage.icon}</span>
                                                <span>{stage.label}</span>
                                            </div>
                                            <div className="space-y-0.5 pl-2">
                                                {stage.items.map((item) => (
                                                    <Link
                                                        key={item.to}
                                                        to={item.to}
                                                        onClick={() => setIsMenuOpen(false)}
                                                        className={`flex items-center gap-2.5 px-4 py-2 rounded-lg text-sm font-medium transition-colors
                                                            ${isActive(item.to)
                                                                ? 'bg-indigo-50 text-indigo-700'
                                                                : 'text-gray-700 hover:bg-gray-50 hover:text-gray-900'
                                                            }`}
                                                    >
                                                        <span aria-hidden="true">{item.icon}</span>
                                                        <span>{item.label}</span>
                                                    </Link>
                                                ))}
                                            </div>
                                        </div>
                                    )
                                )
                            )}

                            <div className="pt-2 border-t border-gray-100">
                                <button
                                    onClick={handleLogout}
                                    className="w-full flex items-center px-4 py-2.5 rounded-lg text-sm font-medium text-red-600 hover:bg-red-50 transition-colors"
                                >
                                    Sign out
                                </button>
                            </div>
                        </>
                    ) : (
                        <div className="flex flex-col gap-2 py-2">
                            <Link
                                to="/login"
                                onClick={() => setIsMenuOpen(false)}
                                className="block px-4 py-2.5 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50"
                            >
                                {isLanding ? 'Login' : 'Sign in'}
                            </Link>
                            <Link
                                to="/register"
                                onClick={() => setIsMenuOpen(false)}
                                className="block text-center px-4 py-2.5 text-sm font-semibold text-white bg-gradient-to-r from-indigo-600 to-violet-600 rounded-lg"
                            >
                                {isLanding ? 'Register' : 'Get Started'}
                            </Link>
                        </div>
                    )}
                </div>
            </div>
        </nav>
    );
};

export default Navbar;
