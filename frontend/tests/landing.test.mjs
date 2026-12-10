import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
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
    it('renders hero, primary CTAs with correct hrefs, all required sections, and minimal "/" navbar when logged out', () => {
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
        assert.match(html, /<a[^>]*href="\/login"[^>]*>Login<\/a>/);
        assert.match(html, /<a[^>]*href="\/register"[^>]*>Register<\/a>/);

        // Hero section & CTAs
        const h1Matches = html.match(/<h1\b[^>]*>/g) || [];
        assert.equal(h1Matches.length, 1, 'Expected exactly one h1 on the landing page');
        assert.match(html, /<h1\b[^>]*>ProjectGuard<\/h1>/);
        assert.match(html, /Plan, track, and defend a final-year project/i);
        assert.match(html, /<a[^>]*href="\/register"[^>]*>Create account<\/a>/);
        assert.match(html, /<a[^>]*href="\/login"[^>]*>Log in<\/a>/);

        // Problem & 7 stages
        assert.match(html, /Choosing a feasible project/);
        assert.match(html, /Planning and tracking it/);
        assert.match(html, /Being ready for the viva/);
        for (const stage of ['Set up', 'Choose', 'Plan', 'Build', 'Control', 'Verify', 'Defend']) {
            assert.match(html, new RegExp(stage));
        }

        // Honest by design, roles, tech stack & footer
        assert.match(html, /Honest by Design/);
        assert.match(html, /training pending/i);
        assert.match(html, /50/);
        assert.match(html, /For Students and Evaluators/);
        assert.match(html, /Students/);
        assert.match(html, /Evaluators &amp; Administrators/);
        assert.match(html, /React/);
        assert.match(html, /Spring Boot/);
        assert.match(html, /MySQL/);
        assert.match(html, /FastAPI \+ scikit-learn/);
        assert.match(html, /ProjectGuard, MCA final-year project/);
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
});
