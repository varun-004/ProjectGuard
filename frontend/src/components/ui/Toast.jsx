import React, { createContext, useCallback, useContext, useState } from 'react';
import Icon from './Icons';

const ToastContext = createContext(null);

const TONE_MAP = {
    success: {
        wrap: 'bg-success-bg border-success/30 text-success-fg',
        icon: 'checkCircle',
    },
    warning: {
        wrap: 'bg-warning-bg border-warning/30 text-warning-fg',
        icon: 'alertTriangle',
    },
    danger: {
        wrap: 'bg-danger-bg border-danger/30 text-danger-fg',
        icon: 'alertCircle',
    },
    info: {
        wrap: 'bg-info-bg border-info/30 text-info-fg',
        icon: 'info',
    },
};

export function Toast({ tone = 'info', title, message, onDismiss, className = '' }) {
    const cfg = TONE_MAP[tone] || TONE_MAP.info;
    return (
        <div
            role={tone === 'danger' ? 'alert' : 'status'}
            className={`rounded-card border p-3.5 shadow-elevated flex items-start justify-between gap-3 max-w-sm w-full animate-in ${cfg.wrap} ${className}`}
        >
            <div className="flex items-start gap-2.5 min-w-0">
                <Icon name={cfg.icon} className="w-4 h-4 mt-0.5 shrink-0" />
                <div className="min-w-0 text-sm">
                    {title && <p className="font-semibold leading-snug">{title}</p>}
                    {message && <p className="text-sm sm:text-xs opacity-95 mt-0.5 break-words">{message}</p>}
                </div>
            </div>
            {onDismiss && (
                <button
                    type="button"
                    onClick={onDismiss}
                    aria-label="Dismiss notification"
                    className="inline-flex items-center justify-center min-w-[32px] min-h-[32px] rounded-control hover:bg-black/5 cursor-pointer shrink-0"
                >
                    <Icon name="x" className="w-4 h-4" />
                </button>
            )}
        </div>
    );
}

export function ToastProvider({ children }) {
    const [toasts, setToasts] = useState([]);

    const dismissToast = useCallback((id) => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
    }, []);

    const pushToast = useCallback(({ tone = 'info', title, message, durationMs = 4500 }) => {
        const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
        setToasts((prev) => [...prev.slice(-3), { id, tone, title, message }]);
        if (durationMs > 0) {
            setTimeout(() => dismissToast(id), durationMs);
        }
        return id;
    }, [dismissToast]);

    return (
        <ToastContext.Provider value={{ pushToast, dismissToast }}>
            {children}
            <div
                aria-live="polite"
                className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-[calc(100vw-2rem)] print:hidden pointer-events-none"
            >
                {toasts.map((t) => (
                    <div key={t.id} className="pointer-events-auto">
                        <Toast tone={t.tone} title={t.title} message={t.message} onDismiss={() => dismissToast(t.id)} />
                    </div>
                ))}
            </div>
        </ToastContext.Provider>
    );
}

export function useToast() {
    return useContext(ToastContext) || { pushToast: () => {}, dismissToast: () => {} };
}

export default Toast;

