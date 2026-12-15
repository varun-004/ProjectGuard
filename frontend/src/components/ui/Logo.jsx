import React from 'react';

/**
 * Original ProjectGuard geometric shield-prism mark.
 */
export function LogoMark({ className = 'w-8 h-8' }) {
    return (
        <svg
            viewBox="0 0 32 32"
            fill="none"
            className={`shrink-0 ${className}`}
            aria-hidden="true"
        >
            <rect width="32" height="32" rx="8" fill="var(--color-navy)" />
            <path
                d="M16 5L24.5 8.5V15.2C24.5 20.4 20.8 24.8 16 26.8C11.2 24.8 7.5 20.4 7.5 15.2V8.5L16 5Z"
                fill="var(--color-primary)"
            />
            <path
                d="M16 5L24.5 8.5V15.2C24.5 17.6 23.7 19.9 22.4 21.8L16 14.8V5Z"
                fill="var(--color-accent)"
                fillOpacity="0.85"
            />
            <path
                d="M12.2 15.8L14.8 18.4L20.1 13.1"
                stroke="var(--color-ink-on-dark)"
                strokeWidth="2.1"
                strokeLinecap="round"
                strokeLinejoin="round"
            />
        </svg>
    );
}

/**
 * Original ProjectGuard constellation-shield SVG emblem for dark brand surfaces (footer / hero).
 */
export function FooterBrandMark({ className = 'w-10 h-10' }) {
    return (
        <svg
            viewBox="0 0 44 44"
            fill="none"
            className={`shrink-0 ${className}`}
            aria-hidden="true"
        >
            <rect
                x="1"
                y="1"
                width="42"
                height="42"
                rx="11"
                fill="var(--color-sidebar-hover)"
                stroke="var(--color-sidebar-active)"
                strokeWidth="1.5"
            />
            <path
                d="M22 7.5L33.5 12.2V21.4C33.5 28.4 28.6 34.3 22 36.8C15.4 34.3 10.5 28.4 10.5 21.4V12.2L22 7.5Z"
                fill="var(--color-primary)"
                fillOpacity="0.9"
            />
            <path
                d="M22 7.5L33.5 12.2V21.4C33.5 24.6 32.5 27.6 30.7 30.1L22 20.6V7.5Z"
                fill="var(--color-accent)"
                fillOpacity="0.82"
            />
            <path
                d="M16 22L20.5 26.5L28 17.5"
                stroke="var(--color-ink-on-dark)"
                strokeWidth="2.2"
                strokeLinecap="round"
                strokeLinejoin="round"
            />
            <circle cx="16" cy="22" r="1.8" fill="var(--color-ink-on-dark)" />
            <circle cx="20.5" cy="26.5" r="1.8" fill="var(--color-ink-on-dark)" />
            <circle cx="28" cy="17.5" r="2" fill="var(--color-brand-200)" />
        </svg>
    );
}

export function Logo({ collapsed = false, theme = 'light', className = '' }) {
    const titleColor = theme === 'dark' ? 'text-ink-on-dark' : 'text-ink-primary';
    const subColor = theme === 'dark' ? 'text-ink-secondary-on-dark' : 'text-ink-secondary';

    return (
        <span className={`inline-flex items-center gap-2.5 min-w-0 ${className}`}>
            <LogoMark className="w-8 h-8" />
            {!collapsed && (
                <span className="flex flex-col leading-tight min-w-0">
                    <span className={`text-base font-bold tracking-tight whitespace-nowrap ${titleColor}`}>
                        ProjectGuard
                    </span>
                    <span className={`text-[11px] font-medium tracking-wide uppercase whitespace-nowrap ${subColor}`}>
                        Project Intelligence
                    </span>
                </span>
            )}
        </span>
    );
}

export default Logo;
