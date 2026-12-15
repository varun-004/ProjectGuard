import React from 'react';

const VARIANT_CLASSES = {
    primary: 'bg-primary text-ink-on-dark border border-primary hover:bg-primary-hover shadow-card',
    accent: 'bg-accent text-ink-on-dark border border-accent hover:bg-accent-hover shadow-card',
    secondary: 'bg-surface text-ink-primary border border-border-strong hover:bg-surface-secondary shadow-card',
    outline: 'bg-surface text-ink-secondary border border-border-strong hover:bg-surface-secondary hover:text-ink-primary shadow-card',
    ghost: 'bg-transparent text-ink-secondary border border-transparent hover:bg-surface-subtle hover:text-ink-primary',
    danger: 'bg-danger-fg text-ink-on-dark border border-danger-fg hover:opacity-95 shadow-card',
    'danger-outline': 'bg-surface text-danger-fg border border-danger/35 hover:bg-danger-bg',
};

const SIZE_CLASSES = {
    sm: 'min-h-[44px] sm:min-h-[36px] px-3 py-2 sm:py-1.5 text-sm sm:text-[13px] gap-1.5 rounded-control',
    md: 'min-h-[44px] sm:min-h-[40px] px-4 py-2 text-sm gap-2 rounded-control',
    lg: 'min-h-[46px] px-5 py-2.5 text-sm gap-2 rounded-card',
};

export function buttonClasses({ variant = 'primary', size = 'md', className = '' } = {}) {
    return [
        'inline-flex items-center justify-center font-semibold transition-colors duration-150 cursor-pointer',
        'active:scale-[0.99]',
        'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary',
        'disabled:opacity-50 disabled:cursor-not-allowed max-w-full whitespace-normal sm:whitespace-nowrap text-center leading-snug',
        VARIANT_CLASSES[variant] || VARIANT_CLASSES.primary,
        SIZE_CLASSES[size] || SIZE_CLASSES.md,
        className,
    ]
        .filter(Boolean)
        .join(' ');
}

export const Button = React.forwardRef(function Button(
    {
        variant = 'primary',
        size = 'md',
        loading = false,
        disabled = false,
        type = 'button',
        className = '',
        children,
        ...props
    },
    ref,
) {
    return (
        <button
            ref={ref}
            type={type}
            disabled={disabled || loading}
            aria-busy={loading || undefined}
            className={buttonClasses({ variant, size, className })}
            {...props}
        >
            {loading && (
                <svg
                    className="w-4 h-4 animate-spin shrink-0"
                    viewBox="0 0 24 24"
                    fill="none"
                    aria-hidden="true"
                >
                    <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="3" />
                    <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v3a5 5 0 00-5 5H4z" />
                </svg>
            )}
            {children}
        </button>
    );
});

export default Button;
