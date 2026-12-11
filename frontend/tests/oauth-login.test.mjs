import { describe, it, before, after } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

const LOGIN_FILE = path.resolve('src/pages/Login.jsx');

describe('Item 3: Google OAuth URL Configuration', () => {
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
                    name: 'mock-router-oauth',
                    enforce: 'pre',
                    resolveId(id) {
                        if (id === 'react-router-dom') return '\0mock-router-oauth';
                    },
                    load(id) {
                        if (id === '\0mock-router-oauth') {
                            return `
                                import React from 'react';
                                export const Link = ({ to, children, ...rest }) => React.createElement('a', { href: to, ...rest }, children);
                                export const useNavigate = () => () => {};
                                export const useLocation = () => ({ search: '' });
                            `;
                        }
                    },
                },
            ],
        });
    });

    after(async () => {
        if (vite) await vite.close();
    });

    it('Login.jsx uses env configuration with port 8080 default and no hard-coded 58321', async () => {
        const source = fs.readFileSync(LOGIN_FILE, 'utf8');
        assert.equal(source.includes('58321'), false, 'Login.jsx must not hard-code port 58321');

        const loginMod = await vite.ssrLoadModule('/src/pages/Login.jsx');
        assert.equal(typeof loginMod.getGoogleOAuthUrl, 'function', 'Login.jsx must export getGoogleOAuthUrl');

        assert.equal(
            loginMod.getGoogleOAuthUrl({ VITE_API_BASE_URL: '/api' }),
            'http://localhost:8080/oauth2/authorization/google'
        );
        assert.equal(
            loginMod.getGoogleOAuthUrl({ VITE_API_BASE_URL: 'http://localhost:8081/api' }),
            'http://localhost:8081/oauth2/authorization/google'
        );
        assert.equal(
            loginMod.getGoogleOAuthUrl({
                VITE_OAUTH_BASE_URL: 'https://auth.example.com/',
                VITE_API_BASE_URL: 'http://localhost:8081/api',
            }),
            'https://auth.example.com/oauth2/authorization/google'
        );
    });

    it('renders Google sign-in anchor pointing to http://localhost:8080/oauth2/authorization/google by default', async () => {
        const loginMod = await vite.ssrLoadModule('/src/pages/Login.jsx');
        const { AuthContext } = await vite.ssrLoadModule('/src/context/AuthContext.jsx');
        const Login = loginMod.default;

        const html = renderToStaticMarkup(
            React.createElement(
                AuthContext.Provider,
                { value: { user: null, isLoading: false, login: async () => ({ success: true }) } },
                React.createElement(Login)
            )
        );

        assert.ok(
            html.includes('href="http://localhost:8080/oauth2/authorization/google"'),
            `Expected Google OAuth link with port 8080 in rendered HTML, got: ${html}`
        );
    });
});
