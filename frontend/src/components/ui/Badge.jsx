import React from 'react';
import Icon from './Icons';

const BADGE_VARIANTS = {
    neutral: 'bg-surface-secondary text-ink-secondary border-border',
    primary: 'bg-accent-soft text-primary border-primary/20',
    violet: 'bg-violet-soft text-violet-text border-accent/25',
    success: 'bg-success-bg text-success-fg border-success/25',
    warning: 'bg-warning-bg text-warning-fg border-warning/25',
    danger: 'bg-danger-bg text-danger-fg border-danger/25',
    info: 'bg-info-bg text-info-fg border-info/25',
};

const BADGE_SIZES = {
    sm: 'px-2 py-0.5 text-xs gap-1',
    md: 'px-2.5 py-1 text-xs gap-1.5',
};

export function Badge({
    variant = 'neutral',
    size = 'md',
    icon,
    className = '',
    children,
    ...props
}) {
    return (
        <span
            className={`inline-flex items-center font-medium rounded-full border max-w-full whitespace-normal text-left leading-snug ${
                BADGE_VARIANTS[variant] || BADGE_VARIANTS.neutral
            } ${BADGE_SIZES[size] || BADGE_SIZES.md} ${className}`}
            {...props}
        >
            {icon && <Icon name={icon} className="w-3.5 h-3.5 shrink-0" />}
            {children}
        </span>
    );
}

export default Badge;
