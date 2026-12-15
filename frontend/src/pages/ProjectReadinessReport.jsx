import React, { useState, useEffect, useCallback, useContext } from 'react';
import { Link } from 'react-router-dom';
import readinessService from '../services/readinessService';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import { ChartWrapper, Icon, KpiCard, buttonClasses } from '../components/ui';

const VERDICT_STYLES = {
  PROJECT_READY: 'bg-success-bg text-success-fg border-success/30',
  PROJECT_READY_WITH_IMPROVEMENTS: 'bg-warning-bg text-warning-fg border-warning/30',
  NOT_READY: 'bg-danger-bg text-danger-fg border-danger/30',
  INSUFFICIENT_DATA: 'bg-surface-subtle text-ink-secondary border-border',
};

const DIM_STATUS_BADGE = {
  AVAILABLE: 'bg-success-bg text-success-fg',
  STALE: 'bg-warning-bg text-warning-fg',
  INSUFFICIENT_DATA: 'bg-surface-subtle text-ink-secondary',
};

const resolveFixLink = (text, projectId) => {
  if (!text) return null;
  const lower = text.toLowerCase();
  if (lower.includes('skill gap') || lower.includes('learning')) {
    return { to: '/learning', label: 'Open Learning' };
  }
  if (lower.includes('assessment') || lower.includes('quiz')) {
    return { to: '/assessments', label: 'Go to Assessments' };
  }
  if (lower.includes('quality') || lower.includes('audit') || lower.includes('defense') || lower.includes('viva')) {
    return { to: '/quality', label: 'Open Quality & Viva' };
  }
  if (lower.includes('tech validation') || lower.includes('technology validation') || lower.includes('stack') || lower.includes('effort')) {
    return { to: projectId ? `/roadmap/${projectId}` : '/roadmap', label: 'Open Roadmap' };
  }
  if (lower.includes('risk') || lower.includes('warning') || lower.includes('mitigation') || lower.includes('overdue') || lower.includes('task') || lower.includes('blocker')) {
    return { to: projectId ? `/risks/${projectId}` : '/risks', label: 'Open Execution & Risks' };
  }
  if (lower.includes('change')) {
    return { to: '/changes', label: 'Open Changes' };
  }
  if (lower.includes('traceability') || lower.includes('link') || lower.includes('requirement') || lower.includes('design') || lower.includes('impl') || lower.includes('test')) {
    return { to: '/traceability', label: 'Open Traceability' };
  }
  if (lower.includes('feasibility') || lower.includes('ml') || lower.includes('outcome') || lower.includes('model')) {
    return { to: '/predict', label: 'Open Feasibility' };
  }
  return null;
};

