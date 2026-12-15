import React, { useRef } from 'react';
import Icon from './Icons';

export function Tabs({
    tabs = [],
    activeKey,
    onChange,
    ariaLabel = 'Section tabs',
    variant = 'underline',
    className = '',
}) {
    const tabRefs = useRef([]);

    const handleKeyDown = (e, index) => {
        if (!tabs.length) return;
        let nextIdx = null;
        if (e.key === 'ArrowRight') {
            nextIdx = (index + 1) % tabs.length;
        } else if (e.key === 'ArrowLeft') {
            nextIdx = (index - 1 + tabs.length) % tabs.length;
        } else if (e.key === 'Home') {
            nextIdx = 0;
        } else if (e.key === 'End') {
            nextIdx = tabs.length - 1;
        }
        if (nextIdx !== null) {
            e.preventDefault();
            const target = tabs[nextIdx];
            if (target && !target.disabled) {
                onChange?.(target.key);
                tabRefs.current[nextIdx]?.focus();
            }
        }
    };

    const isPill = variant === 'pills';

    return (
        <div
            role="tablist"
            aria-label={ariaLabel}
            className={
                isPill
                    ? `inline-flex flex-wrap max-w-full min-w-0 gap-1.5 p-1 bg-surface-subtle rounded-card border border-border print:hidden ${className}`
                    : `flex max-w-full min-w-0 border-b border-border overflow-x-auto [scroll-snap-type:inline_proximity] gap-1 text-sm font-semibold print:hidden ${className}`
            }
        >
            {tabs.map((tab, idx) => {
                const isSelected = activeKey === tab.key;
                return (
                    <button
                        key={tab.key}
                        ref={(el) => {
                            tabRefs.current[idx] = el;
                        }}
                        type="button"
                        role="tab"
                        aria-selected={isSelected}
                        tabIndex={isSelected ? 0 : -1}
                        disabled={tab.disabled}
                        onClick={() => onChange?.(tab.key)}
                        onKeyDown={(e) => handleKeyDown(e, idx)}
                        className={
                            isPill
                                ? `inline-flex items-center gap-1.5 min-h-[44px] sm:min-h-[38px] px-3 py-1.5 rounded-control text-sm sm:text-xs font-semibold transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer focus-visible:outline-2 focus-visible:outline-primary ${
                                      isSelected
                                          ? 'bg-surface text-primary shadow-card'
                                          : 'text-ink-secondary hover:text-ink-primary hover:bg-surface/70'
                                  }`
                                : `inline-flex items-center gap-2 min-h-[44px] pb-3 pt-2 px-3.5 border-b-2 transition-colors duration-150 whitespace-nowrap shrink-0 snap-start cursor-pointer focus-visible:outline-2 focus-visible:outline-primary ${
                                      isSelected
                                          ? 'border-primary text-primary'
                                          : 'border-transparent text-ink-secondary hover:text-ink-primary hover:border-border-strong'
                                  }`
                        }
                    >
                        {tab.icon && <Icon name={tab.icon} className="w-4 h-4" />}
                        <span>{tab.label}</span>
                        {tab.count !== undefined && (
                            <span
                                className={`px-1.5 py-0.2 rounded-full text-xs font-semibold ${
                                    isSelected ? 'bg-accent-soft text-primary' : 'bg-surface-secondary text-ink-secondary'
                                }`}
                            >
                                {tab.count}
                            </span>
                        )}
                    </button>
                );
            })}
        </div>
    );
}

export default Tabs;
