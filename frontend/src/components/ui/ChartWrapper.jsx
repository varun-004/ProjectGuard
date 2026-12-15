import React from 'react';
import Card, { CardHeader, CardTitle, CardDescription, CardBody } from './Card';
import { EmptyState, UnavailableState } from './States';

const BAR_TONE_CLASSES = {
    primary: 'bg-primary',
    accent: 'bg-accent',
    violet: 'bg-accent',
    success: 'bg-success',
    warning: 'bg-warning',
    danger: 'bg-danger',
    info: 'bg-info',
    neutral: 'bg-ink-muted',
};

const clampPercent = (val) => {
    const num = Number(val);
    if (!Number.isFinite(num)) return 0;
    return Math.max(0, Math.min(100, num));
};

/**
 * Unified container for data visualizations, gauges, progress distributions, and timelines.
 * Supports either custom children or declarative distribution rows via `items` / `data`.
 */
export function ChartWrapper({
    title,
    subtitle,
    actions,
    items,
    data,
    valueSuffix = '',
    legend,
    empty = false,
    emptyTitle = 'No data available yet',
    emptyDescription,
    emptyText,
    unavailable = false,
    unavailableTitle = 'Visualization unavailable',
    unavailableDescription = 'Insufficient data to display this chart yet.',
    ariaLabel,
    className = '',
    children,
}) {
    const rows = Array.isArray(items) ? items : Array.isArray(data) ? data : null;
    const isEmpty = empty || (!unavailable && !children && (!rows || rows.length === 0));
    const resolvedEmptyDescription = emptyDescription ?? emptyText;

    return (
        <Card className={className}>
            {(title || subtitle || actions) && (
                <CardHeader actions={actions}>
                    {title && <CardTitle>{title}</CardTitle>}
                    {subtitle && <CardDescription>{subtitle}</CardDescription>}
                </CardHeader>
            )}
            <CardBody>
                {unavailable ? (
                    <UnavailableState
                        title={unavailableTitle}
                        message={unavailableDescription}
                    />
                ) : isEmpty ? (
                    <EmptyState
                        icon="trendingUp"
                        title={emptyTitle}
                        description={resolvedEmptyDescription}
                        className="shadow-none border-0 p-4"
                    />
                ) : (
                    <div role="region" aria-label={ariaLabel || title || 'Data visualization'} className="min-w-0 space-y-4">
                        {children}
                        {!children && rows && (
                            <div className="space-y-3">
                                {rows.map((row, idx) => {
                                    const barPct = clampPercent(typeof row.pct === 'number' ? row.pct : row.value);
                                    const displayText = row.text != null
                                        ? row.text
                                        : row.value != null
                                            ? `${row.value}${valueSuffix}`
                                            : 'Not available';
                                    const barTone = BAR_TONE_CLASSES[row.tone] || BAR_TONE_CLASSES.primary;

                                    return (
                                        <div key={row.key || row.label || idx} className="space-y-1.5 min-w-0">
                                            <div className="flex flex-wrap items-baseline justify-between gap-2 text-sm sm:text-xs">
                                                <span className="font-semibold text-ink-primary break-words">{row.label}</span>
                                                <span className="font-medium text-ink-secondary tabular-nums shrink-0">{displayText}</span>
                                            </div>
                                            <div
                                                className="h-2 bg-surface-subtle rounded-full overflow-hidden border border-border/60"
                                                role="progressbar"
                                                aria-label={row.label}
                                                aria-valuenow={Math.round(barPct)}
                                                aria-valuemin={0}
                                                aria-valuemax={100}
                                            >
                                                <div
                                                    className={`h-full rounded-full transition-[width] duration-300 ${barTone}`}
                                                    style={{ width: `${barPct}%` }}
                                                />
                                            </div>
                                        </div>
                                    );
                                })}
                            </div>
                        )}
                        {Array.isArray(legend) && legend.length > 0 && (
                            <div className="flex flex-wrap items-center gap-3 pt-2 border-t border-divider text-xs text-ink-secondary">
                                {legend.map((item, idx) => (
                                    <span key={idx} className="inline-flex items-center gap-1.5">
                                        <span className={`w-2.5 h-2.5 rounded-full shrink-0 ${item.colorClass || 'bg-primary'}`} aria-hidden="true" />
                                        <span>{item.label}</span>
                                    </span>
                                ))}
                            </div>
                        )}
                    </div>
                )}
            </CardBody>
        </Card>
    );
}

export default ChartWrapper;
