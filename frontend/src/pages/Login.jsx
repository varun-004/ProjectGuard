import React, { useContext, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { Button, Card, CardBody, Icon, Input, LogoMark } from '../components/ui';

export function getGoogleOAuthUrl(env = import.meta.env || {}) {
    const explicit = env.VITE_OAUTH_BASE_URL;
    if (explicit && explicit.trim()) {
        return `${explicit.trim().replace(/\/+$/, '')}/oauth2/authorization/google`;
    }
    const apiBase = env.VITE_API_BASE_URL;
    if (apiBase && /^https?:\/\//i.test(apiBase.trim())) {
        return `${apiBase.trim().replace(/\/api\/?$/i, '').replace(/\/+$/, '')}/oauth2/authorization/google`;
    }
    return 'http://localhost:8080/oauth2/authorization/google';
}

const Login = () => {
    const location = useLocation();
    const navigate = useNavigate();
    const { login, sessionExpired, clearSessionExpired } = useContext(AuthContext);

    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [error, setError] = useState(location.state?.error || '');
    const [infoMessage] = useState(location.state?.message || '');
    const [isSubmitting, setIsSubmitting] = useState(false);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError('');
        clearSessionExpired?.();
        setIsSubmitting(true);

        const result = await login(username, password);

        if (result.success) {
            navigate('/dashboard');
        } else {
            setError(result.message);
        }
        setIsSubmitting(false);
    };

    return (
        <div className="min-h-[calc(100vh-8rem)] flex items-center justify-center py-8 sm:py-12">
            <div className="w-full max-w-4xl grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
                {/* Editorial Brand Panel */}
                <div className="hidden lg:flex lg:col-span-5 rounded-panel bg-navy text-ink-on-dark p-8 border border-sidebar-active shadow-card flex-col justify-between">
                    <div className="space-y-5">
                        <div className="flex items-center gap-3">
                            <LogoMark className="w-9 h-9" />
                            <div>
                                <p className="text-base font-bold text-ink-on-dark leading-tight">ProjectGuard</p>
                                <p className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark">
                                    Project Intelligence
                                </p>
                            </div>
                        </div>
                        <h2 className="text-2xl font-bold tracking-tight text-ink-on-dark leading-snug">
                            Structured project execution from selection through viva defense.
                        </h2>
                        <ul className="space-y-3 text-sm text-ink-secondary-on-dark">
                            <li className="flex items-start gap-2.5">
                                <Icon name="checkCircle" className="w-4 h-4 text-success shrink-0 mt-0.5" />
                                <span>Skill-calibrated recommendations and explicit feasibility checks.</span>
                            </li>
                            <li className="flex items-start gap-2.5">
                                <Icon name="shield" className="w-4 h-4 text-accent shrink-0 mt-0.5" />
                                <span>Live milestone execution, effort logging, and early risk alerts.</span>
                            </li>
                            <li className="flex items-start gap-2.5">
                                <Icon name="fileCheck" className="w-4 h-4 text-info shrink-0 mt-0.5" />
                                <span>Requirements traceability matrix and verified readiness reporting.</span>
                            </li>
                        </ul>
                    </div>
                    <p className="text-xs text-ink-secondary-on-dark border-t border-sidebar-hover pt-4">
                        Protected by JWT session verification and role-based route access control.
                    </p>
                </div>

                {/* Auth Form Card */}
                <Card className="lg:col-span-7 rounded-panel shadow-elevated border-border">
                    <CardBody className="p-6 sm:p-8 space-y-6">
                        <div className="space-y-1.5">
                            <div className="flex items-center gap-2.5 lg:hidden mb-2">
                                <LogoMark className="w-8 h-8" />
                                <span className="text-base font-bold text-ink-primary">ProjectGuard</span>
                            </div>
                            <h1 className="text-2xl sm:text-3xl font-bold text-ink-primary tracking-tight">
                                Welcome Back
                            </h1>
                            <p className="text-sm text-ink-secondary">
                                Login to ProjectGuard to access your workspace
                            </p>
                        </div>

                        {sessionExpired && (
                            <div
                                className="bg-warning-bg border border-warning/30 text-warning-fg px-4 py-3 rounded-control text-sm font-medium flex items-start justify-between gap-2.5"
                                role="alert"
                            >
                                <span className="flex items-start gap-2">
                                    <Icon name="alertTriangle" className="w-4 h-4 shrink-0 mt-0.5" />
                                    <span>Your session has expired. Please sign in again.</span>
                                </span>
                                <button
                                    type="button"
                                    onClick={() => clearSessionExpired?.()}
                                    aria-label="Dismiss session notice"
                                    className="text-warning-fg hover:opacity-80 cursor-pointer shrink-0"
                                >
                                    <Icon name="x" className="w-4 h-4" />
                                </button>
                            </div>
                        )}

                        {infoMessage && (
                            <div
                                className="bg-success-bg border border-success/30 text-success-fg px-4 py-3 rounded-control text-sm font-medium flex items-start gap-2.5"
                                role="status"
                            >
                                <Icon name="checkCircle" className="w-4 h-4 shrink-0 mt-0.5" />
                                <span>{infoMessage}</span>
                            </div>
                        )}

                        {error && (
                            <div
                                className="bg-danger-bg border border-danger/30 text-danger-fg px-4 py-3 rounded-control text-sm font-medium flex items-start gap-2.5"
                                role="alert"
                            >
                                <Icon name="alertCircle" className="w-4 h-4 shrink-0 mt-0.5" />
                                <span>{error}</span>
                            </div>
                        )}

                        <form className="space-y-4" onSubmit={handleSubmit}>
                            <Input
                                id="username"
                                name="username"
                                label="Username"
                                type="text"
                                autoComplete="username"
                                autoCapitalize="none"
                                autoCorrect="off"
                                spellCheck={false}
                                required
                                value={username}
                                onChange={(e) => setUsername(e.target.value)}
                                placeholder="Enter your username"
                            />

                            <Input
                                id="password"
                                name="password"
                                label="Password"
                                type={showPassword ? 'text' : 'password'}
                                autoComplete="current-password"
                                required
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                placeholder="Enter your password"
                                rightAdornment={
                                    <button
                                        type="button"
                                        onClick={() => setShowPassword(!showPassword)}
                                        className="px-3 min-h-[44px] min-w-[44px] inline-flex items-center justify-center text-sm sm:text-xs font-medium text-ink-secondary hover:text-ink-primary cursor-pointer"
                                        aria-label={showPassword ? 'Hide password' : 'Show password'}
                                    >
                                        {showPassword ? 'Hide' : 'Show'}
                                    </button>
                                }
                            />

                            <Button
                                type="submit"
                                loading={isSubmitting}
                                variant="primary"
                                size="lg"
                                className="w-full"
                            >
                                {isSubmitting ? 'Logging in...' : 'Login'}
                            </Button>
                        </form>

                        <div className="space-y-4">
                            <div className="relative">
                                <div className="absolute inset-0 flex items-center" aria-hidden="true">
                                    <div className="w-full border-t border-divider" />
                                </div>
                                <div className="relative flex justify-center text-xs uppercase tracking-wider">
                                    <span className="px-2.5 bg-surface text-ink-muted-text font-medium">
                                        Or continue with
                                    </span>
                                </div>
                            </div>

                            <a
                                href={getGoogleOAuthUrl()}
                                className="w-full inline-flex justify-center items-center min-h-[44px] py-2.5 px-4 border border-input-border rounded-control shadow-card bg-surface text-sm font-medium text-ink-primary hover:bg-surface-secondary transition-colors"
                            >
                                <svg className="w-5 h-5 mr-2 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
                                    <path
                                        d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                                        fill="#4285F4"
                                    />
                                    <path
                                        d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                                        fill="#34A853"
                                    />
                                    <path
                                        d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
                                        fill="#FBBC05"
                                    />
                                    <path
                                        d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
                                        fill="#EA4335"
                                    />
                                </svg>
                                Google
                            </a>
                        </div>

                        <p className="text-center text-sm text-ink-secondary">
                            Don&apos;t have an account?{' '}
                            <Link to="/register" className="font-semibold text-primary hover:text-violet-text hover:underline">
                                Register here
                            </Link>
                        </p>
                    </CardBody>
                </Card>
            </div>
        </div>
    );
};

export default Login;