export default function ProjectReadinessReport({ embedded = false }) {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';
  const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
  const selectedProjectId = activeProjectId ? String(activeProjectId) : '';

  const [report, setReport] = useState(null);
  const [comparison, setComparison] = useState(null);
  const [history, setHistory] = useState([]);
  const [config, setConfig] = useState(null);

  const [loading, setLoading] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadConfig = useCallback(async () => {
    try {
      const res = await readinessService.getConfig();
      setConfig(res.data);
    } catch (_) {}
  }, []);

  useEffect(() => {
    loadConfig();
  }, [loadConfig]);

  const loadHistoryAndCompare = useCallback(async (pid) => {
    if (!pid) return;
    setLoading(true);
    try {
      const histRes = await readinessService.getHistory(pid);
      const list = histRes.data || [];
      setHistory(list);
      if (list.length > 0) {
        setReport(list[0]);
        try {
          const cmpRes = await readinessService.compareReports(pid);
          setComparison(cmpRes.data);
        } catch (_) {
          setComparison(null);
        }
      } else {
        setReport(null);
        setComparison(null);
      }
    } catch (e) {
      setError('Failed to load readiness reports: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    setReport(null);
    setComparison(null);
    setHistory([]);
    setError('');
    setSuccess('');
    if (activeProjectId) {
      loadHistoryAndCompare(activeProjectId);
    }
  }, [activeProjectId, loadHistoryAndCompare]);

  const handleProjectChange = (pid) => {
    setActiveProjectId(pid);
  };

  const handleGenerate = async () => {
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setGenerating(true);
    try {
      const res = await readinessService.generateReport(selectedProjectId);
      setReport(res.data);
      setSuccess(`Generated report ${res.data.reportCode} (${res.data.finalVerdict}).`);
      await loadHistoryAndCompare(selectedProjectId);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleDownloadPdf = async (reportId) => {
    setError('');
    try {
      const res = await readinessService.downloadPdf(reportId);
      const blob = new Blob([res.data], { type: 'application/pdf' });
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `projectguard-readiness-${reportId}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
    } catch (e) {
      setError('Failed to export PDF: ' + (e.response?.data?.message || e.message));
    }
  };

  const handleSaveConfig = async (e) => {
    e.preventDefault();
    if (!config) return;
    setError(''); setSuccess('');
    try {
      const res = await readinessService.updateConfig(config);
      setConfig(res.data);
      setSuccess('Readiness report thresholds & weights saved.');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  return (
    <div className={embedded ? '' : 'max-w-7xl mx-auto p-4'}>
      <div className="flex flex-wrap items-start justify-between gap-4 mb-6 print:hidden">
        {!embedded ? (
          <div>
            <h1 className="text-2xl font-bold text-ink-primary flex items-center gap-2.5"><Icon name="fileCheck" className="w-6 h-6 text-primary" /><span>Unified Project Readiness Report</span></h1>
            <p className="text-ink-secondary text-sm mt-1">
              Consolidates feasibility, skills, stack validation, effort, roadmap, risks, traceability, quality, and defense into a weighted verdict without hiding missing or stale evidence.
            </p>
          </div>
        ) : (
          <div>
            <h2 className="text-lg font-semibold text-ink-primary">Unified Project Readiness Report</h2>
            <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">Generates persisted readiness snapshots and downloadable PDF reports.</p>
          </div>
        )}
        {report && (
          <div className="flex flex-wrap gap-2">
            <button type="button" onClick={() => window.print()}
              className="inline-flex items-center gap-1.5 min-h-[44px] bg-navy text-ink-on-dark px-4 py-2 rounded-control text-sm font-medium hover:bg-sidebar-hover cursor-pointer">
              <Icon name="printer" className="w-4 h-4" /><span>Print Report</span>
            </button>
            <button type="button" onClick={() => handleDownloadPdf(report.id)}
              className="inline-flex items-center gap-1.5 min-h-[44px] bg-primary text-ink-on-dark px-4 py-2 rounded-control text-sm font-medium hover:bg-primary-hover cursor-pointer">
              <Icon name="download" className="w-4 h-4" /><span>Download PDF</span>
            </button>
          </div>
        )}
      </div>

      {error && <div role="alert" className="mb-4 p-3 bg-danger-bg border border-danger/30 text-danger-fg rounded-control text-sm print:hidden">{error}</div>}
      {success && <div role="status" className="mb-4 p-3 bg-success-bg border border-success/30 text-success-fg rounded-control text-sm print:hidden">{success}</div>}

      <div className="bg-surface rounded-card shadow-card border border-border p-4 mb-6 flex flex-wrap gap-3 items-end print:hidden">
        {!embedded && (
          <div className="flex-1 min-w-0 w-full">
            <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
          </div>
        )}
        {selectedProjectId && (
          <button onClick={handleGenerate} disabled={generating}
            className="min-h-[44px] bg-primary text-ink-on-dark px-5 py-2 rounded-control text-sm font-semibold hover:bg-primary-hover cursor-pointer disabled:opacity-60">
            {generating ? 'Generating...' : 'Generate New Readiness Report'}
          </button>
        )}
      </div>

      {!selectedProjectId && !loading && !loadingProjects && user?.role === 'STUDENT' && (
        <EmptyProjectState />
      )}

      {loading && <p className="text-sm text-ink-muted-text">Loading reports...</p>}

      {report && (
        <div className="space-y-6">
          {/* Official Printable Report Card */}
          <div className="bg-surface rounded-card shadow-card border border-border overflow-hidden">
            <section className="bg-navy text-ink-on-dark print:bg-surface print:text-ink-primary p-6 border-b border-sidebar-active print:border-divider flex flex-col lg:flex-row lg:items-start justify-between gap-4">
              <div className="min-w-0 flex-1 space-y-1">
                <div className="text-xs font-mono text-ink-secondary-on-dark print:text-primary font-bold">
                  PROJECTGUARD READINESS REPORT · {report.reportCode}
                </div>
                <h2 className="text-xl sm:text-2xl font-bold text-ink-on-dark print:text-ink-primary break-words">
                  {report.projectTitle}
                </h2>
                <div className="text-xs text-ink-secondary-on-dark print:text-ink-secondary pt-1 space-y-0.5 break-words">
                  <div>
                    Student: <span className="font-semibold text-ink-on-dark print:text-ink-primary">{report.studentName}</span> (@{report.studentUsername}) · Branch: <span className="font-semibold text-ink-on-dark print:text-ink-primary">{report.engineeringBranch}</span>
                  </div>
                  <div>
                    Domain: <span className="font-semibold text-ink-on-dark print:text-ink-primary">{report.projectDomain}</span> · Generated: {report.generatedAt ? new Date(report.generatedAt).toLocaleString() : ''}
                  </div>
                  {report.technologies?.length > 0 && <div>Technologies: {report.technologies.join(', ')}</div>}
                </div>
              </div>

              <div className={`px-4 py-3 rounded-card border text-center min-w-[210px] shrink-0 ${VERDICT_STYLES[report.finalVerdict] || ''}`}>
                <div className="text-xs uppercase font-bold tracking-wide">Final Readiness Result</div>
                <div className="text-lg font-black mt-0.5">{report.finalVerdict?.replace(/_/g, ' ')}</div>
                <div className="text-sm font-semibold mt-0.5">
                  {report.overallWeightedScore != null ? `Weighted Score: ${report.overallWeightedScore}%` : 'Score: INSUFFICIENT DATA'}
                </div>
              </div>
            </section>

            <div className="p-6 space-y-6">
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 print:hidden">
                <KpiCard
                  icon="fileCheck"
                  label="Weighted Score"
                  value={report.overallWeightedScore != null ? `${report.overallWeightedScore}%` : 'Insufficient Data'}
                  sub={report.finalVerdict?.replace(/_/g, ' ')}
                  tone="primary"
                />
                <KpiCard
                  icon="layers"
                  label="Evaluated Dims"
                  value={`${report.availableDimensionsCount} / ${report.totalDimensionsCount}`}
                  sub={`${report.staleDimensionsCount} stale dimension(s)`}
                  tone="info"
                />
                <KpiCard
                  icon="alertTriangle"
                  label="Missing Evidence"
                  value={report.missingEvidence?.length || 0}
                  sub={`${report.criticalBlockers?.length || 0} critical blocker(s)`}
                  tone={(report.missingEvidence?.length || 0) > 0 ? 'warning' : 'success'}
                />
              </div>

              <div className="p-4 bg-surface-secondary rounded-card border border-border text-sm text-ink-primary break-words">
                <span className="font-semibold">Verdict Summary:</span> {report.finalExplanation}
              </div>

              {(report.dimensions || []).length > 0 && (
                <div className="print:hidden">
                  <ChartWrapper
                    title="Dimension Readiness Matrix"
                    subtitle="Evaluated dimension percentages (missing inputs stay INSUFFICIENT DATA)"
                    items={(report.dimensions || []).map((dim) => ({
                      label: dim.dimensionName,
                      value: dim.score != null ? Math.round(dim.score) : 0,
                      text: dim.score != null ? `${dim.score}% (${dim.status})` : 'INSUFFICIENT DATA',
                      tone: dim.score == null ? 'neutral' : dim.stale ? 'warning' : dim.score >= 80 ? 'success' : 'primary',
                    }))}
                    valueSuffix="%"
                    ariaLabel="Readiness evaluation dimensions chart"
                  />
                </div>
              )}

              {/* 9-Dimension Breakdown */}
              <div>
                <h3 className="font-semibold text-ink-primary mb-3">
                  Evaluation Dimensions ({report.availableDimensionsCount}/{report.totalDimensionsCount} evaluated · {report.staleDimensionsCount} stale)
                </h3>
                <div className="space-y-2.5">
                  {(report.dimensions || []).map(dim => (
                    <div key={dim.dimensionName} className="p-3.5 border border-border rounded-control bg-surface">
                      <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
                        <div className="flex flex-wrap items-center gap-2 min-w-0">
                          <span className="text-sm font-semibold text-ink-primary break-words">{dim.dimensionName}</span>
                          <span className="text-xs text-ink-muted-text">[{dim.phaseSource}]</span>
                          <span className={`text-[11px] px-2 py-0.5 rounded-full font-medium ${DIM_STATUS_BADGE[dim.status] || ''}`}>
                            {dim.status}
                          </span>
                          <span className="text-xs text-ink-muted-text">Weight: {dim.weight}%</span>
                        </div>
                        <span className="text-sm font-bold text-primary shrink-0">
                          {dim.score != null ? `${dim.score}%` : 'INSUFFICIENT DATA'}
                        </span>
                      </div>
                      {dim.score != null && (
                        <div role="progressbar" aria-label={`${dim.dimensionName} score`} aria-valuenow={Math.round(dim.score)} aria-valuemin={0} aria-valuemax={100} className="w-full bg-surface-subtle rounded-full h-2 mb-1.5 print:border print:border-border">
                          <div className={`h-1.5 rounded-full ${dim.stale ? 'bg-warning' : 'bg-accent'}`}
                            style={{ width: `${Math.min(100, dim.score)}%` }} />
                        </div>
                      )}
                      <div className="text-xs text-ink-secondary break-words">{dim.summary}</div>
                      {dim.staleReason && <div className="text-xs text-warning-fg mt-1 flex items-center gap-1 break-words"><Icon name="alertTriangle" className="w-3.5 h-3.5 shrink-0" /><span>{dim.staleReason}</span></div>}
                    </div>
                  ))}
                </div>
              </div>

            {/* Blockers, Missing Evidence, Strengths, Weaknesses, Actions */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
              <div className="p-4 border border-danger/30 bg-danger-bg/50 rounded-card">
                <div className="font-bold text-danger-fg mb-1.5">Critical Blockers ({report.criticalBlockers?.length || 0})</div>
                <ul className="list-disc list-inside space-y-1 text-danger-fg">
                  {(report.criticalBlockers || []).length === 0 ? <li className="list-none text-success-fg">Zero critical blockers.</li>
                    : report.criticalBlockers.map((b, i) => <li key={i}>{b}</li>)}
                </ul>
              </div>
              <div className="p-4 border border-border bg-surface-secondary rounded-card">
                <div className="font-bold text-ink-primary mb-1.5">Missing / Unavailable Evidence ({report.missingEvidence?.length || 0})</div>
                <ul className="list-disc list-inside space-y-1 text-ink-secondary">
                  {(report.missingEvidence || []).length === 0 ? <li className="list-none text-success-fg">All dimensions populated.</li>
                    : report.missingEvidence.map((m, i) => {
                      const fix = resolveFixLink(m, selectedProjectId);
                      return (
                        <li key={i}>
                          <span>{m}</span>
                          {fix && (
                            <Link to={fix.to} className="ml-2 text-primary hover:underline font-medium">
                              → {fix.label}
                            </Link>
                          )}
                        </li>
                      );
                    })}
                </ul>
              </div>
              <div className="p-4 border border-success/30 bg-success-bg/45 rounded-card">
                <div className="font-bold text-success-fg mb-1.5">Strengths</div>
                <ul className="list-disc list-inside space-y-1 text-success-fg">
                  {(report.strengths || []).length === 0 ? <li className="list-none text-ink-muted-text">None &ge; 80% yet.</li>
                    : report.strengths.map((s, i) => <li key={i}>{s}</li>)}
                </ul>
              </div>
              <div className="p-4 border border-warning/30 bg-warning-bg/45 rounded-card">
                <div className="font-bold text-warning-fg mb-1.5">Weaknesses & Recommended Actions</div>
                <ul className="list-disc list-inside space-y-1 text-warning-fg mb-2">
                  {(report.weaknesses || []).map((w, i) => <li key={i}>{w}</li>)}
                </ul>
                <ul className="list-disc list-inside space-y-1 text-primary">
                  {(report.recommendedActions || []).map((a, i) => {
                    const fix = resolveFixLink(a, selectedProjectId);
                    return (
                      <li key={i}>
                        <span>{a}</span>
                        {fix && (
                          <Link to={fix.to} className="ml-2 text-primary hover:underline font-medium">
                            → {fix.label}
                          </Link>
                        )}
                      </li>
                    );
                  })}
                </ul>
              </div>
            </div>

            <div className="text-xs text-ink-secondary border-t border-divider pt-3 break-words">
              <span className="font-semibold text-ink-primary">Methodology & Data Sources:</span> {report.methodologyNotes}
            </div>
            </div>
          </div>

          {/* Historical Comparison */}
          {comparison?.previousReport && (
            <div className="bg-surface rounded-card shadow-card border border-border p-5 print:hidden">
              <h3 className="font-semibold text-ink-primary text-sm mb-2 flex items-center gap-2"><Icon name="trendingUp" className="w-4 h-4 text-primary" /><span>Comparison vs Previous Report ({comparison.previousReport.reportCode})</span></h3>
              <div className="text-xs text-ink-secondary mb-2">
                Score Delta: <span className={`font-bold ${(comparison.overallScoreDelta ?? 0) >= 0 ? 'text-success-fg' : 'text-danger-fg'}`}>
                  {comparison.overallScoreDelta != null ? `${comparison.overallScoreDelta >= 0 ? '+' : ''}${comparison.overallScoreDelta}%` : 'N/A'}
                </span>
              </div>
              <ul className="list-disc list-inside text-xs text-ink-secondary space-y-0.5">
                {(comparison.dimensionChanges || []).length === 0 ? <li className="list-none text-ink-muted-text">No dimension score shifts detected.</li>
                  : comparison.dimensionChanges.map((d, i) => <li key={i}>{d}</li>)}
              </ul>
            </div>
          )}

          {/* Report History */}
          {history.length > 0 && (
            <div className="bg-surface rounded-card shadow-card border border-border p-5 print:hidden">
              <h3 className="font-semibold text-ink-primary text-sm mb-3 flex items-center gap-2"><Icon name="clock" className="w-4 h-4 text-primary" /><span>Historical Readiness Snapshots</span></h3>
              <div className="space-y-2">
                {history.map(h => (
                  <div key={h.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 bg-surface-secondary rounded-control border border-border text-xs">
                    <div>
                      <span className="font-mono font-bold text-primary">{h.reportCode}</span>
                      <span className="ml-2 text-ink-secondary">{h.generatedAt ? new Date(h.generatedAt).toLocaleString() : ''}</span>
                      <span className="ml-2 font-semibold text-ink-primary">{h.finalVerdict}</span>
                      <span className="ml-2 text-ink-muted-text">({h.overallWeightedScore != null ? `${h.overallWeightedScore}%` : 'INSUFFICIENT DATA'})</span>
                    </div>
                    <div className="flex gap-2">
                      <button type="button" onClick={() => setReport(h)} className="min-h-[44px] sm:min-h-[34px] px-3 py-1 rounded-control border border-border bg-surface text-info-fg hover:underline font-medium cursor-pointer">View</button>
                      <button type="button" onClick={() => handleDownloadPdf(h.id)} className="min-h-[44px] sm:min-h-[34px] px-3 py-1 rounded-control border border-border bg-surface text-primary hover:underline font-medium cursor-pointer">PDF</button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Admin Configuration */}
      {isAdmin && config && (
        <form onSubmit={handleSaveConfig} className="mt-6 bg-surface-secondary border border-border rounded-card p-5 space-y-3 print:hidden">
          <div className="text-sm font-semibold text-ink-primary">Admin Readiness Framework Thresholds & Weights (Sum = 100%)</div>
          <div className="grid grid-cols-2 md:grid-cols-6 gap-2 text-xs">
            {[
              ['feasibilityWeight', 'Feasibility'],
              ['skillReadinessWeight', 'Skill Fit'],
              ['techFitWeight', 'Tech Fit'],
              ['timelineReadinessWeight', 'Timeline'],
              ['riskStatusWeight', 'Risk'],
              ['reqCoverageWeight', 'Reqs'],
              ['traceabilityWeight', 'Traceability'],
              ['qualityWeight', 'Quality'],
              ['defenseWeight', 'Defense'],
              ['readyThreshold', 'Ready >= %'],
              ['improvementsThreshold', 'Improv >= %'],
              ['minimumRequiredDimensions', 'Min Dims'],
            ].map(([field, label]) => (
              <div key={field}>
                <label className="text-ink-secondary block mb-1">{label}</label>
                <input type="number" step="0.5" value={config[field]}
                  onChange={e => setConfig(c => ({ ...c, [field]: Number(e.target.value) }))}
                  className="w-full px-2 py-1 border border-input-border rounded bg-surface text-ink-primary" />
              </div>
            ))}
          </div>
          <button type="submit" className="bg-navy text-ink-on-dark px-4 py-1.5 rounded-control text-xs font-medium hover:bg-sidebar-hover cursor-pointer">
            Save Readiness Config
          </button>
        </form>
      )}

      {/* Next Step Journey Card */}
      {!embedded && (
      <div className="mt-8 bg-accent-soft/75 border border-primary/20 rounded-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 print:hidden">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-primary">Next Step</p>
          <h3 className="text-base font-bold text-ink-primary mt-0.5">Return to your journey overview</h3>
          <p className="text-xs text-ink-secondary mt-0.5">
            Review your overall milestone progress and next recommended stage on your dashboard.
          </p>
        </div>
        <Link
          to="/dashboard"
          className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
        >
          <span>Back to Dashboard</span>
          <Icon name="arrowRight" className="w-4 h-4" />
        </Link>
      </div>
      )}
    </div>
  );
}
