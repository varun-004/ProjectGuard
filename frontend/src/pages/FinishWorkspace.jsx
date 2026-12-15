import React, { useEffect } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker from '../components/ProjectPicker';
import TraceabilityMatrix from './TraceabilityMatrix';
import ProjectQualityDefense from './ProjectQualityDefense';
import ProjectReadinessReport from './ProjectReadinessReport';
import { Card, Icon, PageHeader, Tabs, buttonClasses } from '../components/ui';

const FINISH_TABS = [
    { key: 'traceability', label: 'Traceability', icon: 'link' },
    { key: 'quality', label: 'Quality Checks', icon: 'checkCircle' },
    { key: 'evaluation', label: 'Quality Score', icon: 'scale' },
    { key: 'defense', label: 'Viva Prep & Defense', icon: 'graduationCap' },
    { key: 'readiness', label: 'Readiness Report (Print & PDF)', icon: 'fileCheck' },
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
            <PageHeader
                eyebrow="Final Verification & Defense Stage"
                icon="flag"
                title="Traceability, Quality, Viva Prep & Readiness"
                description="Verify requirement-to-test links, run automated and manual quality checks, practice technical defense, and export your final readiness report."
                className="print:hidden"
                actions={
                    <div className="bg-surface-secondary rounded-card p-3.5 border border-border min-w-0 w-full">
                        <ProjectPicker
                            label="Active Project"
                            value={activeProjectId}
                            onChange={(pid) => setActiveProjectId(pid)}
                        />
                    </div>
                }
            />

            <Tabs
                tabs={FINISH_TABS}
                activeKey={activeTab}
                onChange={handleTabSelect}
                ariaLabel="Final verification and defense sections"
            />

            {activeTab === 'traceability' && <TraceabilityMatrix embedded />}

            {(activeTab === 'quality' || activeTab === 'evaluation' || activeTab === 'defense') && (
                <ProjectQualityDefense embedded forcedTab={activeTab} />
            )}

            {activeTab === 'readiness' && <ProjectReadinessReport embedded />}

            <Card padding="md" className="bg-accent-soft/75 border-primary/20 flex flex-col sm:flex-row sm:items-center justify-between gap-4 print:hidden">
                <div>
                    <p className="text-sm sm:text-xs font-bold uppercase tracking-wider text-primary">Journey Complete</p>
                    <h3 className="text-base font-bold text-ink-primary mt-0.5">Return to Dashboard Overview</h3>
                    <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">
                        Review your end-to-end 7-stage progress or continue preparing before your technical defense.
                    </p>
                </div>
                <Link
                    to="/dashboard"
                    className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
                >
                    <span>Back to Dashboard</span>
                    <Icon name="arrowRight" className="w-4 h-4" />
                </Link>
            </Card>
        </div>
    );
}
