import React from 'react';

export function Card({ children, className = '', padding = 'none', hover = false, ...props }) {
    const padMap = {
        none: '',
        sm: 'p-4 sm:p-5',
        md: 'p-5 sm:p-6',
        lg: 'p-6 sm:p-8',
    };
    return (
        <div
            className={`bg-surface rounded-card border border-border shadow-card min-w-0 transition-shadow duration-150 ${
                hover ? 'hover:shadow-elevated hover:border-border-strong' : ''
            } ${padMap[padding] ?? ''} ${className}`}
            {...props}
        >
            {children}
        </div>
    );
}

export function CardHeader({ children, className = '', actions }) {
    return (
        <div className={`px-5 py-4 border-b border-divider flex flex-wrap items-center justify-between gap-3 ${className}`}>
            <div className="min-w-0 flex-1">{children}</div>
            {actions && <div className="flex flex-wrap items-center gap-2 min-w-0 max-w-full">{actions}</div>}
        </div>
    );
}

export function CardTitle({ children, as: Tag = 'h2', className = '' }) {
    return <Tag className={`text-base sm:text-[17px] font-semibold text-ink-primary tracking-tight break-words ${className}`}>{children}</Tag>;
}

export function CardDescription({ children, className = '' }) {
    return <p className={`text-sm text-ink-secondary mt-0.5 leading-relaxed ${className}`}>{children}</p>;
}

export function CardBody({ children, className = '' }) {
    return <div className={`p-5 sm:p-6 min-w-0 ${className}`}>{children}</div>;
}

export function CardFooter({ children, className = '' }) {
    return (
        <div className={`px-5 py-3.5 bg-surface-secondary border-t border-divider rounded-b-card ${className}`}>
            {children}
        </div>
    );
}

export default Card;
