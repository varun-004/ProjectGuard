import React from 'react';
import Badge from './Badge';
import Icon from './Icons';

export function PageHeader({
    eyebrow,
    icon,
    title,
    description,
    badge,
    actions,
    className = '',
}) {
    return (
        <header
            className={`bg-surface rounded-card border border-border shadow-card p-5 sm:p-6 flex flex-col lg:flex-row lg:items-center justify-between gap-4 min-w-0 print:border-0 print:shadow-none print:p-0 ${className}`}
        >
            <div className="min-w-0 flex-1 space-y-1.5">
                {(eyebrow || badge) && (
                    <div className="flex flex-wrap items-center gap-2">
                        {eyebrow && (
                            <span className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-violet-text">
                                {icon && <Icon name={icon} className="w-3.5 h-3.5 shrink-0" />}
                                {eyebrow}
                            </span>
                        )}
                        {badge && <Badge variant={badge.variant || 'neutral'} size="sm">{badge.label}</Badge>}
                    </div>
                )}
                <h1 className="text-2xl sm:text-[30px] font-bold tracking-tight leading-tight text-ink-primary flex items-start sm:items-center gap-3 break-words">
                    {!eyebrow && icon && (
                        <span className="inline-flex items-center justify-center w-9 h-9 rounded-control bg-accent-soft text-primary border border-primary/20 shrink-0">
                            <Icon name={icon} className="w-5 h-5" />
                        </span>
                    )}
                    <span className="min-w-0 break-words">{title}</span>
                </h1>
                {description && <p className="text-sm sm:text-[15px] text-ink-secondary max-w-3xl leading-relaxed break-words">{description}</p>}
            </div>
            {actions && <div className="min-w-0 max-w-full w-full lg:w-auto lg:max-w-sm lg:shrink-0">{actions}</div>}
        </header>
    );
}

export default PageHeader;
