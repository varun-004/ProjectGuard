import React, { useEffect, useId, useRef } from 'react';
import Icon from './Icons';

/**
 * Accessible slide-over Drawer constrained within max-w-[min(86vw,22rem)] so it never covers full phone width.
 */
export function Drawer({
    open = false,
    onClose,
    title = 'Panel',
    side = 'right',
    tone = 'light',
    ariaLabel,
    id,
    children,
    className = '',
}) {
    const titleId = useId();
    const drawerRef = useRef(null);
    const prevFocusRef = useRef(null);

    useEffect(() => {
        if (!open) return undefined;
        prevFocusRef.current = document.activeElement;
        drawerRef.current?.focus();

        const handleKeyDown = (e) => {
            if (e.key === 'Escape') {
                e.stopPropagation();
                onClose?.();
            }
        };
        document.addEventListener('keydown', handleKeyDown);
        return () => {
            document.removeEventListener('keydown', handleKeyDown);
            if (prevFocusRef.current && typeof prevFocusRef.current.focus === 'function') {
                prevFocusRef.current.focus();
            }
        };
    }, [open, onClose]);

    const isDark = tone === 'dark';

    return (
        <div
            hidden={!open}
            className={`fixed inset-0 z-50 flex ${side === 'left' ? 'justify-start' : 'justify-end'} bg-navy/50 backdrop-blur-xs print:hidden`}
            onMouseDown={(e) => {
                if (e.target === e.currentTarget) {
                    onClose?.();
                }
            }}
        >
            <div
                id={id}
                ref={drawerRef}
                role="dialog"
                aria-modal="true"
                aria-label={ariaLabel || title}
                aria-labelledby={!ariaLabel ? titleId : undefined}
                tabIndex={-1}
                className={`w-[min(86vw,22rem)] h-dvh flex flex-col overflow-y-auto overscroll-contain outline-none shadow-elevated transition-transform duration-150 ${
                    isDark
                        ? 'bg-sidebar text-ink-on-dark border-r border-sidebar-active'
                        : 'bg-surface text-ink-primary border-l border-border'
                } ${className}`}
            >
                <div
                    className={`px-4 py-3 border-b flex items-center justify-between gap-3 sticky top-0 z-10 ${
                        isDark ? 'bg-sidebar border-sidebar-hover' : 'bg-surface border-border'
                    }`}
                >
                    <span id={titleId} className={`font-semibold text-base ${isDark ? 'text-ink-on-dark' : 'text-ink-primary'}`}>
                        {title}
                    </span>
                    <button
                        type="button"
                        onClick={onClose}
                        aria-label="Close panel"
                        className={`inline-flex items-center justify-center min-w-[44px] min-h-[44px] -mr-2 rounded-control cursor-pointer transition-colors duration-150 ${
                            isDark
                                ? 'text-ink-secondary-on-dark hover:text-ink-on-dark hover:bg-sidebar-hover'
                                : 'text-ink-secondary hover:text-ink-primary hover:bg-surface-secondary'
                        }`}
                    >
                        <Icon name="x" className="w-5 h-5" />
                    </button>
                </div>
                <div className="flex-1 p-4">{children}</div>
            </div>
        </div>
    );
}

export default Drawer;

