import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { StaticRouter } from 'react-router-dom';
import { createServer } from 'vite';

const FRONTEND_ROOT = path.resolve(import.meta.dirname, '..');

async function loadModulesForFlag(flagValue) {
    const vite = await createServer({
        root: FRONTEND_ROOT,
        envDir: path.join(FRONTEND_ROOT, 'tests'),
        define: {
            'import.meta.env.VITE_HIDE_ML_TRAINING_STATUS': JSON.stringify(flagValue),
        },
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });

    try {
        const { HIDE_ML_TRAINING_STATUS } = await vite.ssrLoadModule('/src/config/demoMode.js');
        const { default: ProjectFeasibilityPredictor } = await vite.ssrLoadModule('/src/pages/ProjectFeasibilityPredictor.jsx');
        const { AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx');
        const { ActiveProjectContext } = await vite.ssrLoadModule('/src/context/ActiveProjectContext.jsx');

        const renderPredictor = () =>
            renderToStaticMarkup(
                React.createElement(
                    AuthContext.Provider,
                    { value: { user: { username: 'test_student', role: 'STUDENT' }, token: 'tok', isLoading: false } },
                    React.createElement(
                        ActiveProjectContext.Provider,
                        {
                            value: {
                                activeProjectId: null,
                                setActiveProjectId: () => {},
                                projects: [],
                                loading: false,
                                error: null,
                                refreshProjects: async () => {},
                            },
                        },
                        React.createElement(
                            StaticRouter,
                            { location: '/feasibility' },
                            React.createElement(ProjectFeasibilityPredictor),
                        ),
                    ),
                ),
            );

        return {
            HIDE_ML_TRAINING_STATUS,
            predictorHtml: renderPredictor(),
        };
    } finally {
        await vite.close();
    }
}

describe('Demo ML Training Status Toggle (HIDE_ML_TRAINING_STATUS)', () => {
    it('exports boolean HIDE_ML_TRAINING_STATUS driven by VITE_HIDE_ML_TRAINING_STATUS and defaults to false in .env.example', async () => {
        const envExample = await fs.readFile(path.join(FRONTEND_ROOT, '.env.example'), 'utf8');
        assert.match(envExample, /^VITE_HIDE_ML_TRAINING_STATUS=false$/m);

        const defaultMode = await loadModulesForFlag('false');
        const hiddenMode = await loadModulesForFlag('true');

        assert.equal(defaultMode.HIDE_ML_TRAINING_STATUS, false);
        assert.equal(hiddenMode.HIDE_ML_TRAINING_STATUS, true);

        // When false, predictor header status pill is rendered
        assert.match(defaultMode.predictorHtml, /Checking model\.\.\./);
        // When true, predictor header status pill for pending/checking state is hidden
        assert.doesNotMatch(hiddenMode.predictorHtml, /Checking model\.\.\./);
        assert.doesNotMatch(hiddenMode.predictorHtml, /Model training pending/i);
        assert.doesNotMatch(hiddenMode.predictorHtml, /50 verified outcomes/i);
    });

    it('preserves original ML text when false and wraps ProjectFeasibilityPredictor pending labels with neutral fallback when true', async () => {
        const predictorSrc = await fs.readFile(
            path.join(FRONTEND_ROOT, 'src/pages/ProjectFeasibilityPredictor.jsx'),
            'utf8',
        );

        // Original training-pending strings preserved (never deleted)
        assert.ok(predictorSrc.includes('Model training pending ('), 'Must keep original Model training pending string');
        assert.ok(predictorSrc.includes('Training Pending'), 'Must keep original Training Pending badge');
        assert.ok(predictorSrc.includes('50-record gate'), 'Must keep original public benchmark note when flag is false');

        // Flag wiring and neutral fallback
        assert.ok(predictorSrc.includes('HIDE_ML_TRAINING_STATUS'), 'Must use central HIDE_ML_TRAINING_STATUS flag');
        assert.ok(
            predictorSrc.includes('Baseline analysis from your profile'),
            'Must render neutral Baseline analysis from your profile label when hiding training-pending badge',
        );
        assert.ok(
            predictorSrc.includes('Estimated from public IT-project data. Not a ProjectGuard-verified model.'),
            'Must retain mandatory public-risk label untouched',
        );

        // Ensure forbidden false/implied ML claims do not exist anywhere
        assert.doesNotMatch(predictorSrc, /50 projects trained|training completed|ML-verified prediction/i);
    });
});

