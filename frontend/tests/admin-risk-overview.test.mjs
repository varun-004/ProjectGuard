import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

describe('Item 5: AdminRiskOverview empty state, percentages, and no-due-date reporting', () => {
    let vite;
    let AdminRiskOverview;

    before(async () => {
        vite = await createServer({
            root: process.cwd(),
            server: { middlewareMode: true },
            appType: 'custom',
            logLevel: 'silent',
            ssr: { noExternal: ['react-router-dom'] },
            plugins: [
                {
                    name: 'mock-admin-risk',
                    enforce: 'pre',
                    resolveId(id) {
                        if (id === 'react-router-dom') return '\0mock-router-ar';
                        if (id.endsWith('/services/projectRiskService')) return '\0mock-risk-svc';
                    },
                    load(id) {
                        if (id === '\0mock-router-ar') {
                            return `
                                import React from 'react';
                                export const Link = ({ to, children, ...rest }) => React.createElement('a', { href: to, ...rest }, children);
                                export const useNavigate = () => () => {};
                            `;
                        }
                        if (id === '\0mock-risk-svc') {
                            return `
                                export default {
                                    getAdminRiskOverview: async () => ({
                                        totalProjectsTracked: 0,
                                        totalActiveRisks: 0,
                                        totalCriticalWarnings: 0,
                                        totalDelayedMilestones: 0,
                                        totalOverdueTasks: 0,
                                        totalNoDueDateMilestones: 0,
                                        totalNoDueDateTasks: 0,
                                        risksBySeverity: { CRITICAL: 0, HIGH: 0, MEDIUM: 0, LOW: 0 },
                                        risksByCategory: {},
                                        highRiskProjects: [],
                                        statusMessage: 'No active project risks recorded.'
                                    })
                                };
                            `;
                        }
                    },
                },
            ],
        });
        const mod = await vite.ssrLoadModule('/src/pages/AdminRiskOverview.jsx');
        AdminRiskOverview = mod.default;
    });

    after(async () => {
        if (vite) await vite.close();
    });

    it('exports a clean percentage/bar-width helper that returns 0% when total is 0 and avoids bogus 4% bars', async () => {
        const mod = await vite.ssrLoadModule('/src/pages/AdminRiskOverview.jsx');
        assert.equal(typeof mod.computeSeverityPercentage, 'function',
            'AdminRiskOverview should export computeSeverityPercentage for exact zero/NaN-safe math');
        assert.equal(mod.computeSeverityPercentage(0, 0), 0);
        assert.equal(mod.computeSeverityPercentage(2, 4), 50);
    });

    it('renders no-due-date wording and empty-state guidance when AdminRiskOverview handles null due dates', async () => {
        const mod = await vite.ssrLoadModule('/src/pages/AdminRiskOverview.jsx');
        assert.equal(typeof mod.formatNoDueDateSummary, 'function',
            'AdminRiskOverview should export formatNoDueDateSummary to surface missing due dates explicitly');
        assert.match(mod.formatNoDueDateSummary(2, 1).toLowerCase(), /no due date/);
    });
});

