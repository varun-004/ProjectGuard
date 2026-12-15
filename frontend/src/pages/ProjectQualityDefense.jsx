import React, { useState, useEffect, useCallback, useContext } from 'react';
import { Link } from 'react-router-dom';
import qualityService from '../services/qualityService';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';
import { ChartWrapper, Icon, KpiCard, Table, TableHead, TableBody, TableRow, TableHeader, TableCell, buttonClasses } from '../components/ui';

const CHECK_STATUS_COLORS = {
  PASSED: 'bg-success-bg text-success-fg',
  FAILED: 'bg-danger-bg text-danger-fg',
  NEEDS_ATTENTION: 'bg-warning-bg text-warning-fg',
  PENDING: 'bg-surface-subtle text-ink-secondary',
};

const EVIDENCE_BADGE = {
  AUTOMATED: 'bg-info-bg text-info-fg',
  MANUAL_VERIFIED: 'bg-violet-soft text-violet-text',
  PARTIAL: 'bg-warning-bg text-warning-fg',
  NOT_AVAILABLE: 'bg-surface-subtle text-ink-secondary',
};

export default function ProjectQualityDefense({ embedded = false, forcedTab = null }) {
  const { user } = useContext(AuthContext);
  const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';
  const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
  const selectedProjectId = activeProjectId ? String(activeProjectId) : '';

  const [audit, setAudit] = useState(null);
  const [defensePrep, setDefensePrep] = useState(null);
  const [qualityHistory, setQualityHistory] = useState([]);
  const [qualityConfig, setQualityConfig] = useState(null);
  const [activeTab, setActiveTab] = useState(forcedTab || 'quality');

  useEffect(() => {
    if (forcedTab) {
      setActiveTab(forcedTab);
    }
  }, [forcedTab]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [runningAudit, setRunningAudit] = useState(false);
  const [evaluatingQuality, setEvaluatingQuality] = useState(false);
  const [generatingDefense, setGeneratingDefense] = useState(false);

  // Phase 23 practice filters & answers
  const [difficultyFilter, setDifficultyFilter] = useState('ALL');
  const [categoryFilter, setCategoryFilter] = useState('ALL');
  const [practiceAnswers, setPracticeAnswers] = useState({});
  const [latestFeedback, setLatestFeedback] = useState({});
  const [itemDrafts, setItemDrafts] = useState({});

  const loadQualityConfig = useCallback(async () => {
    try {
      const res = await qualityService.getQualityConfig();
      setQualityConfig(res.data);
    } catch (_) {}
  }, []);

  useEffect(() => {
    loadQualityConfig();
  }, [loadQualityConfig]);

  const loadQualityAudit = useCallback(async (pid) => {
    if (!pid) return;
    setLoading(true);
    try {
      const res = await qualityService.getQualityAudit(pid);
      setAudit(res.data);
    } catch (e) {
      if (e.response?.status !== 404) {
        setError('Failed to load quality audit: ' + (e.response?.data?.message || e.message));
      }
      setAudit(null);
    } finally {
      setLoading(false);
    }
  }, []);

  const loadQualityEvalHistory = useCallback(async (pid) => {
    if (!pid) return;
    try {
      const res = await qualityService.getQualityHistory(pid);
      setQualityHistory(res.data || []);
    } catch (e) {
      if (e.response?.status && e.response.status !== 404) {
        setError('Failed to load quality evaluation history: ' + (e.response?.data?.message || e.message));
      }
      setQualityHistory([]);
    }
  }, []);

  const loadDefensePrep = useCallback(async (pid) => {
    if (!pid) return;
    try {
      const res = await qualityService.getDefensePrep(pid);
      setDefensePrep(res.data);
    } catch (e) {
      if (e.response?.status && e.response.status !== 404) {
        setError('Failed to load defense preparation guide: ' + (e.response?.data?.message || e.message));
      }
      setDefensePrep(null);
    }
  }, []);

  useEffect(() => {
    setAudit(null);
    setDefensePrep(null);
    setQualityHistory([]);
    setError('');
    setSuccess('');
    if (activeProjectId) {
      loadQualityAudit(activeProjectId);
      loadQualityEvalHistory(activeProjectId);
      loadDefensePrep(activeProjectId);
    }
  }, [activeProjectId, loadQualityAudit, loadQualityEvalHistory, loadDefensePrep]);

  const handleProjectChange = (pid) => {
    setActiveProjectId(pid);
  };

  const handleRunAudit = async () => {
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setRunningAudit(true);
    try {
      const res = await qualityService.runQualityAudit(selectedProjectId);
      setAudit(res.data);
      setSuccess('Quality Checks audit evaluated from project database records!');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setRunningAudit(false);
    }
  };

  const handleEvaluateQuality = async () => {
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setEvaluatingQuality(true);
    try {
      await qualityService.evaluateQuality(selectedProjectId);
      await loadQualityEvalHistory(selectedProjectId);
      await loadQualityAudit(selectedProjectId);
      setSuccess('Quality Score evaluation computed and stored!');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setEvaluatingQuality(false);
    }
  };

  const handleSaveConfig = async (e) => {
    e.preventDefault();
    if (!qualityConfig) return;
    setError(''); setSuccess('');
    try {
      const res = await qualityService.updateQualityConfig(qualityConfig);
      setQualityConfig(res.data);
      setSuccess('Quality evaluation weights updated!');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleGenerateDefense = async () => {
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setGeneratingDefense(true);
    try {
      const res = await qualityService.generateDefensePrep(selectedProjectId);
      setDefensePrep(res.data);
      setSuccess('Defense preparation guide & 15-category viva questions ready!');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setGeneratingDefense(false);
    }
  };

  const handleRegenerateDefense = async () => {
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setGeneratingDefense(true);
    try {
      const res = await qualityService.regenerateDefenseQuestions(selectedProjectId);
      setDefensePrep(res.data);
      setSuccess('Technical defense questions refreshed from latest project telemetry!');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setGeneratingDefense(false);
    }
  };

  const handleUpdateCheckItem = async (itemId, field, value, itemObj = null) => {
    setError(''); setSuccess('');
    try {
      const payload = { [field]: value };
      if (field === 'status' && itemObj) {
        const draft = itemDrafts[itemId];
        if (draft?.evidenceNotes !== undefined) payload.evidenceNotes = draft.evidenceNotes;
        else if (itemObj.evidenceNotes != null) payload.evidenceNotes = itemObj.evidenceNotes;
        if (draft?.artifactReference !== undefined) payload.artifactReference = draft.artifactReference;
        else if (itemObj.artifactReference != null) payload.artifactReference = itemObj.artifactReference;
      }
      const res = await qualityService.updateQualityCheckItem(itemId, payload);
      setAudit(res.data);
      setItemDrafts(prev => {
        const copy = { ...prev };
        delete copy[itemId];
        return copy;
      });
      setSuccess('Checklist item updated.');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleToggleSection = async (sectionKey) => {
    setError('');
    try {
      const res = await qualityService.toggleDefenseSection(selectedProjectId, sectionKey);
      setDefensePrep(res.data);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleUpdateVivaQuestion = async (qid, field, value) => {
    setError('');
    try {
      const res = await qualityService.updateVivaQuestion(qid, { [field]: value });
      setDefensePrep(res.data);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const handleSubmitPractice = async (qid) => {
    const answer = practiceAnswers[qid];
    if (!answer || !answer.trim()) return;
    setError(''); setSuccess('');
    try {
      const res = await qualityService.submitVivaPractice(qid, answer.trim());
      setLatestFeedback(prev => ({ ...prev, [qid]: res.data }));
      await loadDefensePrep(selectedProjectId);
      setSuccess(`Practice evaluated: ${res.data.scorePercentage}%`);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const overallScore = audit?.overallReadinessScore ?? null;
  const scoreColor = overallScore >= 80 ? 'text-success-fg' : overallScore >= 60 ? 'text-warning-fg' : 'text-danger-fg';
  const items = audit?.items || [];
  const latestEval = qualityHistory.length > 0 ? qualityHistory[0] : null;

  const allQuestions = defensePrep?.vivaQuestions || [];
  const uniqueCategories = ['ALL', ...Array.from(new Set(allQuestions.map(q => q.category).filter(Boolean)))];
  const filteredQuestions = allQuestions.filter(q =>
    (difficultyFilter === 'ALL' || q.difficulty === difficultyFilter)
    && (categoryFilter === 'ALL' || q.category === categoryFilter)
  );

  return (
    <div className={embedded ? '' : 'max-w-7xl mx-auto p-4'}>
      {!embedded && (
        <div className="mb-6">
          <h1 className="text-2xl font-bold text-ink-primary flex items-center gap-2.5"><Icon name="scale" className="w-6 h-6 text-primary" /><span>Quality Evaluation &amp; Technical Defense</span></h1>
          <p className="text-ink-secondary text-sm mt-1">
            Integrated Quality Checks, weighted Quality Score evaluation, and Viva Prep coach.
          </p>
        </div>
      )}

      {error && <div role="alert" className="mb-4 p-3 bg-danger-bg border border-danger/30 text-danger-fg rounded-control text-sm">{error}</div>}
      {success && <div role="status" className="mb-4 p-3 bg-success-bg border border-success/30 text-success-fg rounded-control text-sm">{success}</div>}

      {!embedded && (
        <div className="bg-surface rounded-card shadow-card border border-border p-4 mb-6">
          <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
        </div>
      )}

      {!selectedProjectId && !loading && !loadingProjects && user?.role === 'STUDENT' && (
        <EmptyProjectState />
      )}

      {selectedProjectId && (
        <>
          {!embedded && (
          <div className="flex border-b border-divider mb-6 overflow-x-auto">
            {[
              { key: 'quality', label: 'Quality Checks' },
              { key: 'evaluation', label: 'Quality Score' },
              { key: 'defense', label: 'Viva Prep & Defense' },
            ].map(tab => (
              <button key={tab.key} onClick={() => setActiveTab(tab.key)}
                className={`px-5 py-3 text-sm font-medium border-b-2 whitespace-nowrap transition-colors cursor-pointer ${activeTab === tab.key
                  ? 'border-primary text-primary' : 'border-transparent text-ink-secondary hover:text-ink-primary'}`}>
                {tab.label}
              </button>
            ))}
          </div>
          )}

          {/* Quality Audit Tab */}
          {activeTab === 'quality' && (
            <div className="space-y-5">
              <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="min-w-0 space-y-1">
                  <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                    <Icon name="checkCircle" className="w-3.5 h-3.5 text-accent" />
                    <span>Quality &amp; Verification</span>
                  </span>
                  <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark mt-1.5">Quality &amp; Readiness Audit</h2>
                  <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                    AUTOMATED checks inspect live DB records; MANUAL checks record peer/documentation verification evidence.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={handleRunAudit}
                  disabled={runningAudit}
                  className="min-h-[44px] bg-primary text-ink-on-dark px-4 py-2 rounded-control text-sm font-semibold hover:bg-primary-hover disabled:opacity-60 cursor-pointer shrink-0"
                >
                  {runningAudit ? 'Running...' : 'Run / Refresh Audit'}
                </button>
              </section>

              {loading && !audit && <p className="text-ink-muted-text text-sm">Loading...</p>}

              {audit && (
                <>
                  <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    <KpiCard
                      icon="checkCircle"
                      label="Audit Score"
                      value={overallScore != null ? `${overallScore}%` : 'Not available'}
                      sub={`Grade: ${audit.readinessGrade || 'Pending'}`}
                      tone={overallScore >= 80 ? 'success' : overallScore >= 60 ? 'warning' : 'danger'}
                    />
                    <KpiCard
                      icon="cpu"
                      label="Automated"
                      value={audit.automatedScore != null ? `${audit.automatedScore}%` : 'Not available'}
                      sub="Live database checks"
                      tone="info"
                    />
                    <KpiCard
                      icon="clipboardCheck"
                      label="Manual"
                      value={audit.manualScore != null ? `${audit.manualScore}%` : 'Not available'}
                      sub="Peer & docs evidence"
                      tone="primary"
                    />
                    <KpiCard
                      icon="layers"
                      label="Checklist Items"
                      value={items.length}
                      sub={`${items.filter((i) => i.status === 'PASSED').length} passed`}
                      tone="neutral"
                    />
                  </div>

                  <div className="bg-surface rounded-card shadow-card border border-border p-5 space-y-3">
                    {items.map(item => {
                      const isAuto = item.verificationMode === 'AUTOMATED';
                      return (
                        <div key={item.id} className={`p-4 rounded-card border min-w-0 ${isAuto ? 'border-info/25 bg-info-bg/40' : 'border-accent/25 bg-violet-soft/45'}`}>
                          <div className="flex flex-col sm:flex-row sm:items-start gap-3 min-w-0">
                            <span className={`text-xs px-2 py-0.5 rounded-full whitespace-nowrap font-semibold w-fit ${CHECK_STATUS_COLORS[item.status] || 'bg-surface-subtle text-ink-secondary'}`}>
                              {item.status}
                            </span>
                            <div className="flex-1 min-w-0">
                              <div className="flex items-center gap-2 flex-wrap mb-1">
                                <span className="text-sm font-medium text-ink-primary break-words">{item.title}</span>
                                <span className={`text-xs px-1.5 py-0.5 rounded font-medium ${isAuto ? 'bg-info-bg text-info-fg' : 'bg-violet-soft text-violet-text'}`}>
                                  {isAuto ? 'AUTOMATED' : 'MANUAL'}
                                </span>
                              </div>
                              {item.description && <p className="text-xs text-ink-secondary mb-2 break-words">{item.description}</p>}
                              {isAuto ? (
                                <p className="text-xs text-ink-primary bg-surface/90 p-2.5 rounded border border-info/20 break-words">{item.evidenceNotes}</p>
                              ) : (
                                  <div className="mt-2 space-y-2">
                                    <textarea
                                      value={itemDrafts[item.id]?.evidenceNotes ?? item.evidenceNotes ?? ''}
                                      onChange={e => setItemDrafts(prev => ({
                                        ...prev,
                                        [item.id]: { ...prev[item.id], evidenceNotes: e.target.value }
                                      }))}
                                      onBlur={e => handleUpdateCheckItem(item.id, 'evidenceNotes', e.target.value)}
                                      placeholder="Add manual inspection evidence (at least 12 meaningful characters before marking PASSED)..." rows={2}
                                      className="w-full min-h-[44px] px-3 py-2 border border-input-border bg-surface text-ink-primary rounded-control text-sm sm:text-xs" />
                                    <div className="flex flex-col sm:flex-row flex-wrap gap-2">
                                      <select value={item.status} onChange={e => handleUpdateCheckItem(item.id, 'status', e.target.value, item)}
                                        className="min-h-[44px] sm:min-h-[36px] text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-1.5 bg-surface text-ink-primary">
                                        <option value="PENDING">PENDING</option>
                                        <option value="PASSED">PASSED</option>
                                        <option value="NEEDS_ATTENTION">NEEDS_ATTENTION</option>
                                        <option value="FAILED">FAILED</option>
                                      </select>
                                      <input
                                        value={itemDrafts[item.id]?.artifactReference ?? item.artifactReference ?? ''}
                                        onChange={e => setItemDrafts(prev => ({
                                          ...prev,
                                          [item.id]: { ...prev[item.id], artifactReference: e.target.value }
                                        }))}
                                        onBlur={e => handleUpdateCheckItem(item.id, 'artifactReference', e.target.value)}
                                        placeholder="Artifact URL / file reference..." className="flex-1 min-h-[44px] sm:min-h-[36px] text-sm sm:text-xs border border-input-border bg-surface text-ink-primary rounded-control px-2.5 py-1.5" />
                                    </div>
                                    <p className="text-[11px] text-ink-muted-text">
                                      Substantive inspection evidence (&ge;12 chars, no placeholders) is required to mark PASSED.
                                    </p>
                                  </div>
                              )}
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </div>
          )}

          {/* Quality Evaluation Tab */}
          {activeTab === 'evaluation' && (
            <div className="space-y-6">
              <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6 flex flex-wrap items-center justify-between gap-4">
                <div className="min-w-0 space-y-1">
                  <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                    <Icon name="scale" className="w-3.5 h-3.5 text-accent" />
                    <span>Weighted Quality Evaluation</span>
                  </span>
                  <h2 className="text-lg sm:text-xl font-bold text-ink-on-dark mt-1.5">Quality Score — Comprehensive Evaluation</h2>
                  <p className="text-sm sm:text-xs text-ink-secondary-on-dark">
                    Combines Quality Checks and traceability matrix with configurable weights. Unavailable static-code checks stay NOT_AVAILABLE.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={handleEvaluateQuality}
                  disabled={evaluatingQuality}
                  className="min-h-[44px] bg-primary text-ink-on-dark px-4 py-2 rounded-control text-sm font-semibold hover:bg-primary-hover disabled:opacity-60 cursor-pointer shrink-0"
                >
                  {evaluatingQuality ? 'Evaluating...' : 'Run Quality Evaluation'}
                </button>
              </section>

              {latestEval ? (
                <div className="space-y-5">
                  <div className="bg-surface rounded-card shadow-card border border-border p-5 flex flex-wrap items-center justify-between gap-4">
                    <div className="min-w-0">
                      <div className="text-xs text-ink-muted-text uppercase font-semibold">Overall Weighted Quality</div>
                      <div className="text-4xl font-bold text-primary mt-1 tabular-nums">
                        {latestEval.overallQualityScore}%
                        {latestEval.scoreDeltaFromPrevious != null && (
                          <span className={`ml-3 text-sm font-semibold ${latestEval.scoreDeltaFromPrevious >= 0 ? 'text-success-fg' : 'text-danger-fg'}`}>
                            ({latestEval.scoreDeltaFromPrevious >= 0 ? '+' : ''}{latestEval.scoreDeltaFromPrevious}%)
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-ink-secondary mt-1 break-words">{latestEval.methodologyNotes}</p>
                    </div>
                  </div>

                  {(latestEval.categories || []).length > 0 && (
                    <ChartWrapper
                      title="Quality Category Telemetry"
                      subtitle="Measured weighted scores (missing static checks remain unmeasured)"
                      items={(latestEval.categories || []).map((cat) => ({
                        label: cat.category,
                        value: cat.score != null ? Math.round(cat.score) : 0,
                        text: cat.score != null ? `${cat.score}% (${cat.weight}% wt)` : `NOT_AVAILABLE (${cat.weight}% wt)`,
                        tone: cat.score == null ? 'neutral' : cat.score >= 80 ? 'success' : cat.score >= 60 ? 'primary' : 'warning',
                      }))}
                      valueSuffix="%"
                      ariaLabel="Quality category breakdown chart"
                    />
                  )}

                  {/* Category bars */}
                  <div className="bg-surface rounded-card shadow-card border border-border p-5 space-y-3">
                    <h3 className="font-semibold text-ink-primary text-sm">Category Breakdown & Evidence Transparency</h3>
                    {(latestEval.categories || []).map(cat => (
                      <div key={cat.category} className="p-3 bg-surface-secondary rounded-control border border-border">
                        <div className="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                          <div className="flex items-center gap-2">
                            <span className="font-medium text-sm text-ink-primary">{cat.category}</span>
                            <span className={`text-[11px] px-2 py-0.5 rounded-full font-medium ${EVIDENCE_BADGE[cat.evidenceMode] || 'bg-surface-subtle text-ink-secondary'}`}>
                              {cat.evidenceMode}
                            </span>
                            <span className="text-xs text-ink-muted-text">Weight: {cat.weight}%</span>
                          </div>
                          <span className="text-sm font-bold text-ink-primary">
                            {cat.score != null ? `${cat.score}%` : 'NOT_AVAILABLE'}
                          </span>
                        </div>
                        {cat.score != null && (
                          <div role="progressbar" aria-label={`${cat.category} score`} aria-valuenow={Math.round(cat.score)} aria-valuemin={0} aria-valuemax={100} className="w-full bg-surface-subtle rounded-full h-2.5 mb-1">
                            <div className="bg-accent h-2 rounded-full" style={{ width: `${Math.min(100, cat.score)}%` }} />
                          </div>
                        )}
                        <div className="text-xs text-ink-secondary">{cat.dataSource} — {cat.statusNote}</div>
                      </div>
                    ))}
                  </div>

                  {/* Gaps & Recommendations */}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="bg-surface rounded-card shadow-card border border-border p-4">
                      <h3 className="font-semibold text-sm text-danger-fg mb-2">Identified Quality Gaps</h3>
                      <ul className="list-disc list-inside text-xs text-ink-secondary space-y-1">
                        {(latestEval.gaps || []).map((g, i) => <li key={i}>{g}</li>)}
                      </ul>
                    </div>
                    <div className="bg-surface rounded-card shadow-card border border-border p-4">
                      <h3 className="font-semibold text-sm text-success-fg mb-2">Actionable Recommendations</h3>
                      <ul className="list-disc list-inside text-xs text-ink-secondary space-y-1">
                        {(latestEval.recommendations || []).map((r, i) => <li key={i}>{r}</li>)}
                      </ul>
                    </div>
                  </div>

                  {/* History Table */}
                  {qualityHistory.length > 0 && (
                    <div className="bg-surface rounded-card shadow-card border border-border p-4 space-y-3">
                      <h3 className="font-semibold text-sm text-ink-primary">Evaluation History Over Time</h3>
                      <Table stackOnMobile ariaLabel="Quality evaluation history over time">
                        <TableHead>
                          <TableRow>
                            <TableHeader>Evaluated At</TableHeader>
                            <TableHeader className="text-right">Overall</TableHeader>
                            <TableHeader className="text-right">Req Cov</TableHeader>
                            <TableHeader className="text-right">Testing</TableHeader>
                            <TableHeader className="text-right">Docs</TableHeader>
                            <TableHeader className="text-right">Arch</TableHeader>
                            <TableHeader className="text-right">Security</TableHeader>
                            <TableHeader className="text-right">Code</TableHeader>
                          </TableRow>
                        </TableHead>
                        <TableBody>
                          {qualityHistory.map(h => {
                            const byCat = Object.fromEntries((h.categories || []).map(c => [c.category, c.score]));
                            return (
                              <TableRow key={h.id} className="text-xs">
                                <TableCell label="Evaluated At" className="text-ink-secondary">{h.evaluatedAt ? new Date(h.evaluatedAt).toLocaleString() : ''}</TableCell>
                                <TableCell label="Overall" className="text-right font-bold text-primary">{h.overallQualityScore}%</TableCell>
                                <TableCell label="Req Cov" className="text-right">{byCat['Requirement Coverage'] != null ? `${byCat['Requirement Coverage']}%` : 'N/A'}</TableCell>
                                <TableCell label="Testing" className="text-right">{byCat['Testing Completeness'] != null ? `${byCat['Testing Completeness']}%` : 'N/A'}</TableCell>
                                <TableCell label="Docs" className="text-right">{byCat['Documentation Completeness'] != null ? `${byCat['Documentation Completeness']}%` : 'N/A'}</TableCell>
                                <TableCell label="Arch" className="text-right">{byCat['Architecture Quality'] != null ? `${byCat['Architecture Quality']}%` : 'N/A'}</TableCell>
                                <TableCell label="Security" className="text-right">{byCat['Security Checklist'] != null ? `${byCat['Security Checklist']}%` : 'N/A'}</TableCell>
                                <TableCell label="Code" className="text-right">{byCat['Code Quality Indicators'] != null ? `${byCat['Code Quality Indicators']}%` : 'NOT_AVAILABLE'}</TableCell>
                              </TableRow>
                            );
                          })}
                        </TableBody>
                      </Table>
                    </div>
                  )}
                </div>
              ) : (
                <div className="bg-surface rounded-card shadow-card border border-border p-8 text-center text-ink-muted-text">
                  No evaluation history yet. Click "Run Quality Evaluation" to generate your baseline quality evaluation.
                </div>
              )}

              {/* Admin Configurable Weights */}
              {isAdmin && qualityConfig && (
                <form onSubmit={handleSaveConfig} className="bg-surface-secondary border border-border rounded-card p-4 space-y-3">
                  <div className="text-sm font-semibold text-ink-primary">Admin Quality Weight Configuration (Must Sum to 100%)</div>
                  <div className="grid grid-cols-2 md:grid-cols-6 gap-2 text-xs">
                    {[
                      ['reqCoverageWeight', 'Req Coverage'],
                      ['testingWeight', 'Testing'],
                      ['documentationWeight', 'Documentation'],
                      ['architectureWeight', 'Architecture'],
                      ['securityWeight', 'Security'],
                      ['codeQualityWeight', 'Code Quality'],
                    ].map(([field, label]) => (
                      <div key={field}>
                        <label className="text-ink-secondary block mb-1">{label}</label>
                        <input type="number" step="0.5" value={qualityConfig[field]}
                          onChange={e => setQualityConfig(c => ({ ...c, [field]: Number(e.target.value) }))}
                          className="w-full px-2 py-1 border border-input-border rounded bg-surface text-ink-primary" />
                      </div>
                    ))}
                  </div>
                  <button type="submit" className="bg-navy text-ink-on-dark px-4 py-1.5 rounded-control text-xs font-medium hover:bg-sidebar-hover cursor-pointer">
                    Save Quality Weights
                  </button>
                </form>
              )}
            </div>
          )}

          {/* Defense Tab */}
          {activeTab === 'defense' && (
            <div className="space-y-4 min-w-0">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-ink-primary">Technical Defense Preparation & Viva Practice</h2>
                <div className="flex flex-wrap gap-2 w-full sm:w-auto">
                  <button onClick={handleGenerateDefense} disabled={generatingDefense}
                    className="min-h-[44px] w-full sm:w-auto bg-accent text-ink-on-dark px-4 py-2 rounded-control text-sm font-semibold hover:bg-accent-hover disabled:opacity-60 cursor-pointer">
                    {generatingDefense ? 'Loading...' : 'Generate / Load Defense'}
                  </button>
                  {defensePrep && (
                    <button onClick={handleRegenerateDefense} disabled={generatingDefense}
                      className="min-h-[44px] w-full sm:w-auto bg-primary text-ink-on-dark px-4 py-2 rounded-control text-sm font-semibold hover:bg-primary-hover disabled:opacity-60 cursor-pointer">
                      Refresh 15-Category Questions
                    </button>
                  )}
                </div>
              </div>

              {defensePrep && (
                <>
                  <div className="bg-surface rounded-card shadow-card border border-border p-4 sm:p-5 min-w-0">
                    <div className="flex flex-wrap justify-between gap-2 text-xs text-ink-secondary mb-1">
                      <span className="min-w-0 break-words">Defense Readiness ({defensePrep.completedSections?.length ?? 0}/{defensePrep.reportSections?.length ?? 0} sections · {defensePrep.masteredQuestionsCount ?? 0}/{defensePrep.totalQuestionsCount ?? 0} viva mastered)</span>
                      <span className="font-semibold text-ink-primary shrink-0">{defensePrep.preparationProgressPercentage ?? 0}%</span>
                    </div>
                    <div className="w-full bg-surface-subtle rounded-full h-2.5 overflow-hidden">
                      <div className="bg-accent h-2.5 rounded-full" style={{ width: `${Math.min(100, defensePrep.preparationProgressPercentage ?? 0)}%` }} />
                    </div>
                  </div>

                  {/* Report sections */}
                  {defensePrep.reportSections?.length > 0 && (
                    <div className="bg-surface rounded-card shadow-card border border-border p-4 sm:p-5 min-w-0">
                      <h3 className="font-semibold text-ink-primary mb-3 flex items-center gap-2"><Icon name="fileCheck" className="w-4 h-4 text-primary shrink-0" /><span>Project Report Sections</span></h3>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        {defensePrep.reportSections.map((sec, idx) => {
                          const done = (defensePrep.completedSections || []).includes(sec.key);
                          return (
                            <div key={sec.key || idx} className={`p-3 rounded-control border min-w-0 ${done ? 'bg-success-bg/70 border-success/30' : 'bg-surface-secondary border-border'}`}>
                              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-2.5 min-w-0">
                                <div className="min-w-0 flex-1">
                                  <div className="text-xs font-semibold text-ink-primary break-words">{sec.title}</div>
                                  <p className="text-xs text-ink-secondary mt-1 break-words leading-relaxed">{sec.guidance}</p>
                                </div>
                                <button onClick={() => handleToggleSection(sec.key)}
                                  className={`min-h-[44px] min-w-[44px] sm:min-h-[34px] text-xs px-3 py-1.5 rounded-control font-medium cursor-pointer shrink-0 self-start ${done ? 'bg-success text-ink-on-dark' : 'bg-surface-subtle text-ink-secondary hover:text-ink-primary'}`}>
                                  {done ? 'Done' : 'Mark Done'}
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  )}

                  {/* Viva Questions with Filters & Practice Mode */}
                  <div className="bg-surface rounded-card shadow-card border border-border p-4 sm:p-5 space-y-4 min-w-0">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 min-w-0">
                      <h3 className="font-semibold text-ink-primary flex items-center gap-2 min-w-0"><Icon name="graduationCap" className="w-4 h-4 text-primary shrink-0" /><span className="break-words">Technical Viva Practice ({filteredQuestions.length} questions)</span></h3>
                      <div className="flex flex-col sm:flex-row gap-2 w-full sm:w-auto min-w-0">
                        <select aria-label="Filter by difficulty" value={difficultyFilter} onChange={e => setDifficultyFilter(e.target.value)}
                          className="min-h-[44px] sm:min-h-[36px] w-full sm:w-auto text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-2 sm:py-1 bg-surface text-ink-primary min-w-0">
                          <option value="ALL">All Difficulties</option>
                          <option value="BEGINNER">BEGINNER</option>
                          <option value="INTERMEDIATE">INTERMEDIATE</option>
                          <option value="ADVANCED">ADVANCED</option>
                        </select>
                        <select aria-label="Filter by category" value={categoryFilter} onChange={e => setCategoryFilter(e.target.value)}
                          className="min-h-[44px] sm:min-h-[36px] w-full sm:w-auto max-w-full text-sm sm:text-xs border border-input-border rounded-control px-2.5 py-2 sm:py-1 bg-surface text-ink-primary min-w-0">
                          {uniqueCategories.map(c => <option key={c} value={c}>{c}</option>)}
                        </select>
                      </div>
                    </div>

                    {filteredQuestions.map(q => {
                      const fb = latestFeedback[q.id] || (q.practiceHistory && q.practiceHistory[0]);
                      return (
                        <div key={q.id} className={`p-4 rounded-card border min-w-0 ${q.isMastered ? 'border-success/30 bg-success-bg/40' : 'border-border bg-surface'}`}>
                          <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-2.5 mb-2 min-w-0">
                            <div className="flex flex-wrap items-center gap-2 min-w-0">
                              <span className="text-sm font-semibold text-ink-primary break-words">{q.question}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-info-bg text-info-fg rounded-full font-medium break-words">{q.category}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-warning-bg text-warning-fg rounded-full font-medium">{q.difficulty}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-surface-subtle text-ink-secondary rounded-full">{q.generationSource || 'RULE_BASED'}</span>
                            </div>
                            <button onClick={() => handleUpdateVivaQuestion(q.id, 'isMastered', !q.isMastered)}
                              className={`min-h-[44px] min-w-[44px] sm:min-h-[34px] text-xs px-3 py-1.5 rounded-control font-medium cursor-pointer shrink-0 self-start ${q.isMastered ? 'bg-success text-ink-on-dark' : 'bg-surface-subtle text-ink-secondary hover:text-ink-primary'}`}>
                              {q.isMastered ? 'Mastered' : 'Mark Mastered'}
                            </button>
                          </div>

                          <div className="text-[11px] text-ink-muted-text mb-2 break-words">
                            Component: <span className="font-medium text-ink-secondary">{q.relatedComponent || 'Project Architecture'}</span> · Source: <span className="font-medium text-ink-secondary">{q.sourceOfInformation || 'Project Telemetry'}</span>
                          </div>

                          {q.keyPoints?.length > 0 && (
                            <div className="flex flex-wrap gap-1.5 mb-2">
                              {q.keyPoints.map((kp, idx) => (
                                <span key={idx} className="text-[11px] px-2 py-0.5 bg-accent-soft text-primary rounded border border-primary/20 break-words">
                                  • {kp}
                                </span>
                              ))}
                            </div>
                          )}

                          <details className="mb-3 text-xs bg-surface-secondary p-2.5 rounded-control border border-border min-w-0">
                            <summary className="cursor-pointer font-medium text-ink-primary py-1">View Suggested Answer</summary>
                            <p className="mt-1.5 text-ink-secondary leading-relaxed break-words">{q.suggestedAnswer}</p>
                          </details>

                          <div className="space-y-2 min-w-0">
                            <textarea
                              aria-label="Practice answer"
                              value={practiceAnswers[q.id] ?? q.studentPracticeNotes ?? ''}
                              onChange={e => setPracticeAnswers(a => ({ ...a, [q.id]: e.target.value }))}
                              placeholder="Type your spoken/written viva defense answer for key-point evaluation..."
                              rows={2}
                              className="w-full px-3 py-2 border border-input-border bg-surface text-ink-primary rounded-control text-sm sm:text-xs"
                            />
                            <div className="flex flex-wrap items-center justify-between gap-2">
                              <button onClick={() => handleSubmitPractice(q.id)}
                                className="min-h-[44px] sm:min-h-[38px] bg-primary text-ink-on-dark px-4 py-2 sm:py-1.5 rounded-control text-sm sm:text-xs font-semibold hover:bg-primary-hover cursor-pointer">
                                Evaluate Answer
                              </button>
                              {q.practiceHistory?.length > 0 && (
                                <span className="text-[11px] text-ink-muted-text">Attempts: {q.practiceHistory.length}</span>
                              )}
                            </div>

                            {fb && (
                              <div className="p-2.5 bg-accent-soft/75 border border-primary/20 rounded-control text-xs space-y-1 break-words">
                                <div className="font-semibold text-primary">Score: {fb.scorePercentage}% — {fb.feedbackSummary}</div>
                                {fb.matchedKeyPoints?.length > 0 && (
                                  <div className="text-success-fg">Matched: {fb.matchedKeyPoints.join(', ')}</div>
                                )}
                                {fb.missingKeyPoints?.length > 0 && (
                                  <div className="text-warning-fg">Missing: {fb.missingKeyPoints.join(', ')}</div>
                                )}
                              </div>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </div>
          )}
        </>
      )}

      {/* Next Step Journey Card */}
      {!embedded && (
      <div className="mt-8 bg-accent-soft/75 border border-primary/20 rounded-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-primary">Next Step</p>
          <h3 className="text-base font-bold text-ink-primary mt-0.5">Generate your final readiness report</h3>
          <p className="text-xs text-ink-secondary mt-0.5">
            Consolidate feasibility, roadmap, risk, traceability, quality, and defense evidence into your final readiness assessment.
          </p>
        </div>
        <Link
          to="/readiness"
          className={buttonClasses({ variant: 'primary', size: 'md', className: 'shrink-0' })}
        >
          <span>Next: Final Readiness Report</span>
          <Icon name="arrowRight" className="w-4 h-4" />
        </Link>
      </div>
      )}
    </div>
  );
}
