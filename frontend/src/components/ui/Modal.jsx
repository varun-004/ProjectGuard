import React, { useEffect, useId, useRef } from 'react';
import Button from './Button';
import Icon from './Icons';

const SIZE_MAP = {
    sm: 'max-w-md',
    md: 'max-w-lg',
    lg: 'max-w-2xl',
    xl: 'max-w-4xl',
};

export function Modal({
    open = false,
    onClose,
    title,
    description,
    size = 'md',
    children,
    footer,
    className = '',
}) {
    const titleId = useId();
    const dialogRef = useRef(null);
    const previousFocusRef = useRef(null);

    useEffect(() => {
        if (!open) return undefined;
        previousFocusRef.current = document.activeElement;
        dialogRef.current?.focus();

        const handleKeyDown = (e) => {
            if (e.key === 'Escape') {
                e.stopPropagation();
                onClose?.();
            }
        };
        document.addEventListener('keydown', handleKeyDown);
        return () => {
            document.removeEventListener('keydown', handleKeyDown);
            if (previousFocusRef.current && typeof previousFocusRef.current.focus === 'function') {
                previousFocusRef.current.focus();
            }
        };
    }, [open, onClose]);

    if (!open) return null;

    return (
        <div
            className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-navy/50 backdrop-blur-xs overflow-y-auto print:hidden"
            onMouseDown={(e) => {
                if (e.target === e.currentTarget) {
                    onClose?.();
                }
            }}
        >
            <div
                ref={dialogRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={title ? titleId : undefined}
                tabIndex={-1}
                className={`w-full max-w-[calc(100vw-2rem)] ${SIZE_MAP[size] || SIZE_MAP.md} bg-surface rounded-panel border border-border shadow-elevated overflow-hidden outline-none overscroll-contain ${className}`}
            >
                <div className="px-5 py-4 border-b border-divider flex items-start justify-between gap-4">
                    <div className="min-w-0">
                        {title && (
                            <h2 id={titleId} className="text-base sm:text-lg font-semibold text-ink-primary break-words">
                                {title}
                            </h2>
                        )}
                        {description && <p className="text-sm text-ink-secondary mt-0.5 break-words">{description}</p>}
                    </div>
                    {onClose && (
                        <button
                            type="button"
                            onClick={onClose}
                            aria-label="Close dialog"
                            className="inline-flex items-center justify-center min-w-[44px] min-h-[44px] -mr-2 -mt-2 rounded-control text-ink-secondary hover:text-ink-primary hover:bg-surface-secondary transition-colors duration-150 cursor-pointer shrink-0"
                        >
                            <Icon name="x" className="w-4 h-4" />
                        </button>
                    )}
                </div>

                <div className="p-5 max-h-[75vh] overflow-y-auto">{children}</div>

                {footer && (
                    <div className="px-5 py-3.5 bg-surface-secondary border-t border-divider flex flex-wrap items-center justify-end gap-2">
                        {footer}
                    </div>
                )}
            </div>
        </div>
    );
}

export function ConfirmDialog({
    open,
    onClose,
    onConfirm,
    title = 'Confirm action',
    description,
    confirmLabel = 'Confirm',
    cancelLabel = 'Cancel',
    variant = 'danger',
    loading = false,
}) {
    return (
        <Modal
            open={open}
            onClose={onClose}
            title={title}
            size="sm"
            footer={
                <>
                    <Button variant="outline" size="sm" autoFocus onClick={onClose} disabled={loading}>
                        {cancelLabel}
                    </Button>
                    <Button variant={variant} size="sm" onClick={onConfirm} loading={loading}>
                        {confirmLabel}
                    </Button>
                </>
            }
        >
            <p className="text-sm text-ink-secondary leading-relaxed">{description}</p>
        </Modal>
    );
}

export default Modal;
