import React, { useContext, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AuthContext } from '../context/AuthContext';
import { Card, Icon } from '../components/ui';

const OAuth2RedirectHandler = () => {
    const [searchParams] = useSearchParams();
    const navigate = useNavigate();
    const { googleLogin } = useContext(AuthContext);

    useEffect(() => {
        const token = searchParams.get('token');
        const username = searchParams.get('username');
        const role = searchParams.get('role');

        if (token && username && role) {
            googleLogin(token, username, role);
            navigate('/dashboard', { replace: true });
        } else {
            navigate('/login', { state: { error: 'Google login failed' }, replace: true });
        }
    }, [searchParams, navigate, googleLogin]);

    return (
        <div className="flex items-center justify-center min-h-[calc(100vh-8rem)]">
            <Card padding="lg" className="max-w-sm w-full text-center space-y-3">
                <div className="mx-auto w-10 h-10 rounded-full bg-accent-soft text-primary flex items-center justify-center">
                    <Icon name="refresh" className="w-5 h-5 animate-spin" />
                </div>
                <p className="text-base font-semibold text-ink-primary">Authenticating with Google...</p>
                <p className="text-xs text-ink-secondary">Completing secure sign-in and loading your workspace.</p>
            </Card>
        </div>
    );
};

export default OAuth2RedirectHandler;
