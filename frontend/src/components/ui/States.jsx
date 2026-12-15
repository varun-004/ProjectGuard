import React from 'react';
import { Link } from 'react-router-dom';
import Button, { buttonClasses } from './Button';
import Icon from './Icons';

export function EmptyState({
    icon = 'folderOpen',
    title = 'Nothing here yet',
    description,
    actionLabel,
    actionTo,
    onAction,
    className = '',
}) {
    return (
        <div
            className={`bg-surface rounded-card border border-border p-8 text-center shadow-card space-y-3 ${className}`}
        >
            <div className="mx-auto w-11 h-11 rounded-full bg-surface-secondary border border-border text-ink-secondary flex items-center justify-center">
                <Icon name={icon} className="w-5 h-5" />
            </div>
            <h3 className="text-base font-semibold text-ink-primary">{title}</h3>
            {description && <p className="text-sm text-ink-secondary max-w-md mx-auto leading-relaxed">{description}</p>}
            {actionLabel && (actionTo || onAction) && (
                <div className="pt-1">
                    {actionTo ? (
                        <Link to={actionTo} className={buttonClasses({ variant: 'primary', size: 'sm' })}>
                            <span>{actionLabel}</span>
                            <Icon name="arrowRight" className="w-3.5 h-3.5" />
                        </Link>
                    ) : (
                        <Button variant="primary" size="sm" onClick={onAction}>
                            {actionLabel}
                        </Button>
                    )}
                </div>
            )}
        </div>
    );
}

export function ErrorState({
    title = 'Unable to load data',
    message = 'Something went wrong while contacting the server.',
    onRetry,
    retryLabel = 'Try again',
    className = '',
}) {
    return (
        <div
            role="alert"
            className={`bg-danger-bg rounded-card border border-danger/30 p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${className}`}
        >
            <div className="flex items-start gap-3 min-w-0">
                <div className="p-2 rounded-control bg-surface border border-danger/25 text-danger shrink-0">
                    <Icon name="alertCircle" className="w-5 h-5" />
                </div>
                <div className="min-w-0">
                    <h3 className="text-sm font-semibold text-danger-fg">{title}</h3>
                    <p className="text-sm text-danger-fg/90 mt-0.5 leading-relaxed break-words">{message}</p>
                </div>
            </div>
            {onRetry && (
                <Button variant="danger-outline" size="sm" onClick={onRetry} className="shrink-0 self-start sm:self-center">
                    <Icon name="refresh" className="w-3.5 h-3.5" />
                    <span>{retryLabel}</span>
                </Button>
            )}
        </div>
    );
}

export function UnavailableState({
    title = 'Not available',
    message = 'No verified record or endpoint response is available yet.',
    tone = 'neutral',
    className = '',
}) {
    const toneClasses =
        tone === 'warning'
            ? 'bg-warning-bg border-warning/30 text-warning-fg'
            : 'bg-surface-secondary border-border text-ink-secondary';

    return (
        <div className={`rounded-card border p-4 sm:p-5 flex items-start gap-3 min-w-0 ${toneClasses} ${className}`}>
            <Icon name={tone === 'warning' ? 'alertTriangle' : 'info'} className={`w-5 h-5 mt-0.5 shrink-0 ${tone === 'warning' ? 'text-warning' : 'text-info'}`} />
            <div className="min-w-0">
                <p className="text-sm font-semibold text-ink-primary">{title}</p>
                {message && <p className="text-sm mt-0.5 leading-relaxed break-words">{message}</p>}
            </div>
        </div>
    );
}
