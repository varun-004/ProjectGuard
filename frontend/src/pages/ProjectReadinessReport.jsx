import React, { useState, useEffect, useCallback, useContext } from 'react';
import { Link } from 'react-router-dom';
import readinessService from '../services/readinessService';
import recommendationService from '../services/recommendationService';
import { AuthContext } from '../context/AuthContext';

const VERDICT_STYLES = {
  PROJECT_READY: 'bg-emerald-100 text-emerald-800 border-emerald-300',
  PROJECT_READY_WITH_IMPROVEMENTS: 'bg-amber-100 text-amber-800 border-amber-300',
  NOT_READY: 'bg-red-100 text-red-800 border-red-300',
  INSUFFICIENT_DATA: 'bg-slate-200 text-slate-800 border-slate-300',
};

const DIM_STATUS_BADGE = {
  AVAILABLE: 'bg-green-100 text-green-700',
  STALE: 'bg-amber-100 text-amber-800',
  INSUFFICIENT_DATA: 'bg-gray-200 text-gray-700',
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

export default function ProjectReadinessReport() {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN';

  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [report, setReport] = useState(null);
  const [comparison, setComparison] = useState(null);
  const [history, setHistory] = useState([]);
  const [config, setConfig] = useState(null);

  const [loading, setLoading] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [projectsNotice, setProjectsNotice] = useState('');

  const loadProjects = useCallback(async () => {
    try {
      const res = await recommendationService.getRecommendations();
      const list = res.data?.recommendations || (Array.isArray(res.data) ? res.data : []);
      const filtered = list.filter(r => r.projectId || r.id);
      setProjects(filtered);
      setProjectsNotice(filtered.length === 0 ? 'No projects available for this account.' : '');
    } catch (e) {
      if (e.response?.status === 400 || e.response?.status === 404) {
        setProjects([]);
        setProjectsNotice('No projects available for this account.');
      } else {
        setError('Failed to load projects: ' + (e.response?.data?.message || e.message));
      }
    }
  }, []);

  const loadConfig = useCallback(async () => {
    try {
      const res = await readinessService.getConfig();
      setConfig(res.data);
    } catch (_) {}
  }, []);

  useEffect(() => {
    loadProjects();
    loadConfig();
  }, [loadProjects, loadConfig]);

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

  const handleProjectChange = (pid) => {
    setSelectedProjectId(pid);
    setReport(null);
    setComparison(null);
    setHistory([]);
    setError('');
    setSuccess('');
    if (pid) loadHistoryAndCompare(pid);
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
    <div className="max-w-7xl mx-auto p-4">
      <div className="flex flex-wrap items-start justify-between gap-4 mb-6 print:hidden">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">📜 Unified Project Readiness Report</h1>
          <p className="text-gray-500 text-sm mt-1">
            Integrates Phases 7, 10, 11, 13, 14, 15, 20, 21, 22 & 23 into a weighted verdict without hiding missing or stale evidence.
          </p>
        </div>
        {report && (
          <div className="flex gap-2">
            <button onClick={() => window.print()}
              className="bg-slate-700 text-white px-4 py-2 rounded-lg text-sm hover:bg-slate-800">
              🖨️ Print Report
            </button>
            <button onClick={() => handleDownloadPdf(report.id)}
              className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-indigo-700">
              ⬇️ Download PDF
            </button>
          </div>
        )}
      </div>

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm print:hidden">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm print:hidden">{success}</div>}

      <div className="bg-white rounded-xl shadow-sm border p-4 mb-6 flex flex-wrap gap-3 items-end print:hidden">
        <div className="flex-1 min-w-64">
          <label className="text-sm font-medium text-gray-700 block mb-1">Select Project</label>
          <select value={selectedProjectId} onChange={e => handleProjectChange(e.target.value)}
            className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
            <option value="">Choose a project...</option>
            {projects.map(p => {
              const pid = p.projectId || p.id;
              return <option key={pid} value={pid}>{p.projectTitle || p.title || p.projectName}</option>;
            })}
          </select>
          {projectsNotice && (
            <p className="text-xs text-amber-700 mt-2">{projectsNotice}</p>
          )}
        </div>
        {selectedProjectId && (
          <button onClick={handleGenerate} disabled={generating}
            className="bg-blue-600 text-white px-5 py-2 rounded-lg text-sm font-medium hover:bg-blue-700 disabled:opacity-60">
            {generating ? '⏳ Generating...' : '✨ Generate New Readiness Report'}
          </button>
        )}
      </div>

      {loading && <p className="text-sm text-gray-400">Loading reports...</p>}

      {report && (
        <div className="space-y-6">
          {/* Official Printable Report Card */}
          <div className="bg-white rounded-2xl shadow-sm border p-6 space-y-6">
            <div className="flex flex-wrap items-start justify-between gap-4 border-b pb-4">
              <div>
                <div className="text-xs font-mono text-indigo-700 font-bold">PROJECTGUARD READINESS REPORT · {report.reportCode}</div>
                <h2 className="text-2xl font-bold text-gray-900 mt-1">{report.projectTitle}</h2>
                <div className="text-xs text-gray-600 mt-1 space-y-0.5">
                  <div>Student: <span className="font-medium">{report.studentName}</span> (@{report.studentUsername}) · Branch: <span className="font-medium">{report.engineeringBranch}</span></div>
                  <div>Domain: <span className="font-medium">{report.projectDomain}</span> · Generated: {report.generatedAt ? new Date(report.generatedAt).toLocaleString() : ''}</div>
                  {report.technologies?.length > 0 && <div>Technologies: {report.technologies.join(', ')}</div>}
                </div>
              </div>

              <div className={`px-4 py-3 rounded-xl border text-center min-w-52 ${VERDICT_STYLES[report.finalVerdict] || ''}`}>
                <div className="text-xs uppercase font-bold tracking-wide">Final Readiness Result</div>
                <div className="text-lg font-black mt-0.5">{report.finalVerdict?.replace(/_/g, ' ')}</div>
                <div className="text-sm font-semibold mt-0.5">
                  {report.overallWeightedScore != null ? `Weighted Score: ${report.overallWeightedScore}%` : 'Score: INSUFFICIENT DATA'}
                </div>
              </div>
            </div>

            <div className="p-4 bg-gray-50 rounded-xl text-sm text-gray-800">
              <span className="font-semibold">Verdict Summary:</span> {report.finalExplanation}
            </div>

            {/* 9-Dimension Breakdown */}
            <div>
              <h3 className="font-semibold text-gray-800 mb-3">
                Evaluation Dimensions ({report.availableDimensionsCount}/{report.totalDimensionsCount} evaluated · {report.staleDimensionsCount} stale)
              </h3>
              <div className="space-y-2.5">
                {(report.dimensions || []).map(dim => (
                  <div key={dim.dimensionName} className="p-3 border rounded-lg bg-white">
                    <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
                      <div className="flex items-center gap-2">
                        <span className="text-sm font-semibold text-gray-900">{dim.dimensionName}</span>
                        <span className="text-xs text-gray-400">[{dim.phaseSource}]</span>
                        <span className={`text-[11px] px-2 py-0.5 rounded-full font-medium ${DIM_STATUS_BADGE[dim.status] || ''}`}>
                          {dim.status}
                        </span>
                        <span className="text-xs text-gray-400">Weight: {dim.weight}%</span>
                      </div>
                      <span className="text-sm font-bold text-indigo-700">
                        {dim.score != null ? `${dim.score}%` : 'INSUFFICIENT DATA'}
                      </span>
                    </div>
                    {dim.score != null && (
                      <div className="w-full bg-gray-200 rounded-full h-1.5 mb-1">
                        <div className={`h-1.5 rounded-full ${dim.stale ? 'bg-amber-500' : 'bg-indigo-600'}`}
                          style={{ width: `${Math.min(100, dim.score)}%` }} />
                      </div>
                    )}
                    <div className="text-xs text-gray-600">{dim.summary}</div>
                    {dim.staleReason && <div className="text-xs text-amber-700 mt-0.5">⚠️ {dim.staleReason}</div>}
                  </div>
                ))}
              </div>
            </div>

            {/* Blockers, Missing Evidence, Strengths, Weaknesses, Actions */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
              <div className="p-4 border border-red-200 bg-red-50/40 rounded-xl">
                <div className="font-bold text-red-800 mb-1.5">Critical Blockers ({report.criticalBlockers?.length || 0})</div>
                <ul className="list-disc list-inside space-y-1 text-red-700">
                  {(report.criticalBlockers || []).length === 0 ? <li className="list-none text-green-700">Zero critical blockers.</li>
                    : report.criticalBlockers.map((b, i) => <li key={i}>{b}</li>)}
                </ul>
              </div>
              <div className="p-4 border border-slate-200 bg-slate-50 rounded-xl">
                <div className="font-bold text-slate-800 mb-1.5">Missing / Unavailable Evidence ({report.missingEvidence?.length || 0})</div>
                <ul className="list-disc list-inside space-y-1 text-slate-700">
                  {(report.missingEvidence || []).length === 0 ? <li className="list-none text-green-700">All dimensions populated.</li>
                    : report.missingEvidence.map((m, i) => {
                      const fix = resolveFixLink(m, selectedProjectId);
                      return (
                        <li key={i}>
                          <span>{m}</span>
                          {fix && (
                            <Link to={fix.to} className="ml-2 text-indigo-600 hover:underline font-medium">
                              → {fix.label}
                            </Link>
                          )}
                        </li>
                      );
                    })}
                </ul>
              </div>
              <div className="p-4 border border-emerald-200 bg-emerald-50/30 rounded-xl">
                <div className="font-bold text-emerald-800 mb-1.5">Strengths</div>
                <ul className="list-disc list-inside space-y-1 text-emerald-800">
                  {(report.strengths || []).length === 0 ? <li className="list-none text-gray-500">None &ge; 80% yet.</li>
                    : report.strengths.map((s, i) => <li key={i}>{s}</li>)}
                </ul>
              </div>
              <div className="p-4 border border-amber-200 bg-amber-50/30 rounded-xl">
                <div className="font-bold text-amber-900 mb-1.5">Weaknesses & Recommended Actions</div>
                <ul className="list-disc list-inside space-y-1 text-amber-800 mb-2">
                  {(report.weaknesses || []).map((w, i) => <li key={i}>{w}</li>)}
                </ul>
                <ul className="list-disc list-inside space-y-1 text-indigo-800">
                  {(report.recommendedActions || []).map((a, i) => {
                    const fix = resolveFixLink(a, selectedProjectId);
                    return (
                      <li key={i}>
                        <span>{a}</span>
                        {fix && (
                          <Link to={fix.to} className="ml-2 text-indigo-600 hover:underline font-medium">
                            → {fix.label}
                          </Link>
                        )}
                      </li>
                    );
                  })}
                </ul>
              </div>
            </div>

            <div className="text-xs text-gray-500 border-t pt-3">
              <span className="font-semibold text-gray-700">Methodology & Data Sources:</span> {report.methodologyNotes}
            </div>
          </div>

          {/* Historical Comparison */}
          {comparison?.previousReport && (
            <div className="bg-white rounded-xl shadow-sm border p-5 print:hidden">
              <h3 className="font-semibold text-gray-800 text-sm mb-2">📈 Comparison vs Previous Report ({comparison.previousReport.reportCode})</h3>
              <div className="text-xs text-gray-600 mb-2">
                Score Delta: <span className={`font-bold ${(comparison.overallScoreDelta ?? 0) >= 0 ? 'text-green-600' : 'text-red-600'}`}>
                  {comparison.overallScoreDelta != null ? `${comparison.overallScoreDelta >= 0 ? '+' : ''}${comparison.overallScoreDelta}%` : 'N/A'}
                </span>
              </div>
              <ul className="list-disc list-inside text-xs text-gray-700 space-y-0.5">
                {(comparison.dimensionChanges || []).length === 0 ? <li className="list-none text-gray-400">No dimension score shifts detected.</li>
                  : comparison.dimensionChanges.map((d, i) => <li key={i}>{d}</li>)}
              </ul>
            </div>
          )}

          {/* Report History */}
          {history.length > 0 && (
            <div className="bg-white rounded-xl shadow-sm border p-5 print:hidden">
              <h3 className="font-semibold text-gray-800 text-sm mb-3">🕒 Historical Readiness Snapshots</h3>
              <div className="space-y-2">
                {history.map(h => (
                  <div key={h.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 bg-gray-50 rounded border text-xs">
                    <div>
                      <span className="font-mono font-bold text-indigo-700">{h.reportCode}</span>
                      <span className="ml-2 text-gray-600">{h.generatedAt ? new Date(h.generatedAt).toLocaleString() : ''}</span>
                      <span className="ml-2 font-semibold">{h.finalVerdict}</span>
                      <span className="ml-2 text-gray-500">({h.overallWeightedScore != null ? `${h.overallWeightedScore}%` : 'INSUFFICIENT DATA'})</span>
                    </div>
                    <div className="flex gap-2">
                      <button onClick={() => setReport(h)} className="text-blue-600 hover:underline">View</button>
                      <button onClick={() => handleDownloadPdf(h.id)} className="text-indigo-600 hover:underline">PDF</button>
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
        <form onSubmit={handleSaveConfig} className="mt-6 bg-slate-50 border rounded-xl p-5 space-y-3 print:hidden">
          <div className="text-sm font-semibold text-gray-800">Admin Readiness Framework Thresholds & Weights (Sum = 100%)</div>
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
                <label className="text-gray-600 block mb-1">{label}</label>
                <input type="number" step="0.5" value={config[field]}
                  onChange={e => setConfig(c => ({ ...c, [field]: Number(e.target.value) }))}
                  className="w-full px-2 py-1 border rounded bg-white" />
              </div>
            ))}
          </div>
          <button type="submit" className="bg-slate-800 text-white px-4 py-1.5 rounded text-xs hover:bg-slate-900">
            Save Readiness Config
          </button>
        </form>
      )}

      {/* Next Step Journey Card */}
      <div className="mt-8 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4 print:hidden">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Step</p>
          <h3 className="text-base font-bold text-gray-900 mt-0.5">Return to your journey overview</h3>
          <p className="text-xs text-gray-600 mt-0.5">
            Review your overall milestone progress and next recommended stage on your dashboard.
          </p>
        </div>
        <Link
          to="/dashboard"
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
        >
          <span>Back to Dashboard</span>
          <span>→</span>
        </Link>
      </div>
    </div>
  );
}
