import React from 'react';

export function Skeleton({ className = 'h-4 w-full' }) {
    return <div aria-hidden="true" className={`animate-pulse rounded-control bg-surface-subtle ${className}`} />;
}

export function SkeletonCard({ lines = 3, className = '' }) {
    return (
        <div
            aria-hidden="true"
            className={`bg-surface rounded-card border border-border p-5 shadow-card space-y-3 ${className}`}
        >
            <Skeleton className="h-5 w-1/3" />
            <div className="space-y-2">
                {Array.from({ length: lines }).map((_, idx) => (
                    <Skeleton key={idx} className={`h-3.5 ${idx === lines - 1 ? 'w-2/3' : 'w-full'}`} />
                ))}
            </div>
        </div>
    );
}

export function SkeletonTable({ rows = 4, cols = 4, className = '' }) {
    return (
        <div
            aria-hidden="true"
            className={`bg-surface rounded-card border border-border p-5 shadow-card space-y-3 ${className}`}
        >
            <Skeleton className="h-5 w-1/4" />
            <div className="space-y-2.5 pt-2">
                {Array.from({ length: rows }).map((_, rIdx) => (
                    <div key={rIdx} className="grid gap-3" style={{ gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))` }}>
                        {Array.from({ length: cols }).map((_, cIdx) => (
                            <Skeleton key={cIdx} className="h-4 w-full" />
                        ))}
                    </div>
                ))}
            </div>
        </div>
    );
}

export default Skeleton;
