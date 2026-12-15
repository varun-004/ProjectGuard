import React from 'react';
import Icon from './Icons';

const STATUS_STYLES = {
    success: {
        wrap: 'bg-success-bg text-success-fg border-success/25',
        dot: 'bg-success',
        icon: 'checkCircle',
    },
    warning: {
        wrap: 'bg-warning-bg text-warning-fg border-warning/25',
        dot: 'bg-warning',
        icon: 'alertTriangle',
    },
    danger: {
        wrap: 'bg-danger-bg text-danger-fg border-danger/25',
        dot: 'bg-danger',
        icon: 'alertCircle',
    },
    info: {
        wrap: 'bg-info-bg text-info-fg border-info/25',
        dot: 'bg-info',
        icon: 'info',
    },
    neutral: {
        wrap: 'bg-surface-secondary text-ink-secondary border-border',
        dot: 'bg-ink-muted',
        icon: 'clock',
    },
};

/**
 * Accessible status indicator combining icon, dot, and visible text (never color alone).
 */
export function StatusIndicator({ status = 'neutral', label, icon, showDot = true, className = '' }) {
    const cfg = STATUS_STYLES[status] || STATUS_STYLES.neutral;
    return (
        <span
            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border text-xs font-semibold max-w-full whitespace-normal leading-snug ${cfg.wrap} ${className}`}
        >
            {showDot && <span className={`w-1.5 h-1.5 rounded-full shrink-0 ${cfg.dot}`} aria-hidden="true" />}
            <Icon name={icon || cfg.icon} className="w-3.5 h-3.5 shrink-0" />
            <span>{label}</span>
        </span>
    );
}

export default StatusIndicator;

