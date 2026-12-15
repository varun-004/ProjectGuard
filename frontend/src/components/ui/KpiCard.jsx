import React from 'react';
import Icon from './Icons';

const TONE_MAP = {
    primary: 'bg-accent-soft text-primary border-primary/20',
    violet: 'bg-violet-soft text-violet-text border-accent/25',
    success: 'bg-success-bg text-success-fg border-success/25',
    warning: 'bg-warning-bg text-warning-fg border-warning/25',
    danger: 'bg-danger-bg text-danger-fg border-danger/25',
    info: 'bg-info-bg text-info-fg border-info/25',
    neutral: 'bg-surface-secondary text-ink-secondary border-border',
};

/**
 * Enterprise KPI metric card. Renders real data values and optional verified delta only when supplied.
 */
export function KpiCard({
    label,
    value,
    sub,
    subtitle,
    icon = 'trendingUp',
    tone = 'primary',
    trend,
    trendTone = 'neutral',
    className = '',
}) {
    const iconCls = TONE_MAP[tone] || TONE_MAP.primary;
    const trendCls = TONE_MAP[trendTone] || TONE_MAP.neutral;
    const subText = sub ?? subtitle;

    return (
        <div
            className={`bg-surface rounded-card border border-border shadow-card p-5 flex items-start justify-between gap-3 min-w-0 transition-shadow duration-150 hover:shadow-elevated ${className}`}
        >
            <div className="min-w-0 flex-1">
                <p className="text-xs font-medium text-ink-secondary uppercase tracking-wider leading-snug break-words">
                    {label}
                </p>
                <p className="mt-2 text-2xl sm:text-[26px] font-bold tracking-tight text-ink-primary leading-none break-words tabular-nums">
                    {value ?? 'Not available'}
                </p>
                {subText && <p className="mt-1.5 text-sm sm:text-xs text-ink-muted-text leading-snug">{subText}</p>}
                {trend && (
                    <span className={`mt-2 inline-flex items-center gap-1 px-2 py-0.5 rounded-full border text-xs font-semibold ${trendCls}`}>
                        {trend}
                    </span>
                )}
            </div>
            {icon && (
                <div className={`h-10 w-10 rounded-control border flex items-center justify-center shrink-0 ${iconCls}`}>
                    <Icon name={icon} className="w-5 h-5" />
                </div>
            )}
        </div>
    );
}

export default KpiCard;

