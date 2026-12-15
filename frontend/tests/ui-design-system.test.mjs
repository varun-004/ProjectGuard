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
let ui;
let Navbar;
let Breadcrumbs;
let ProjectPicker;
let EmptyProjectState;
let AuthContext;
let ActiveProjectContext;

before(async () => {
    vite = await createServer({
        root: FRONTEND_ROOT,
        envDir: path.join(FRONTEND_ROOT, 'tests'),
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });

    ui = await vite.ssrLoadModule('/src/components/ui/index.js');
    ({ default: Navbar } = await vite.ssrLoadModule('/src/components/Navbar.jsx'));
    ({ default: Breadcrumbs } = await vite.ssrLoadModule('/src/components/Breadcrumbs.jsx'));
    ({ default: ProjectPicker, EmptyProjectState } = await vite.ssrLoadModule('/src/components/ProjectPicker.jsx'));
    ({ AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx'));
    ({ ActiveProjectContext } = await vite.ssrLoadModule('/src/context/ActiveProjectContext.jsx'));
});

after(async () => {
    if (vite) await vite.close();
});

describe('Checkpoint 1: Design System Tokens, Shared UI Primitives & Layout Shell', () => {
    it('defines Tailwind 4 @theme tokens and reduced-motion/focus styles in src/index.css', async () => {
        const css = await fs.readFile(path.join(FRONTEND_ROOT, 'src/index.css'), 'utf8');
        assert.match(css, /@import\s+"tailwindcss";/);
        assert.match(css, /@theme\s*\{/);
        assert.match(css, /--color-navy:\s*#151B32/);
        assert.match(css, /--color-primary:\s*#3949AB/);
        assert.match(css, /--color-accent:\s*#7566DF/);
        assert.match(css, /--color-surface-muted:\s*#F3F5F9/);
        assert.match(css, /--color-sidebar:\s*#151B32/);
        assert.match(css, /--color-ink-muted-text:\s*#656E7E/);
        assert.match(css, /--color-warning-fg:\s*#8E621E/);
        assert.match(css, /--color-danger-fg:\s*#B03E4C/);
        assert.match(css, /--radius-control:\s*8px/);
        assert.match(css, /--radius-card:\s*12px/);
        assert.match(css, /--radius-panel:\s*16px/);
        assert.match(css, /--color-brand-600:\s*#3949AB/);
        assert.match(css, /--font-sans:/);
        assert.match(css, /prefers-reduced-motion/);
        assert.match(css, /focus-visible/);
        assert.match(css, /overscroll-behavior:\s*contain/);
    });

    it('renders shared UI primitives with accessible attributes and no emoji icons', () => {
        const html = renderToStaticMarkup(
            React.createElement(
                StaticRouter,
                { location: '/plan' },
                React.createElement(
                    'div',
                    null,
                    React.createElement(ui.PageHeader, {
                        eyebrow: 'Plan Stage',
                        icon: 'map',
                        title: 'Planning Workspace',
                        description: 'Structured validation and estimation.',
                        badge: { variant: 'primary', label: 'Active' },
                    }),
                    React.createElement(ui.Button, { variant: 'primary', loading: true }, 'Save Plan'),
                    React.createElement(ui.Badge, { variant: 'success', icon: 'checkCircle' }, 'Verified'),
                    React.createElement(ui.Tabs, {
                        ariaLabel: 'Planning tabs',
                        activeKey: 'tech',
                        tabs: [
                            { key: 'tech', label: 'Tech Stack', icon: 'wrench', count: 3 },
                            { key: 'effort', label: 'Effort', icon: 'clock' },
                        ],
                    }),
                    React.createElement(ui.Input, { label: 'Project Name', required: true, error: 'Required field' }),
                    React.createElement(ui.Select, { label: 'Complexity' }, React.createElement('option', { value: 'MEDIUM' }, 'MEDIUM')),
                    React.createElement(ui.Textarea, { label: 'Notes', hint: 'Optional context' }),
                    React.createElement(ui.SkeletonCard, { lines: 2 }),
                    React.createElement(ui.SkeletonTable, { rows: 2, cols: 3 }),
                    React.createElement(ui.EmptyState, { title: 'No tasks', actionLabel: 'Add task', actionTo: '/recommendations' }),
                    React.createElement(ui.ErrorState, { message: 'Request failed', onRetry: () => {} }),
                    React.createElement(ui.UnavailableState, { title: 'Not available' }),
                    React.createElement(ui.Modal, { open: true, title: 'Confirm Delete', onClose: () => {} }, 'Proceed?'),
                ),
            ),
        );

        assert.match(html, /<h1[^>]*>.*Planning Workspace/);
        assert.match(html, /aria-busy="true"/);
        assert.match(html, /role="tablist"/);
        assert.match(html, /role="tab"/);
        assert.match(html, /aria-selected="true"/);
        assert.match(html, /aria-invalid="true"/);
        assert.match(html, /role="alert"/);
        assert.match(html, /role="dialog"/);
        assert.match(html, /aria-modal="true"/);
        assert.match(html, /aria-label="Close dialog"/);
        assert.match(html, /Not available/);
    });

    it('renders Navbar with vector SVG icons, zero emojis, keyboard aria hooks, and highlighted active group/page', () => {
        const html = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_stu', role: 'STUDENT' }, token: 'tok', isLoading: false, logout: () => {} } },
                React.createElement(StaticRouter, { location: '/profile' }, React.createElement(Navbar)),
            ),
        );

        // No emoji icons remain in Navbar
        assert.doesNotMatch(html, /[\u{1F300}-\u{1FAFF}]/u);
        assert.match(html, /aria-label="Primary navigation"/);
        assert.match(html, /aria-haspopup="menu"/);
        assert.match(html, /aria-current="page"/);
        for (const group of ['Get Started', 'Projects', 'Plan', 'Build', 'Finish']) {
            assert.match(html, new RegExp(group));
        }

        const crumbsHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_stu', role: 'STUDENT' }, token: 'tok', isLoading: false } },
                React.createElement(StaticRouter, { location: '/profile' }, React.createElement(Breadcrumbs)),
            ),
        );
        assert.match(crumbsHtml, /aria-label="Breadcrumb"/);
        assert.match(crumbsHtml, /<svg[^>]*aria-hidden="true"/);
        assert.match(crumbsHtml, /Student Profile/);

        const emptyPickerHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_stu', role: 'STUDENT' }, token: 'tok', isLoading: false } },
                React.createElement(
                    ActiveProjectContext.Provider,
                    { value: { activeProjectId: null, setActiveProjectId: () => {}, projects: [], loading: false } },
                    React.createElement(
                        StaticRouter,
                        { location: '/risks' },
                        React.createElement('div', null, React.createElement(ProjectPicker), React.createElement(EmptyProjectState)),
                    ),
                ),
            ),
        );
        assert.doesNotMatch(emptyPickerHtml, /🧭/);
        assert.match(emptyPickerHtml, /Go to Recommendations/);

        // Shared Table component renders semantic table container with scroll & caption
        const tableHtml = renderToStaticMarkup(
            React.createElement(
                ui.Table,
                { ariaLabel: 'Projects table', caption: 'Available projects', stackOnMobile: true },
                React.createElement(
                    ui.TableHead,
                    null,
                    React.createElement(
                        ui.TableRow,
                        null,
                        React.createElement(ui.TableHeader, null, 'Title'),
                        React.createElement(ui.TableHeader, null, 'Status'),
                    ),
                ),
                React.createElement(
                    ui.TableBody,
                    null,
                    React.createElement(
                        ui.TableRow,
                        null,
                        React.createElement(ui.TableCell, { label: 'Title' }, 'ESP32 Predictive Maintenance'),
                        React.createElement(ui.TableCell, { label: 'Status' }, 'ACTIVE'),
                    ),
                ),
            ),
        );
        assert.match(tableHtml, /role="region"/);
        assert.match(tableHtml, /pg-table-stackable/);
        assert.match(tableHtml, /data-label="Title"/);
        assert.match(html, /mobile-slide-over-menu/);
        assert.match(html, /hidden lg:flex/);
    });

    it('renders ChartWrapper items, data+valueSuffix, children, empty, unavailable states, and PageHeader/KpiCard props', () => {
        const itemsChart = renderToStaticMarkup(
            React.createElement(ui.ChartWrapper, {
                title: 'Stage Readiness Overview',
                items: [
                    { label: '01 · Set up', value: 100, text: 'Done', tone: 'success' },
                    { label: '02 · Choose', value: 50, text: 'In progress', tone: 'primary' },
                ],
            }),
        );
        assert.match(itemsChart, /Stage Readiness Overview/);
        assert.match(itemsChart, /01 · Set up/);
        assert.match(itemsChart, /role="progressbar"/);
        assert.match(itemsChart, /Done/);
        assert.match(itemsChart, /bg-success/);

        const dataChart = renderToStaticMarkup(
            React.createElement(ui.ChartWrapper, {
                title: 'Active Risks by Category',
                data: [{ label: 'SCHEDULE (42%)', value: 13, pct: 42 }],
                valueSuffix: ' risk(s)',
            }),
        );
        assert.match(dataChart, /SCHEDULE \(42%\)/);
        assert.match(dataChart, /13 risk\(s\)/);
        assert.match(dataChart, /width:42%/);

        const childChart = renderToStaticMarkup(
            React.createElement(
                ui.ChartWrapper,
                { title: 'Custom Body' },
                React.createElement('div', null, 'Custom Visualization Content'),
            ),
        );
        assert.match(childChart, /Custom Visualization Content/);

        const emptyChart = renderToStaticMarkup(
            React.createElement(ui.ChartWrapper, { title: 'Empty Breakdown', data: [] }),
        );
        assert.match(emptyChart, /No data available yet/);

        const unavailableChart = renderToStaticMarkup(
            React.createElement(ui.ChartWrapper, {
                title: 'Offline Breakdown',
                unavailable: true,
                unavailableTitle: 'Risk category breakdown unavailable',
            }),
        );
        assert.match(unavailableChart, /Risk category breakdown unavailable/);

        const headerHtml = renderToStaticMarkup(
            React.createElement(ui.PageHeader, {
                eyebrow: 'Admin Console',
                icon: 'shield',
                title: 'System Risk Analysis & Governance',
                description: 'Institution-wide oversight of student project execution risks.',
            }),
        );
        assert.match(headerHtml, /Admin Console/);
        assert.match(headerHtml, /System Risk Analysis &amp; Governance/);
        assert.match(headerHtml, /Institution-wide oversight/);

        const kpiHtml = renderToStaticMarkup(
            React.createElement(ui.KpiCard, {
                label: 'Delayed Milestones',
                value: 4,
                subtitle: 'Past target deadline',
                icon: 'clock',
            }),
        );
        assert.match(kpiHtml, /Delayed Milestones/);
        assert.match(kpiHtml, /Past target deadline/);
        assert.doesNotMatch(kpiHtml, /truncate/);
    });
});

