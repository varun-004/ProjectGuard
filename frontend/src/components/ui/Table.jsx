import React from 'react';

/**
 * Shared accessible, responsive data table primitive.
 */
export function Table({
    ariaLabel = 'Data table',
    caption,
    stackOnMobile = false,
    className = '',
    children,
}) {
    return (
        <div
            tabIndex={0}
            role="region"
            aria-label={ariaLabel}
            className={`pg-table-wrapper w-full min-w-0 max-w-full rounded-card border border-border bg-surface shadow-card focus-visible:outline-2 focus-visible:outline-primary ${
                stackOnMobile ? 'pg-table-stackable' : ''
            } ${className}`}
        >
            <table className="w-full text-left text-sm border-collapse">
                {caption && <caption className="sr-only">{caption}</caption>}
                {children}
            </table>
        </div>
    );
}

export function TableHead({ className = '', children }) {
    return (
        <thead
            className={`bg-surface-secondary border-b border-border text-sm sm:text-xs font-semibold uppercase tracking-wide text-ink-secondary ${className}`}
        >
            {children}
        </thead>
    );
}

export function TableBody({ className = '', children }) {
    return <tbody className={`divide-y divide-divider ${className}`}>{children}</tbody>;
}

export function TableRow({ className = '', children, ...props }) {
    return (
        <tr className={`hover:bg-surface-secondary transition-colors duration-150 ${className}`} {...props}>
            {children}
        </tr>
    );
}

export function TableHeader({ className = '', scope = 'col', children, ...props }) {
    return (
        <th scope={scope} className={`px-4 py-3 font-semibold text-ink-secondary whitespace-nowrap ${className}`} {...props}>
            {children}
        </th>
    );
}

export function TableCell({ label, className = '', children, ...props }) {
    return (
        <td
            data-label={label || undefined}
            className={`px-4 py-3 text-ink-primary align-top break-words ${className}`}
            {...props}
        >
            {children}
        </td>
    );
}

export default Table;
