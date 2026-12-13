import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

let capturedNavigates = [];
let vite;

before(async () => {
    vite = await createServer({
        root: process.cwd(),
        server: { middlewareMode: true },
        appType: 'custom',
        logLevel: 'silent',
        ssr: { noExternal: ['react-router-dom'] },
        plugins: [
            {
                name: 'mock-router-rbac',
                enforce: 'pre',
                resolveId(id) {
                    if (id === 'react-router-dom') return '\0mock-router-rbac';
                },
                load(id) {
                    if (id === '\0mock-router-rbac') {
                        return `
                            export const Link = ({ to, children }) => null;
                            export const Navigate = (props) => {
                                globalThis.__PG_NAV__.push(props);
                                return null;
                            };
                            export const Outlet = () => 'OUTLET_RENDERED';
                        `;
                    }
                },
            },
        ],
    });
});

after(async () => {
    delete globalThis.__PG_NAV__;
    if (vite) await vite.close();
});

describe('Item 2: Role Protection & AdminDashboard Role Handling', () => {
    it('ProtectedRoute blocks STUDENT from ADMIN routes and blocks ADMIN from STUDENT-only routes', async () => {
        const { default: ProtectedRoute } = await vite.ssrLoadModule('/src/components/ProtectedRoute.jsx');
        const { AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx');

        // Student hitting admin-only route
        globalThis.__PG_NAV__ = [];
        const stuHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_stu', role: 'STUDENT' }, token: 't', isLoading: false } },
                React.createElement(ProtectedRoute, { allowedRoles: ['ADMIN', 'ROLE_ADMIN'] }),
            ),
        );
        assert.equal(stuHtml, '');
        assert.deepEqual(globalThis.__PG_NAV__, [{ to: '/dashboard', replace: true }]);

        // Admin hitting admin-only route succeeds
        globalThis.__PG_NAV__ = [];
        const admOkHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_adm', role: 'ADMIN' }, token: 't', isLoading: false } },
                React.createElement(ProtectedRoute, { allowedRoles: ['ADMIN', 'ROLE_ADMIN'] }),
            ),
        );
        assert.equal(admOkHtml, 'OUTLET_RENDERED');
        assert.equal(globalThis.__PG_NAV__.length, 0);

        // Admin hitting student-only route redirects sensibly to /admin
        globalThis.__PG_NAV__ = [];
        const admBlockedHtml = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_adm', role: 'ADMIN' }, token: 't', isLoading: false } },
                React.createElement(ProtectedRoute, { allowedRoles: ['STUDENT', 'ROLE_STUDENT'], redirectTo: '/admin' }),
            ),
        );
        assert.equal(admBlockedHtml, '');
        assert.deepEqual(globalThis.__PG_NAV__, [{ to: '/admin', replace: true }]);
    });

    it('AdminDashboard renders for user.role === "ADMIN" without redirecting to /dashboard', async () => {
        const { default: AdminDashboard } = await vite.ssrLoadModule('/src/pages/AdminDashboard.jsx');
        const { AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx');

        globalThis.__PG_NAV__ = [];
        const html = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: { username: 'test_adm', role: 'ADMIN' }, token: 't', isLoading: false } },
                React.createElement(AdminDashboard),
            ),
        );
        assert.equal(globalThis.__PG_NAV__.length, 0, 'ADMIN user must not be redirected away from AdminDashboard');
        assert.match(html, /Platform Overview/);
    });

    it('App.jsx guards all admin routes with allowedRoles', () => {
        const appSource = fs.readFileSync(path.join(process.cwd(), 'src', 'App.jsx'), 'utf8');
        for (const adminPath of ['/admin', '/admin/ml-dataset', '/ml-dataset', '/admin/ml-model', '/ml-model', '/admin/risks', '/admin/platform']) {
            assert.ok(appSource.includes(`"${adminPath}"`), `Expected route ${adminPath}`);
        }
        assert.match(appSource, /allowedRoles=\{\['ADMIN', 'ROLE_ADMIN'\]\}/);
        assert.match(appSource, /allowedRoles=\{\['STUDENT', 'ROLE_STUDENT'\]\}/);
    });
});

