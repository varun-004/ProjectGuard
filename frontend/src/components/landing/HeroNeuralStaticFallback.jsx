import React from 'react';

const NODES = [
    // Cluster 1: Project Intelligence (left)
    { id: 'i1', x: 78, y: 98, r: 5.5, fill: 'var(--color-accent)' },
    { id: 'i2', x: 112, y: 158, r: 6.5, fill: 'var(--color-ink-on-dark)' },
    { id: 'i3', x: 74, y: 224, r: 5, fill: 'var(--color-brand-200)' },
    // Cluster 2: Engineering Planning (center)
    { id: 'p1', x: 196, y: 78, r: 6, fill: 'var(--color-primary)' },
    { id: 'p2', x: 222, y: 146, r: 8, fill: 'var(--color-accent)' },
    { id: 'p3', x: 186, y: 212, r: 6, fill: 'var(--color-ink-on-dark)' },
    { id: 'p4', x: 256, y: 248, r: 5, fill: 'var(--color-brand-200)' },
    // Cluster 3: Risk & Readiness Gate (right)
    { id: 'r1', x: 342, y: 96, r: 6.5, fill: 'var(--color-ink-on-dark)' },
    { id: 'r2', x: 374, y: 164, r: 7.5, fill: 'var(--color-accent)' },
    { id: 'r3', x: 336, y: 228, r: 5.5, fill: 'var(--color-info)' },
];

const EDGES = [
    ['i1', 'p1'], ['i1', 'p2'], ['i2', 'p1'], ['i2', 'p2'], ['i2', 'p3'],
    ['i3', 'p3'], ['i3', 'p4'], ['p1', 'p2'], ['p2', 'p3'], ['p3', 'p4'],
    ['p1', 'r1'], ['p2', 'r1'], ['p2', 'r2'], ['p3', 'r2'], ['p3', 'r3'],
    ['p4', 'r3'], ['r1', 'r2'], ['r2', 'r3'],
];

const NODE_MAP = Object.fromEntries(NODES.map((n) => [n.id, n]));

/**
 * Static architectural neural-graph fallback for mobile, low-power devices,
 * WebGL fallback, or users with prefers-reduced-motion enabled.
 */
export default function HeroNeuralStaticFallback({ className = '' }) {
    return (
        <div
            aria-hidden="true"
            className={`relative w-full h-[310px] sm:h-[360px] rounded-panel bg-sidebar-hover/60 border border-sidebar-active overflow-hidden flex flex-col justify-between p-4 sm:p-5 ${className}`}
        >
            <div className="flex items-center justify-between gap-2 text-xs text-ink-secondary-on-dark">
                <span className="inline-flex items-center gap-2 font-medium text-ink-on-dark">
                    <span className="w-2 h-2 rounded-full bg-accent" />
                    Neural Architecture Topology
                </span>
                <span className="px-2.5 py-0.5 rounded-full bg-sidebar-active text-ink-secondary-on-dark font-medium">
                    Intelligence · Plan · Risk
                </span>
            </div>

            <svg
                viewBox="0 0 440 300"
                className="w-full h-full max-h-[245px]"
                fill="none"
                xmlns="http://www.w3.org/2000/svg"
            >
                <defs>
                    <radialGradient id="pgNodeGlow" cx="50%" cy="50%" r="50%">
                        <stop offset="0%" stopColor="var(--color-accent)" stopOpacity="0.34" />
                        <stop offset="100%" stopColor="var(--color-navy)" stopOpacity="0" />
                    </radialGradient>
                </defs>

                <circle cx="222" cy="148" r="118" fill="url(#pgNodeGlow)" />

                {EDGES.map(([fromId, toId]) => {
                    const a = NODE_MAP[fromId];
                    const b = NODE_MAP[toId];
                    return (
                        <line
                            key={`${fromId}-${toId}`}
                            x1={a.x}
                            y1={a.y}
                            x2={b.x}
                            y2={b.y}
                            stroke="var(--color-brand-200)"
                            strokeOpacity="0.35"
                            strokeWidth="1.4"
                        />
                    );
                })}

                {NODES.map((n) => (
                    <g key={n.id}>
                        <circle
                            cx={n.x}
                            cy={n.y}
                            r={n.r + 5}
                            fill="var(--color-primary)"
                            fillOpacity="0.22"
                        />
                        <circle cx={n.x} cy={n.y} r={n.r} fill={n.fill} />
                    </g>
                ))}
            </svg>

            <div className="grid grid-cols-3 gap-2 pt-2 border-t border-sidebar-active text-[11px] font-medium text-ink-secondary-on-dark">
                <span>01 · Skill &amp; Stack Fit</span>
                <span className="text-center">02 · Effort &amp; Plan</span>
                <span className="text-right">03 · Risk &amp; Evidence</span>
            </div>
        </div>
    );
}

