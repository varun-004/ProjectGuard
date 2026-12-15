import React from 'react';
import { Button, Card, Icon } from './ui';

class ErrorBoundary extends React.Component {
    constructor(props) {
        super(props);
        this.state = { hasError: false, message: '' };
    }

    static getDerivedStateFromError(error) {
        return {
            hasError: true,
            message: error?.message || 'An unexpected rendering error occurred.',
        };
    }

    componentDidCatch(error, info) {
        console.error('ErrorBoundary caught render error:', error, info?.componentStack);
    }

    handleReload = () => {
        window.location.reload();
    };

    render() {
        if (this.state.hasError) {
            return (
                <div className="min-h-screen bg-surface-muted flex items-center justify-center p-4">
                    <Card padding="lg" className="max-w-md w-full text-center space-y-4">
                        <div className="mx-auto w-12 h-12 rounded-full bg-danger-bg border border-danger/25 text-danger flex items-center justify-center">
                            <Icon name="alertCircle" className="w-6 h-6" />
                        </div>
                        <div className="space-y-1.5">
                            <h1 className="text-xl font-bold text-ink-primary">Something went wrong</h1>
                            <p className="text-sm text-ink-secondary leading-relaxed">
                                The page encountered an unexpected issue. Reload the application to restore your session safely.
                            </p>
                        </div>
                        <div className="pt-1 flex justify-center">
                            <Button variant="primary" size="md" onClick={this.handleReload}>
                                <Icon name="refresh" className="w-4 h-4" />
                                <span>Reload</span>
                            </Button>
                        </div>
                    </Card>
                </div>
            );
        }

        return this.props.children;
    }
}

export default ErrorBoundary;

