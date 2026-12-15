import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { StaticRouter } from 'react-router-dom';
import { createServer } from 'vite';

let vite;
let Landing;
let Navbar;
let AuthContext;

before(async () => {
    vite = await createServer({
        root: process.cwd(),
        envDir: path.join(process.cwd(), 'tests'),
        define: {
            'import.meta.env.VITE_HIDE_ML_TRAINING_STATUS': JSON.stringify('false'),
        },
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
    });

    ({ default: Landing } = await vite.ssrLoadModule('/src/pages/Landing.jsx'));
    ({ default: Navbar } = await vite.ssrLoadModule('/src/components/Navbar.jsx'));
    ({ AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx'));
});

after(async () => {
    if (vite) {
        await vite.close();
    }
});

describe('Public Landing Page ("/")', () => {
    it('renders dark hero, primary CTAs, all 10 required sections, disclaimers, and landing navbar when logged out', async () => {
        const authValue = {
            user: null,
            token: null,
            isLoading: false,
            logout: () => {},
        };

        const html = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: authValue },
                React.createElement(
                    StaticRouter,
                    { location: '/' },
                    React.createElement(
                        React.Fragment,
                        null,
                        React.createElement(Navbar),
                        React.createElement(Landing),
                    ),
                ),
            ),
        );

        // Minimal logged-out Navbar on "/"
        assert.match(html, /href="\/"[^>]*>.*ProjectGuard/s);
        assert.match(html, /<a[^>]*href="\/login"[^>]*>Sign In<\/a>/);
        assert.match(html, /<a[^>]*href="\/register"[^>]*>Get Started<\/a>/);

        // Dark Hero section & CTAs
        const h1Matches = html.match(/<h1\b[^>]*>/g) || [];
        assert.equal(h1Matches.length, 1, 'Expected exactly one h1 on the landing page');
        assert.match(html, /Turn Project Ideas Into Executable, Risk-Aware Projects\./);
        assert.match(html, /<a[^>]*href="\/register"[^>]*>Get Started<\/a>/);
        assert.match(html, /<a[^>]*href="\/login"[^>]*>Sign In<\/a>/);

        // Problem/solution & 5 workflow stages
        assert.match(html, /Feasible Project Choice/);
        assert.match(html, /Skill Gaps/);
        assert.match(html, /Unclear Timelines/);
        assert.match(html, /Hidden Risks/);
        assert.match(html, /Progress Tracking/);
        for (const stage of ['GET STARTED', 'PROJECTS', 'PLAN', 'BUILD', 'FINISH']) {
            assert.match(html, new RegExp(stage));
        }

        // Showcase real screenshots & label
        assert.match(html, /Demo workspace: sample test data/);
        assert.match(html, /\/screenshots\/dashboard\.png/);

        // Honest intelligence, verbatim public-data disclaimer, roles, CTA & footer
        assert.match(html, /How the Intelligence Works/);
        assert.match(html, /Estimated from public IT-project data\. Not a ProjectGuard-verified model\./);
        assert.match(html, /training pending/i);
        assert.match(html, /50/);
        assert.match(html, /Students &amp; Project Teams/);
        assert.match(html, /Administrators &amp; Evaluators/);
        assert.match(html, /Plan With Clarity\. Build With Confidence\./);
        assert.match(html, /React/);
        assert.match(html, /Spring Boot/);
        assert.match(html, /MySQL/);
        assert.match(html, /FastAPI \+ scikit-learn/);
        assert.match(html, /ProjectGuard – Intelligent Project Planning &amp; Risk Analysis\./);
        assert.match(html, /© 2026 ProjectGuard\. All rights reserved\./);
        const footerMatch = html.match(/<footer[\s\S]*?<\/footer>/);
        assert.ok(footerMatch, 'Expected landing footer markup');
        assert.doesNotMatch(footerMatch[0], /\bMCA\b|Atria|college|university|student|academic project/i);

        // Zero hard-coded hex colors in Landing or neural components
        for (const rel of ['src/pages/Landing.jsx', 'src/components/landing/HeroNeuralStaticFallback.jsx', 'src/components/landing/HeroNeuralVisual.jsx']) {
            const src = await fs.readFile(path.join(process.cwd(), rel), 'utf8');
            assert.doesNotMatch(src, /#[0-9a-fA-F]{3,8}\b/, `${rel} must use design tokens instead of hard-coded hex`);
        }
    });

    it('renders nothing while auth state is loading (no flash)', () => {
        const authValue = {
            user: null,
            token: null,
            isLoading: true,
            logout: () => {},
        };

        const landingHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: authValue },
                React.createElement(StaticRouter, { location: '/' }, React.createElement(Landing)),
            ),
        );

        assert.equal(landingHtml, '');
    });

    it('redirects logged-in users away from "/" to "/dashboard"', async () => {
        const authValue = {
            user: { username: 'student_test', role: 'STUDENT' },
            token: 'jwt-token',
            isLoading: false,
            logout: () => {},
        };

        let capturedRedirect = null;
        const redirectCaptureVite = await createServer({
            root: process.cwd(),
            server: { middlewareMode: true },
            appType: 'custom',
            logLevel: 'silent',
            ssr: { noExternal: ['react-router-dom'] },
            plugins: [
                {
                    name: 'capture-navigate',
                    enforce: 'pre',
                    resolveId(id) {
                        if (id === 'react-router-dom') return '\0mock-router';
                    },
                    load(id) {
                        if (id === '\0mock-router') {
                            return `
                                export const Link = ({ to, children, ...rest }) => null;
                                export const Navigate = (props) => {
                                    globalThis.__PG_CAPTURED_NAVIGATE__ = props;
                                    return null;
                                };
                            `;
                        }
                    },
                },
            ],
        });

        try {
            globalThis.__PG_CAPTURED_NAVIGATE__ = null;
            const { default: MockedLanding } = await redirectCaptureVite.ssrLoadModule('/src/pages/Landing.jsx');
            const { AuthContext: MockedAuthContext } = await redirectCaptureVite.ssrLoadModule('/src/context/AuthContext.jsx');

            const html = renderToStaticMarkup(
                React.createElement(
                    MockedAuthContext.Provider,
                    { value: authValue },
                    React.createElement(MockedLanding),
                ),
            );
            capturedRedirect = globalThis.__PG_CAPTURED_NAVIGATE__;

            assert.equal(html, '', 'Logged-in visitor must not render landing markup');
            assert.deepEqual(capturedRedirect, { to: '/dashboard', replace: true });
        } finally {
            delete globalThis.__PG_CAPTURED_NAVIGATE__;
            await redirectCaptureVite.close();
        }
    });

    it('hides Honest by Design ML training text when VITE_HIDE_ML_TRAINING_STATUS is true while keeping other sections intact', async () => {
        const hiddenModeVite = await createServer({
            root: process.cwd(),
            envDir: path.join(process.cwd(), 'tests'),
            define: {
                'import.meta.env.VITE_HIDE_ML_TRAINING_STATUS': JSON.stringify('true'),
            },
            server: { middlewareMode: true },
            appType: 'custom',
            logLevel: 'silent',
        });

        try {
            const { default: HiddenLanding } = await hiddenModeVite.ssrLoadModule('/src/pages/Landing.jsx');
            const { AuthContext: HiddenAuthContext } = await hiddenModeVite.ssrLoadModule('/src/context/AuthContext.jsx');

            const authValue = {
                user: null,
                token: null,
                isLoading: false,
                logout: () => {},
            };

            const html = renderToStaticMarkup(
                React.createElement(
                    HiddenAuthContext.Provider,
                    { value: authValue },
                    React.createElement(StaticRouter, { location: '/' }, React.createElement(HiddenLanding)),
                ),
            );

            assert.doesNotMatch(html, /Honest by Design/);
            assert.doesNotMatch(html, /training pending/i);
            assert.doesNotMatch(html, /50 validated/i);
            assert.doesNotMatch(html, /50 projects trained|training completed|ML-verified prediction/i);
            assert.match(html, /Turn Project Ideas Into Executable, Risk-Aware Projects\./);
            assert.match(html, /Estimated from public IT-project data\. Not a ProjectGuard-verified model\./);
            assert.match(html, /ProjectGuard – Intelligent Project Planning &amp; Risk Analysis\./);
        } finally {
            await hiddenModeVite.close();
        }
    });
});
