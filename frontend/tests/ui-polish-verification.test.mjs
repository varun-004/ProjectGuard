import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { StaticRouter } from 'react-router-dom';
import { createServer } from 'vite';

const FRONTEND_ROOT = path.resolve(import.meta.dirname, '..');

let vite;
let AuthContext;
let ActiveProjectContext;
const pages = {};

const PAGE_MODULES = [
    'Dashboard',
    'StudentProfile',
    'Assessments',
    'ProjectRecommendations',
    'ProjectFeasibilityPredictor',
    'PlanWorkspace',
    'ProjectPlanningRoadmap',
    'LearningAssistant',
    'ActiveProjectWorkspace',
    'ProjectRiskDashboard',
    'TeamCollaboration',
    'ChangeImpactAnalysis',
    'FinishWorkspace',
    'TraceabilityMatrix',
    'ProjectQualityDefense',
    'ProjectReadinessReport',
];

const PUBLIC_AND_AUTH_PAGES = ['Landing', 'Login', 'Register'];
const ADMIN_PAGES = [
    'AdminDashboard',
    'AdminRiskOverview',
    'MlDatasetManagement',
    'MlModelManagement',
    'PlatformAdmin',
];

before(async () => {
    vite = await createServer({
        root: FRONTEND_ROOT,
        envDir: path.join(FRONTEND_ROOT, 'tests'),
        define: {
            'import.meta.env.VITE_HIDE_ML_TRAINING_STATUS': JSON.stringify('false'),
        },
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });

    ({ AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx'));
    ({ ActiveProjectContext } = await vite.ssrLoadModule('/src/context/ActiveProjectContext.jsx'));

    for (const name of [...PAGE_MODULES, ...PUBLIC_AND_AUTH_PAGES, ...ADMIN_PAGES]) {
        const mod = await vite.ssrLoadModule(`/src/pages/${name}.jsx`);
        pages[name] = mod.default;
    }
});

after(async () => {
    if (vite) await vite.close();
});

const renderPage = (Component, { route = '/dashboard', activeProjectId = null, projects = [], role = 'STUDENT', token = 'test-token' } = {}) =>
    renderToStaticMarkup(
        React.createElement(
            AuthContext.Provider,
            { value: { user: token ? { username: role === 'ADMIN' ? 'test_admin' : 'test_ui_stu', role } : null, token, isLoading: false, logout: () => {} } },
            React.createElement(
                ActiveProjectContext.Provider,
                {
                    value: {
                        activeProjectId,
                        setActiveProjectId: () => {},
                        projects,
                        loading: false,
                        error: null,
                        refreshProjects: async () => {},
                    },
                },
                React.createElement(StaticRouter, { location: route }, React.createElement(Component)),
            ),
        ),
    );

describe('Checkpoint 4: Full UI Polish Route & Page Verification', () => {
    it('renders all 16 student workflow pages cleanly without runtime errors or emoji icons', () => {
        for (const name of PAGE_MODULES) {
            const html = renderPage(pages[name], {
                route: name === 'PlanWorkspace' ? '/plan?tab=tech' : name === 'FinishWorkspace' ? '/finish?tab=traceability' : `/${name.toLowerCase()}`,
            });
            assert.ok(html && html.length > 0, `${name} rendered empty HTML`);
            assert.doesNotMatch(html, /[\u{1F300}-\u{1FAFF}]/u, `${name} should use vector SVG icons instead of emoji`);
        }
    });

    it('renders honest empty states when no active project is selected across project-scoped pages', () => {
        for (const name of [
            'ProjectFeasibilityPredictor',
            'ProjectPlanningRoadmap',
            'ActiveProjectWorkspace',
            'ProjectRiskDashboard',
            'ChangeImpactAnalysis',
            'TraceabilityMatrix',
            'ProjectQualityDefense',
            'ProjectReadinessReport',
        ]) {
            const html = renderPage(pages[name], { activeProjectId: null, projects: [] });
            assert.match(html, /Select a project first|Go to Recommendations/i, `${name} must render honest empty project guidance`);
        }
    });

    it('preserves all 24-phase routes, legacy redirects, and admin role guards in App.jsx', async () => {
        const appSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/App.jsx'), 'utf8');
        const expectedRoutes = [
            '/',
            '/login',
            '/register',
            '/oauth2/redirect',
            '/dashboard',
            '/profile',
            '/assessments',
            '/recommendations',
            '/predict',
            '/plan',
            '/plan/:projectId',
            '/roadmap',
            '/roadmap/:projectId',
            '/projects/:projectId/roadmap',
            '/learning',
            '/workspace',
            '/workspace/:projectId',
            '/risks',
            '/risks/:projectId',
            '/teams',
            '/changes',
            '/finish',
            '/finish/:projectId',
            '/traceability',
            '/quality',
            '/readiness',
            '/admin',
            '/admin/ml-dataset',
            '/ml-dataset',
            '/admin/ml-model',
            '/ml-model',
            '/admin/risks',
            '/admin/platform',
        ];
        for (const routePath of expectedRoutes) {
            assert.ok(appSrc.includes(`"${routePath}"`), `Missing route ${routePath} in App.jsx`);
        }
        assert.match(appSrc, /allowedRoles=\{\['ADMIN', 'ROLE_ADMIN'\]\}/);
        assert.match(appSrc, /allowedRoles=\{\['STUDENT', 'ROLE_STUDENT'\]\}/);
    });

    it('renders public, auth, and all 5 Admin pages cleanly without runtime errors or emoji icons', () => {
        for (const name of PUBLIC_AND_AUTH_PAGES) {
            const html = renderPage(pages[name], {
                route: name === 'Landing' ? '/' : `/${name.toLowerCase()}`,
                role: null,
                token: null,
            });
            assert.ok(html && html.length > 0, `${name} rendered empty HTML`);
            assert.doesNotMatch(html, /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u, `${name} must use vector SVG icons instead of emoji`);
        }

        for (const name of ADMIN_PAGES) {
            const html = renderPage(pages[name], {
                route: `/admin/${name.toLowerCase()}`,
                role: 'ADMIN',
                token: 'admin-token',
            });
            assert.ok(html && html.length > 0, `${name} rendered empty HTML`);
            assert.doesNotMatch(html, /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u, `${name} must use vector SVG icons instead of emoji`);
        }
    });

    it('removes all emoji glyphs and heavy gradient utilities across pages and UI components', async () => {
        const dirs = ['src/pages', 'src/components', 'src/components/ui', 'src/components/landing'];
        const emojiRe = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u;
        for (const relDir of dirs) {
            const fullDir = path.join(FRONTEND_ROOT, relDir);
            const entries = await fs.readdir(fullDir);
            for (const entry of entries) {
                if (!entry.endsWith('.jsx')) continue;
                const src = await fs.readFile(path.join(fullDir, entry), 'utf8');
                assert.doesNotMatch(src, emojiRe, `${relDir}/${entry} still contains emoji glyphs`);
                assert.ok(!src.includes('bg-gradient'), `${relDir}/${entry} still contains heavy bg-gradient utilities`);
            }
        }
    });

    it('wires keyboard accessibility attributes for Navbar menus, Tabs, and Modal dialogs', async () => {
        const navbarSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/components/Navbar.jsx'), 'utf8');
        const tabsSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/components/ui/Tabs.jsx'), 'utf8');
        const modalSrc = await fs.readFile(path.join(FRONTEND_ROOT, 'src/components/ui/Modal.jsx'), 'utf8');

        assert.match(navbarSrc, /aria-expanded/);
        assert.match(navbarSrc, /aria-controls="mobile-slide-over-menu"/);
        assert.match(navbarSrc, /(?:e|event)\.key === 'Escape'/);
        assert.match(tabsSrc, /role="tablist"/);
        assert.match(tabsSrc, /aria-selected/);
        assert.match(tabsSrc, /ArrowRight/);
        assert.match(modalSrc, /role="dialog"/);
        assert.match(modalSrc, /aria-modal="true"/);
        assert.match(modalSrc, /(?:e|event)\.key === 'Escape'/);
    });
});

