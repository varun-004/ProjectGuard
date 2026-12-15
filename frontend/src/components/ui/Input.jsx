import React, { useId } from 'react';

const CONTROL_BASE =
    'w-full min-h-[44px] sm:min-h-[40px] px-3 py-2 text-base sm:text-sm text-ink-primary bg-surface border rounded-control transition-colors duration-150 placeholder:text-ink-muted-text disabled:bg-surface-secondary disabled:text-ink-secondary disabled:cursor-not-allowed focus-visible:outline-2 focus-visible:outline-offset-0 focus-visible:outline-primary';

export function Input({
    label,
    id: providedId,
    error,
    hint,
    required = false,
    rightAdornment = null,
    className = '',
    containerClassName = '',
    ...props
}) {
    const autoId = useId();
    const id = providedId || autoId;
    const errorId = `${id}-error`;
    const hintId = `${id}-hint`;
    const describedBy = [error ? errorId : null, hint ? hintId : null].filter(Boolean).join(' ') || undefined;

    return (
        <div className={containerClassName}>
            {label && (
                <label htmlFor={id} className="block text-sm sm:text-[13px] font-medium text-ink-primary mb-1.5">
                    {label}
                    {required && <span className="text-danger-fg ml-0.5" aria-hidden="true">*</span>}
                </label>
            )}
            <div className="relative flex items-center">
                <input
                    id={id}
                    required={required}
                    aria-invalid={error ? true : undefined}
                    aria-describedby={describedBy}
                    className={`${CONTROL_BASE} ${error ? 'border-danger bg-danger-bg/40' : 'border-input-border hover:border-ink-muted'} ${rightAdornment ? 'pr-16' : ''} ${className}`}
                    {...props}
                />
                {rightAdornment && (
                    <div className="absolute right-1.5 inset-y-0 flex items-center">
                        {rightAdornment}
                    </div>
                )}
            </div>
            {hint && !error && (
                <p id={hintId} className="mt-1 text-sm sm:text-xs text-ink-muted-text">
                    {hint}
                </p>
            )}
            {error && (
                <p id={errorId} role="alert" className="mt-1 text-sm sm:text-xs font-medium text-danger-fg">
                    {error}
                </p>
            )}
        </div>
    );
}

export function Textarea({
    label,
    id: providedId,
    error,
    hint,
    required = false,
    rows = 3,
    className = '',
    containerClassName = '',
    ...props
}) {
    const autoId = useId();
    const id = providedId || autoId;
    const errorId = `${id}-error`;
    const hintId = `${id}-hint`;
    const describedBy = [error ? errorId : null, hint ? hintId : null].filter(Boolean).join(' ') || undefined;

    return (
        <div className={containerClassName}>
            {label && (
                <label htmlFor={id} className="block text-sm sm:text-[13px] font-medium text-ink-primary mb-1.5">
                    {label}
                    {required && <span className="text-danger-fg ml-0.5" aria-hidden="true">*</span>}
                </label>
            )}
            <textarea
                id={id}
                rows={rows}
                required={required}
                aria-invalid={error ? true : undefined}
                aria-describedby={describedBy}
                className={`${CONTROL_BASE} ${error ? 'border-danger bg-danger-bg/40' : 'border-input-border hover:border-ink-muted'} ${className}`}
                {...props}
            />
            {hint && !error && (
                <p id={hintId} className="mt-1 text-sm sm:text-xs text-ink-muted-text">
                    {hint}
                </p>
            )}
            {error && (
                <p id={errorId} role="alert" className="mt-1 text-sm sm:text-xs font-medium text-danger-fg">
                    {error}
                </p>
            )}
        </div>
    );
}

export function Select({
    label,
    id: providedId,
    error,
    hint,
    required = false,
    className = '',
    containerClassName = '',
    children,
    ...props
}) {
    const autoId = useId();
    const id = providedId || autoId;
    const errorId = `${id}-error`;
    const hintId = `${id}-hint`;
    const describedBy = [error ? errorId : null, hint ? hintId : null].filter(Boolean).join(' ') || undefined;

    return (
        <div className={containerClassName}>
            {label && (
                <label htmlFor={id} className="block text-sm sm:text-[13px] font-medium text-ink-primary mb-1.5">
                    {label}
                    {required && <span className="text-danger-fg ml-0.5" aria-hidden="true">*</span>}
                </label>
            )}
            <select
                id={id}
                required={required}
                aria-invalid={error ? true : undefined}
                aria-describedby={describedBy}
                className={`${CONTROL_BASE} ${error ? 'border-danger bg-danger-bg/40' : 'border-input-border hover:border-ink-muted'} ${className}`}
                {...props}
            >
                {children}
            </select>
            {hint && !error && (
                <p id={hintId} className="mt-1 text-sm sm:text-xs text-ink-muted-text">
                    {hint}
                </p>
            )}
            {error && (
                <p id={errorId} role="alert" className="mt-1 text-sm sm:text-xs font-medium text-danger-fg">
                    {error}
                </p>
            )}
        </div>
    );
}

export default Input;
