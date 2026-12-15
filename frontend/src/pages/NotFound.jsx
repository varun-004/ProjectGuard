import React, { useContext } from 'react';
import { Link } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { Card, Icon, buttonClasses } from '../components/ui';

export default function NotFound() {
    const auth = useContext(AuthContext);
    const user = auth?.user;
    const isAdmin = user?.role === 'ADMIN' || user?.role === 'ROLE_ADMIN';
    const homeTo = user ? (isAdmin ? '/admin' : '/dashboard') : '/';
    const homeLabel = user ? (isAdmin ? 'Go to Admin Dashboard' : 'Go to Dashboard') : 'Back to Home';

    return (
        <div className="py-12 flex items-center justify-center">
            <Card padding="lg" className="max-w-lg w-full text-center space-y-5">
                <div className="mx-auto w-12 h-12 rounded-full bg-accent-soft border border-primary/20 text-primary flex items-center justify-center">
                    <Icon name="compass" className="w-6 h-6" />
                </div>
                <div className="space-y-2">
                    <p className="text-xs font-semibold uppercase tracking-wider text-violet-text">404 · Page not found</p>
                    <h1 className="text-2xl sm:text-[28px] font-bold tracking-tight text-ink-primary">
                        We couldn&apos;t find that route
                    </h1>
                    <p className="text-sm text-ink-secondary leading-relaxed">
                        The link may be outdated or you may not have access to this view. Return to your workspace to continue.
                    </p>
                </div>
                <div className="flex flex-wrap items-center justify-center gap-3 pt-1">
                    <Link to={homeTo} className={buttonClasses({ variant: 'primary', size: 'md' })}>
                        <span>{homeLabel}</span>
                        <Icon name="arrowRight" className="w-4 h-4" />
                    </Link>
                    {!user && (
                        <Link to="/login" className={buttonClasses({ variant: 'outline', size: 'md' })}>
                            Sign in
                        </Link>
                    )}
                </div>
            </Card>
        </div>
    );
}

