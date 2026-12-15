import React, { useContext, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { Button, Card, CardBody, Icon, Input, LogoMark } from '../components/ui';

const Register = () => {
    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [error, setError] = useState('');
    const [isSubmitting, setIsSubmitting] = useState(false);

    const { register } = useContext(AuthContext);
    const navigate = useNavigate();

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError('');

        if (username.trim().length < 3) {
            setError('Username must be at least 3 characters long.');
            return;
        }
        if (password.length < 8) {
            setError('Password must be at least 8 characters long.');
            return;
        }

        setIsSubmitting(true);
        const result = await register(username.trim(), email.trim(), password);

        if (result.success) {
            navigate('/login', { state: { message: 'Registration successful! Please login.' } });
        } else {
            setError(result.message);
        }
        setIsSubmitting(false);
    };

    return (
        <div className="min-h-[calc(100vh-8rem)] flex items-center justify-center py-8 sm:py-12">
            <div className="w-full max-w-4xl grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
                {/* Editorial Onboarding Panel */}
                <div className="hidden lg:flex lg:col-span-5 rounded-panel bg-navy text-ink-on-dark p-8 border border-sidebar-active shadow-card flex-col justify-between">
                    <div className="space-y-5">
                        <div className="flex items-center gap-3">
                            <LogoMark className="w-9 h-9" />
                            <div>
                                <p className="text-base font-bold text-ink-on-dark leading-tight">ProjectGuard</p>
                                <p className="text-[11px] uppercase tracking-wider text-ink-secondary-on-dark">
                                    Student Onboarding
                                </p>
                            </div>
                        </div>
                        <h2 className="text-2xl font-bold tracking-tight text-ink-on-dark leading-snug">
                            Build a defensible engineering project from day one.
                        </h2>
                        <ul className="space-y-3 text-sm text-ink-secondary-on-dark">
                            <li className="flex items-start gap-2.5">
                                <Icon name="user" className="w-4 h-4 text-accent shrink-0 mt-0.5" />
                                <span>Set up your academic profile and assessed skill inventory.</span>
                            </li>
                            <li className="flex items-start gap-2.5">
                                <Icon name="sparkles" className="w-4 h-4 text-success shrink-0 mt-0.5" />
                                <span>Compare ranked project options matched to your team capacity.</span>
                            </li>
                            <li className="flex items-start gap-2.5">
                                <Icon name="graduationCap" className="w-4 h-4 text-info shrink-0 mt-0.5" />
                                <span>Generate tailored viva defense questions and export readiness reports.</span>
                            </li>
                        </ul>
                    </div>
                    <p className="text-xs text-ink-secondary-on-dark border-t border-sidebar-hover pt-4">
                        Your workspace keeps every milestone, risk entry, and traceability link organized.
                    </p>
                </div>

                {/* Registration Form Card */}
                <Card className="lg:col-span-7 rounded-panel shadow-elevated border-border">
                    <CardBody className="p-6 sm:p-8 space-y-6">
                        <div className="space-y-1.5">
                            <div className="flex items-center gap-2.5 lg:hidden mb-2">
                                <LogoMark className="w-8 h-8" />
                                <span className="text-base font-bold text-ink-primary">ProjectGuard</span>
                            </div>
                            <h1 className="text-2xl sm:text-3xl font-bold text-ink-primary tracking-tight">
                                Create Account
                            </h1>
                            <p className="text-sm text-ink-secondary">
                                Join ProjectGuard to plan, track, and defend your final-year project
                            </p>
                        </div>

                        {error && (
                            <div
                                className="bg-danger-bg border border-danger/30 text-danger-fg px-4 py-3 rounded-control text-sm font-medium flex items-start gap-2.5"
                                role="alert"
                            >
                                <Icon name="alertTriangle" className="w-4 h-4 shrink-0 mt-0.5" />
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
                                placeholder="Choose a username"
                                hint="At least 3 characters."
                            />

                            <Input
                                id="email"
                                name="email"
                                label="Email Address"
                                type="email"
                                autoComplete="email"
                                required
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                placeholder="you@example.com"
                            />

                            <Input
                                id="password"
                                name="password"
                                label="Password"
                                type={showPassword ? 'text' : 'password'}
                                autoComplete="new-password"
                                required
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                placeholder="Create a strong password"
                                hint="At least 8 characters."
                                rightAdornment={
                                    <button
                                        type="button"
                                        onClick={() => setShowPassword(!showPassword)}
                                        aria-label={showPassword ? 'Hide password' : 'Show password'}
                                        className="px-3 min-h-[44px] min-w-[44px] inline-flex items-center justify-center text-sm sm:text-xs font-medium text-ink-secondary hover:text-ink-primary cursor-pointer"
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
                                {isSubmitting ? 'Creating Account...' : 'Register'}
                            </Button>
                        </form>

                        <p className="text-center text-sm text-ink-secondary">
                            Already have an account?{' '}
                            <Link
                                to="/login"
                                className="font-semibold text-primary hover:text-violet-text hover:underline rounded-control"
                            >
                                Login here
                            </Link>
                        </p>
                    </CardBody>
                </Card>
            </div>
        </div>
    );
};

export default Register;
