import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { StaticRouter, MemoryRouter } from 'react-router-dom';
import { createServer } from 'vite';

let vite;
let Navbar;
let Breadcrumbs;
let PlanWorkspace;
let FinishWorkspace;
let ActiveProjectWorkspace;
let AuthContext;
let ActiveProjectContext;

before(async () => {
    vite = await createServer({
        root: process.cwd(),
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });

    ({ default: Navbar } = await vite.ssrLoadModule('/src/components/Navbar.jsx'));
    ({ default: Breadcrumbs } = await vite.ssrLoadModule('/src/components/Breadcrumbs.jsx'));
    ({ default: PlanWorkspace } = await vite.ssrLoadModule('/src/pages/PlanWorkspace.jsx'));
    ({ default: FinishWorkspace } = await vite.ssrLoadModule('/src/pages/FinishWorkspace.jsx'));
    ({ default: ActiveProjectWorkspace } = await vite.ssrLoadModule('/src/pages/ActiveProjectWorkspace.jsx'));
    ({ AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx'));
    ({ ActiveProjectContext } = await vite.ssrLoadModule('/src/context/ActiveProjectContext.jsx'));
});

after(async () => {
    if (vite) await vite.close();
});

const renderWithProviders = (location, element, { role = 'STUDENT', activeProjectId = 42, projects } = {}) => {
    const defaultProjects = projects ?? [
        { projectId: 42, title: 'ESP32 Predictive Maintenance', domain: 'Industrial IoT', complexityLevel: 'MEDIUM', skillFitScore: 78, matchScore: 81, identifiedGaps: ['MQTT Broker TLS'] }
    ];
    return renderToStaticMarkup(
        React.createElement(
            AuthContext.Provider,
            { value: { user: { username: 'test_stu', role }, token: 'fake-token', isLoading: false, logout: () => {} } },
            React.createElement(
                ActiveProjectContext.Provider,
                { value: { activeProjectId, setActiveProjectId: () => {}, projects: defaultProjects, loading: false, refreshProjects: () => {} } },
                React.createElement(StaticRouter, { location }, element),
            ),
        ),
    );
};

describe('Stage 5 Navigation, Workspaces & Active Project Workspace', () => {
    it('Navbar groups student navigation into 5 workflow stages, links logo to /dashboard, and keeps Admin nav isolated', () => {
        const stuHtml = renderWithProviders('/plan?tab=learning', React.createElement(Navbar));
        assert.match(stuHtml, /href="\/dashboard"[^>]*>.*ProjectGuard/s);
        for (const group of ['Get Started', 'Projects', 'Plan', 'Build', 'Finish']) {
            assert.match(stuHtml, new RegExp(group));
        }
        // Learning Assistant moved into Plan; Active Project Workspace & Change & Impact in Build
        assert.match(stuHtml, /href="\/plan\?tab=learning"/);
        assert.match(stuHtml, /href="\/workspace"/);
        assert.match(stuHtml, /href="\/changes"/);
        assert.match(stuHtml, /href="\/finish\?tab=readiness"/);

        const adminHtml = renderWithProviders('/admin', React.createElement(Navbar), { role: 'ADMIN' });
        assert.match(adminHtml, /href="\/admin"[^>]*>.*ProjectGuard/s);
        assert.match(adminHtml, /ML Dataset/);
        assert.doesNotMatch(adminHtml, /Get Started/);
        assert.doesNotMatch(adminHtml, /Finish/);
    });

    it('Breadcrumbs display workflow hierarchy and active page indicator', () => {
        const htmlPlan = renderWithProviders('/plan?tab=learning', React.createElement(Breadcrumbs));
        assert.match(htmlPlan, /aria-label="Breadcrumb"/);
        assert.match(htmlPlan, /Plan/);
        assert.match(htmlPlan, /Learning Assistant/);
        assert.match(htmlPlan, /aria-current="page"/);

        const htmlWorkspace = renderWithProviders('/workspace', React.createElement(Breadcrumbs));
        assert.match(htmlWorkspace, /Build/);
        assert.match(htmlWorkspace, /Active Project Workspace/);
    });

    it('PlanWorkspace renders all 5 PLAN tabs including Skill Gap telemetry and Learning Assistant', () => {
        const html = renderWithProviders('/plan?tab=skill-gap', React.createElement(PlanWorkspace));
        for (const label of ['Tech Stack Validation', 'Skill Gap', 'Effort Estimation', 'Roadmap', 'Learning Assistant']) {
            assert.match(html, new RegExp(label));
        }
        assert.match(html, /78%/);
        assert.match(html, /MQTT Broker TLS/);
    });

    it('FinishWorkspace renders all 5 FINISH tabs reusing existing verification & defense screens', () => {
        const html = renderWithProviders('/finish?tab=readiness', React.createElement(FinishWorkspace));
        for (const label of ['Traceability', 'Quality Checks', 'Quality Score', 'Viva Prep &amp; Defense', 'Readiness Report']) {
            assert.match(html, new RegExp(label));
        }
    });

    it('ActiveProjectWorkspace shows honest "Not available" states, never invents missing metrics, and only calls exported projectRiskService methods', async () => {
        const html = renderWithProviders('/workspace', React.createElement(ActiveProjectWorkspace));
        assert.match(html, /Active Project Workspace/);
        assert.match(html, /ESP32 Predictive Maintenance/);
        assert.match(html, /Not available/);

        const { default: projectRiskService } = await vite.ssrLoadModule('/src/services/projectRiskService.js');
        const wsSrc = fs.readFileSync(path.join(process.cwd(), 'src', 'pages', 'ActiveProjectWorkspace.jsx'), 'utf8');
        assert.ok(!wsSrc.includes('getLatestAssessment'), 'Must never call nonexistent projectRiskService.getLatestAssessment');
        for (const match of wsSrc.matchAll(/projectRiskService\.(\w+)\(/g)) {
            const method = match[1];
            assert.equal(typeof projectRiskService[method], 'function', `Expected projectRiskService.${method} to be a function`);
        }
        assert.ok(wsSrc.includes('progRes.value?.data') && wsSrc.includes('riskRes.value?.data'), 'Must unwrap Axios response .data for projectRiskService calls');
    });

    it('App.jsx preserves all old routes via routes/redirects and protects student & admin routes', () => {
        const appSrc = fs.readFileSync(path.join(process.cwd(), 'src', 'App.jsx'), 'utf8');
        for (const oldPath of ['/roadmap', '/roadmap/:projectId', '/projects/:projectId/roadmap', '/learning', '/traceability', '/quality', '/readiness', '/changes', '/risks', '/teams', '/plan', '/finish', '/workspace']) {
            assert.ok(appSrc.includes(`"${oldPath}"`), `Expected route ${oldPath} in App.jsx`);
        }
        assert.match(appSrc, /to="\/plan\?tab=learning"/);
        assert.match(appSrc, /to="\/finish\?tab=traceability"/);
        assert.match(appSrc, /to="\/finish\?tab=quality"/);
        assert.match(appSrc, /to="\/finish\?tab=readiness"/);
    });
});
