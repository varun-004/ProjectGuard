import React, { useEffect } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker from '../components/ProjectPicker';
import TraceabilityMatrix from './TraceabilityMatrix';
import ProjectQualityDefense from './ProjectQualityDefense';
import ProjectReadinessReport from './ProjectReadinessReport';

const FINISH_TABS = [
    { key: 'traceability', label: '🔗 Traceability' },
    { key: 'quality', label: '✅ Quality Checks' },
    { key: 'evaluation', label: '📊 Quality Score' },
    { key: 'defense', label: '🎓 Viva Prep & Defense' },
    { key: 'readiness', label: '📜 Readiness Report (Print & PDF)' },
];

export default function FinishWorkspace({ defaultTab = 'traceability' }) {
    const { projectId: urlProjectId } = useParams();
    const [searchParams, setSearchParams] = useSearchParams();
    const { activeProjectId, setActiveProjectId } = useActiveProject();

    const numericUrlId = urlProjectId ? Number(urlProjectId) : null;
    useEffect(() => {
        if (numericUrlId && numericUrlId !== activeProjectId) {
            setActiveProjectId(numericUrlId);
        }
    }, [numericUrlId, activeProjectId, setActiveProjectId]);

    const rawTab = searchParams.get('tab') || defaultTab;
    const activeTab = FINISH_TABS.some((t) => t.key === rawTab) ? rawTab : defaultTab;

    const handleTabSelect = (key) => {
        setSearchParams({ tab: key }, { replace: true });
    };

    return (
        <div className="space-y-6 pb-12">
            {/* Unified Header */}
            <div className="bg-gradient-to-r from-slate-900 via-indigo-950 to-slate-900 rounded-2xl p-6 text-white shadow-lg print:hidden">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div>
                        <p className="text-xs font-semibold uppercase tracking-wider text-indigo-300 mb-1">
                            Final Verification & Defense Stage
                        </p>
                        <h1 className="text-2xl font-extrabold tracking-tight">
                            Traceability, Quality, Viva Prep & Readiness
                        </h1>
                        <p className="text-indigo-200 text-sm mt-1">
                            Verify requirement-to-test links, run automated and manual quality checks, practice technical defense, and export your final readiness report.
                        </p>
                    </div>
                    <div className="bg-white/10 backdrop-blur-md rounded-xl p-3.5 border border-white/15 min-w-[260px]">
                        <ProjectPicker
                            variant="dark"
                            label="Active Project"
                            value={activeProjectId}
                            onChange={(pid) => setActiveProjectId(pid)}
                        />
                    </div>
                </div>
            </div>

            {/* Unified Finish Tabs */}
            <div className="flex border-b border-gray-200 overflow-x-auto gap-1 text-sm font-semibold print:hidden" role="tablist">
                {FINISH_TABS.map((tab) => (
                    <button
                        key={tab.key}
                        type="button"
                        role="tab"
                        aria-selected={activeTab === tab.key}
                        onClick={() => handleTabSelect(tab.key)}
                        className={`pb-3 px-4 border-b-2 transition-colors whitespace-nowrap ${
                            activeTab === tab.key
                                ? 'border-indigo-600 text-indigo-600'
                                : 'border-transparent text-gray-500 hover:text-gray-700'
                        }`}
                    >
                        {tab.label}
                    </button>
                ))}
            </div>

            {/* Tab Views */}
            {activeTab === 'traceability' && <TraceabilityMatrix embedded />}

            {(activeTab === 'quality' || activeTab === 'evaluation' || activeTab === 'defense') && (
                <ProjectQualityDefense embedded forcedTab={activeTab} />
            )}

            {activeTab === 'readiness' && <ProjectReadinessReport embedded />}

            {/* Next Step Bar */}
            <div className="mt-6 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 print:hidden">
                <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Journey Complete</p>
                    <h3 className="text-base font-bold text-gray-900 mt-0.5">Return to Dashboard Overview</h3>
                    <p className="text-xs text-gray-600 mt-0.5">
                        Review your end-to-end 7-stage progress or continue preparing before your technical defense.
                    </p>
                </div>
                <Link
                    to="/dashboard"
                    className="inline-flex items-center gap-1.5 px-4 py-2 text-xs sm:text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
                >
                    <span>Back to Dashboard</span>
                    <span>→</span>
                </Link>
            </div>
        </div>
    );
}
