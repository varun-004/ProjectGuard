import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { StaticRouter } from 'react-router-dom';
import { createServer } from 'vite';

let vite;
let PlanWorkspace;
let formatAiGenerationError;
let AuthContext;
let ActiveProjectContext;

before(async () => {
    vite = await createServer({
        root: process.cwd(),
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });
    ({ default: PlanWorkspace } = await vite.ssrLoadModule('/src/pages/PlanWorkspace.jsx'));
    ({ formatAiGenerationError } = await vite.ssrLoadModule('/src/pages/ProjectRecommendations.jsx'));
    ({ AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx'));
    ({ ActiveProjectContext } = await vite.ssrLoadModule('/src/context/ActiveProjectContext.jsx'));
});

after(async () => {
    if (vite) await vite.close();
});

const renderPlan = (projects) => renderToStaticMarkup(
    React.createElement(
        AuthContext.Provider,
        { value: { user: { username: 'test_stu', role: 'STUDENT' }, token: 'fake', isLoading: false, logout: () => {} } },
        React.createElement(
            ActiveProjectContext.Provider,
            { value: { activeProjectId: 99, setActiveProjectId: () => {}, projects, loading: false, refreshProjects: () => {} } },
            React.createElement(StaticRouter, { location: '/plan?tab=skill-gap' }, React.createElement(PlanWorkspace)),
        ),
    ),
);

describe('Known Errors Frontend Regressions', () => {
    it('Item 1: ProjectRecommendations shows "AI generation unavailable: provider not configured" and disables generate button when unconfigured', () => {
        const src = fs.readFileSync(path.join(process.cwd(), 'src', 'pages', 'ProjectRecommendations.jsx'), 'utf8');
        assert.match(src, /AI generation unavailable: provider not configured/);
        assert.match(src, /disabled=\{!isExternalAiAvailable && Boolean\(data\)\}/);
    });

    it('Item 6: PlanWorkspace computes Skill Fit % from scoreBreakdown.skillFitScore and shows assessment CTA when missing', () => {
        const htmlWithScore = renderPlan([
            {
                projectId: 99,
                title: 'Test IoT Project',
                scoreBreakdown: { skillFitScore: 20.0 },
                matchScore: 84,
                assessedSkillsMatch: [{ skillName: 'ESP32', assessed: true, assessedPercentage: 85 }],
                identifiedGaps: [],
            },
        ]);
        assert.match(htmlWithScore, /80%/);
        assert.match(htmlWithScore, /20\.0 \/ 25\.0 pts/);
        assert.match(htmlWithScore, /Verified \(85%\)/);

        const htmlMissing = renderPlan([
            {
                projectId: 99,
                title: 'Test Missing Assessment Project',
                matchScore: 50,
                identifiedGaps: [],
            },
        ]);
        assert.match(htmlMissing, /Complete the skill assessment to see this score/);
    });

    it('Item 7: StudentProfile displays assessment verification status honestly without auto-verifying declared skills', () => {
        const src = fs.readFileSync(path.join(process.cwd(), 'src', 'pages', 'StudentProfile.jsx'), 'utf8');
        assert.match(src, /entry\.verifiedByAssessment === true/);
        assert.match(src, /Unverified/);
    });

    it('Item 8: ProjectPlanningRoadmap syncs unmodified roadmap after effort recalculation and Workspace shows team & weekly hours', () => {
        const rmSrc = fs.readFileSync(path.join(process.cwd(), 'src', 'pages', 'ProjectPlanningRoadmap.jsx'), 'utf8');
        const wsSrc = fs.readFileSync(path.join(process.cwd(), 'src', 'pages', 'ActiveProjectWorkspace.jsx'), 'utf8');
        assert.match(rmSrc, /regenerateExisting:\s*true/);
        assert.match(wsSrc, /effort\?\.weeklyAvailabilityHours/);
        assert.match(wsSrc, /effort\?\.teamSize/);
    });

    it('Gemini AI error handling maps 503/429/401/403/NOT_CONFIGURED to friendly category messages without leaking secrets', () => {
        const busy = formatAiGenerationError({ errorCategory: 'PROVIDER_BUSY', errorDetail: 'HTTP 503 high demand' });
        assert.equal(busy.retryable, true);
        assert.match(busy.message, /AI provider is busy/i);
        assert.equal(busy.errorDetail, undefined);

        const quota = formatAiGenerationError({ errorCategory: 'QUOTA_EXCEEDED', errorDetail: 'HTTP 429 quota' });
        assert.equal(quota.retryable, true);
        assert.match(quota.message, /quota/i);
        assert.equal(quota.errorDetail, undefined);

        const auth = formatAiGenerationError({ errorCategory: 'AUTH_ERROR', errorDetail: 'raw secret detail' });
        assert.equal(auth.retryable, false);
        assert.match(auth.message, /authentication|configuration/i);
        assert.equal(auth.errorDetail, undefined);

        const unconfigured = formatAiGenerationError({ errorCategory: 'NOT_CONFIGURED' });
        assert.equal(unconfigured.retryable, false);
        assert.match(unconfigured.message, /provider not configured/i);

        const http503 = formatAiGenerationError(null, { response: { status: 503 } });
        assert.equal(http503.retryable, true);
        assert.match(http503.message, /AI provider is busy/i);
    });
});

