import React, { useState, useEffect, useCallback, useContext } from 'react';
import { Link } from 'react-router-dom';
import qualityService from '../services/qualityService';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';

const CHECK_STATUS_COLORS = {
  PASSED: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  NEEDS_ATTENTION: 'bg-yellow-100 text-yellow-700',
  PENDING: 'bg-gray-100 text-gray-600',
};

const EVIDENCE_BADGE = {
  AUTOMATED: 'bg-blue-100 text-blue-700',
  MANUAL_VERIFIED: 'bg-purple-100 text-purple-700',
  PARTIAL: 'bg-amber-100 text-amber-800',
  NOT_AVAILABLE: 'bg-gray-200 text-gray-700',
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
  const scoreColor = overallScore >= 80 ? 'text-green-600' : overallScore >= 60 ? 'text-yellow-600' : 'text-red-600';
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
          <h1 className="text-2xl font-bold text-gray-900">🎯 Quality Evaluation & Technical Defense</h1>
          <p className="text-gray-500 text-sm mt-1">
            Integrated Quality Checks, weighted Quality Score evaluation, and Viva Prep coach.
          </p>
        </div>
      )}

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      {!embedded && (
        <div className="bg-white rounded-xl shadow-sm border p-4 mb-6">
          <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
        </div>
      )}

      {!selectedProjectId && !loading && !loadingProjects && user?.role === 'STUDENT' && (
        <EmptyProjectState />
      )}

      {selectedProjectId && (
        <>
          {!embedded && (
          <div className="flex border-b mb-6 overflow-x-auto">
            {[
              { key: 'quality', label: '✅ Quality Checks' },
              { key: 'evaluation', label: '📊 Quality Score' },
              { key: 'defense', label: '🎓 Viva Prep & Defense' },
            ].map(tab => (
              <button key={tab.key} onClick={() => setActiveTab(tab.key)}
                className={`px-5 py-3 text-sm font-medium border-b-2 whitespace-nowrap transition-colors ${activeTab === tab.key
                  ? 'border-blue-600 text-blue-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
                {tab.label}
              </button>
            ))}
          </div>
          )}

          {/* Phase 18 Quality Audit Tab */}
          {activeTab === 'quality' && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-lg font-semibold text-gray-800">Quality & Readiness Audit</h2>
                  <p className="text-xs text-gray-400">
                    AUTOMATED checks inspect live DB records; MANUAL checks record peer/documentation verification evidence.
                  </p>
                </div>
                <button onClick={handleRunAudit} disabled={runningAudit}
                  className="bg-blue-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-blue-700 disabled:opacity-60">
                  {runningAudit ? '⏳ Running...' : '▶ Run / Refresh Audit'}
                </button>
              </div>

              {loading && !audit && <p className="text-gray-400 text-sm">Loading...</p>}

              {audit && (
                <>
                  <div className="bg-white rounded-xl shadow-sm border p-5">
                    <div className="flex flex-wrap items-center gap-6">
                      <div className="text-center min-w-28">
                        <div className={`text-4xl font-bold ${scoreColor}`}>{overallScore != null ? `${overallScore}%` : 'N/A'}</div>
                        <div className="text-xs text-gray-500 mt-1">Audit Score</div>
                      </div>
                      <div className="flex-1 grid grid-cols-2 sm:grid-cols-3 gap-3 text-sm">
                        <div><span className="text-gray-500">Grade:</span> <span className="font-semibold">{audit.readinessGrade}</span></div>
                        <div><span className="text-gray-500">Automated:</span> <span className="font-semibold">{audit.automatedScore}%</span></div>
                        <div><span className="text-gray-500">Manual:</span> <span className="font-semibold">{audit.manualScore}%</span></div>
                      </div>
                    </div>
                  </div>

                  <div className="bg-white rounded-xl shadow-sm border p-5 space-y-3">
                    {items.map(item => {
                      const isAuto = item.verificationMode === 'AUTOMATED';
                      return (
                        <div key={item.id} className={`p-4 rounded-xl border ${isAuto ? 'border-blue-100 bg-blue-50/30' : 'border-purple-100 bg-purple-50/20'}`}>
                          <div className="flex items-start gap-3">
                            <span className={`text-xs px-2 py-0.5 rounded-full whitespace-nowrap ${CHECK_STATUS_COLORS[item.status] || 'bg-gray-100'}`}>
                              {item.status}
                            </span>
                            <div className="flex-1">
                              <div className="flex items-center gap-2 flex-wrap mb-1">
                                <span className="text-sm font-medium text-gray-900">{item.title}</span>
                                <span className={`text-xs px-1.5 py-0.5 rounded ${isAuto ? 'bg-blue-100 text-blue-700' : 'bg-purple-100 text-purple-700'}`}>
                                  {isAuto ? '🤖 AUTOMATED' : '👤 MANUAL'}
                                </span>
                              </div>
                              {item.description && <p className="text-xs text-gray-500 mb-2">{item.description}</p>}
                              {isAuto ? (
                                <p className="text-xs text-gray-700 bg-white/80 p-2 rounded border border-blue-100">{item.evidenceNotes}</p>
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
                                      className="w-full px-3 py-2 border rounded-lg text-xs" />
                                    <div className="flex flex-wrap gap-2">
                                      <select value={item.status} onChange={e => handleUpdateCheckItem(item.id, 'status', e.target.value, item)}
                                        className="text-xs border rounded-lg px-2 py-1 bg-white">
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
                                        placeholder="Artifact URL / file reference..." className="flex-1 text-xs border rounded-lg px-2 py-1" />
                                    </div>
                                    <p className="text-[11px] text-gray-400">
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

          {/* Phase 22 Quality Evaluation Tab */}
          {activeTab === 'evaluation' && (
            <div className="space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="text-lg font-semibold text-gray-800">Quality Score — Comprehensive Evaluation</h2>
                  <p className="text-xs text-gray-500">
                    Combines Quality Checks and traceability matrix with configurable weights. Unavailable static-code checks stay NOT_AVAILABLE.
                  </p>
                </div>
                <button onClick={handleEvaluateQuality} disabled={evaluatingQuality}
                  className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-indigo-700 disabled:opacity-60">
                  {evaluatingQuality ? '⏳ Evaluating...' : '📊 Run Quality Evaluation'}
                </button>
              </div>

              {latestEval ? (
                <div className="space-y-4">
                  <div className="bg-white rounded-xl shadow-sm border p-5 flex flex-wrap items-center justify-between gap-4">
                    <div>
                      <div className="text-xs text-gray-500 uppercase">Overall Weighted Quality</div>
                      <div className="text-4xl font-bold text-indigo-700 mt-1">
                        {latestEval.overallQualityScore}%
                        {latestEval.scoreDeltaFromPrevious != null && (
                          <span className={`ml-3 text-sm font-semibold ${latestEval.scoreDeltaFromPrevious >= 0 ? 'text-green-600' : 'text-red-600'}`}>
                            ({latestEval.scoreDeltaFromPrevious >= 0 ? '+' : ''}{latestEval.scoreDeltaFromPrevious}%)
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-gray-500 mt-1">{latestEval.methodologyNotes}</p>
                    </div>
                  </div>

                  {/* Category bars */}
                  <div className="bg-white rounded-xl shadow-sm border p-5 space-y-3">
                    <h3 className="font-semibold text-gray-800 text-sm">Category Breakdown & Evidence Transparency</h3>
                    {(latestEval.categories || []).map(cat => (
                      <div key={cat.category} className="p-3 bg-gray-50 rounded-lg border border-gray-100">
                        <div className="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                          <div className="flex items-center gap-2">
                            <span className="font-medium text-sm text-gray-900">{cat.category}</span>
                            <span className={`text-[11px] px-2 py-0.5 rounded-full font-medium ${EVIDENCE_BADGE[cat.evidenceMode] || 'bg-gray-100'}`}>
                              {cat.evidenceMode}
                            </span>
                            <span className="text-xs text-gray-400">Weight: {cat.weight}%</span>
                          </div>
                          <span className="text-sm font-bold text-gray-800">
                            {cat.score != null ? `${cat.score}%` : 'NOT_AVAILABLE'}
                          </span>
                        </div>
                        {cat.score != null && (
                          <div className="w-full bg-gray-200 rounded-full h-2 mb-1">
                            <div className="bg-indigo-600 h-2 rounded-full" style={{ width: `${Math.min(100, cat.score)}%` }} />
                          </div>
                        )}
                        <div className="text-xs text-gray-500">{cat.dataSource} — {cat.statusNote}</div>
                      </div>
                    ))}
                  </div>

                  {/* Gaps & Recommendations */}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="bg-white rounded-xl shadow-sm border p-4">
                      <h3 className="font-semibold text-sm text-red-700 mb-2">Identified Quality Gaps</h3>
                      <ul className="list-disc list-inside text-xs text-gray-700 space-y-1">
                        {(latestEval.gaps || []).map((g, i) => <li key={i}>{g}</li>)}
                      </ul>
                    </div>
                    <div className="bg-white rounded-xl shadow-sm border p-4">
                      <h3 className="font-semibold text-sm text-emerald-700 mb-2">Actionable Recommendations</h3>
                      <ul className="list-disc list-inside text-xs text-gray-700 space-y-1">
                        {(latestEval.recommendations || []).map((r, i) => <li key={i}>{r}</li>)}
                      </ul>
                    </div>
                  </div>

                  {/* History Table */}
                  {qualityHistory.length > 0 && (
                    <div className="bg-white rounded-xl shadow-sm border p-4 overflow-x-auto">
                      <h3 className="font-semibold text-sm text-gray-800 mb-3">Evaluation History Over Time</h3>
                      <table className="w-full text-xs">
                        <thead>
                          <tr className="border-b text-gray-500">
                            <th className="p-2 text-left">Evaluated At</th>
                            <th className="p-2 text-right">Overall</th>
                            <th className="p-2 text-right">Req Cov</th>
                            <th className="p-2 text-right">Testing</th>
                            <th className="p-2 text-right">Docs</th>
                            <th className="p-2 text-right">Arch</th>
                            <th className="p-2 text-right">Security</th>
                            <th className="p-2 text-right">Code</th>
                          </tr>
                        </thead>
                        <tbody>
                          {qualityHistory.map(h => {
                            const byCat = Object.fromEntries((h.categories || []).map(c => [c.category, c.score]));
                            return (
                              <tr key={h.id} className="border-b last:border-0">
                                <td className="p-2 text-gray-600">{h.evaluatedAt ? new Date(h.evaluatedAt).toLocaleString() : ''}</td>
                                <td className="p-2 text-right font-bold text-indigo-700">{h.overallQualityScore}%</td>
                                <td className="p-2 text-right">{byCat['Requirement Coverage'] != null ? `${byCat['Requirement Coverage']}%` : 'N/A'}</td>
                                <td className="p-2 text-right">{byCat['Testing Completeness'] != null ? `${byCat['Testing Completeness']}%` : 'N/A'}</td>
                                <td className="p-2 text-right">{byCat['Documentation Completeness'] != null ? `${byCat['Documentation Completeness']}%` : 'N/A'}</td>
                                <td className="p-2 text-right">{byCat['Architecture Quality'] != null ? `${byCat['Architecture Quality']}%` : 'N/A'}</td>
                                <td className="p-2 text-right">{byCat['Security Checklist'] != null ? `${byCat['Security Checklist']}%` : 'N/A'}</td>
                                <td className="p-2 text-right">{byCat['Code Quality Indicators'] != null ? `${byCat['Code Quality Indicators']}%` : 'NOT_AVAILABLE'}</td>
                              </tr>
                            );
                          })}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              ) : (
                <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
                  No evaluation history yet. Click "Run Quality Evaluation" to generate your baseline quality evaluation.
                </div>
              )}

              {/* Admin Configurable Weights */}
              {isAdmin && qualityConfig && (
                <form onSubmit={handleSaveConfig} className="bg-slate-50 border rounded-xl p-4 space-y-3">
                  <div className="text-sm font-semibold text-gray-800">Admin Quality Weight Configuration (Must Sum to 100%)</div>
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
                        <label className="text-gray-600 block mb-1">{label}</label>
                        <input type="number" step="0.5" value={qualityConfig[field]}
                          onChange={e => setQualityConfig(c => ({ ...c, [field]: Number(e.target.value) }))}
                          className="w-full px-2 py-1 border rounded bg-white" />
                      </div>
                    ))}
                  </div>
                  <button type="submit" className="bg-slate-800 text-white px-4 py-1.5 rounded text-xs hover:bg-slate-900">
                    Save Quality Weights
                  </button>
                </form>
              )}
            </div>
          )}

          {/* Phase 18 + 23 Defense Tab */}
          {activeTab === 'defense' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-lg font-semibold text-gray-800">Technical Defense Preparation & Viva Practice</h2>
                <div className="flex gap-2">
                  <button onClick={handleGenerateDefense} disabled={generatingDefense}
                    className="bg-purple-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-purple-700 disabled:opacity-60">
                    {generatingDefense ? '⏳ Loading...' : '✨ Generate / Load Defense'}
                  </button>
                  {defensePrep && (
                    <button onClick={handleRegenerateDefense} disabled={generatingDefense}
                      className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-indigo-700 disabled:opacity-60">
                      🔄 Refresh 15-Category Questions
                    </button>
                  )}
                </div>
              </div>

              {defensePrep && (
                <>
                  <div className="bg-white rounded-xl shadow-sm border p-5">
                    <div className="flex justify-between text-xs text-gray-500 mb-1">
                      <span>Defense Readiness ({defensePrep.completedSections?.length ?? 0}/{defensePrep.reportSections?.length ?? 0} sections · {defensePrep.masteredQuestionsCount ?? 0}/{defensePrep.totalQuestionsCount ?? 0} viva mastered)</span>
                      <span>{defensePrep.preparationProgressPercentage ?? 0}%</span>
                    </div>
                    <div className="w-full bg-gray-200 rounded-full h-2.5">
                      <div className="bg-purple-600 h-2.5 rounded-full" style={{ width: `${Math.min(100, defensePrep.preparationProgressPercentage ?? 0)}%` }} />
                    </div>
                  </div>

                  {/* Report sections */}
                  {defensePrep.reportSections?.length > 0 && (
                    <div className="bg-white rounded-xl shadow-sm border p-5">
                      <h3 className="font-semibold text-gray-800 mb-3">📄 Project Report Sections</h3>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        {defensePrep.reportSections.map((sec, idx) => {
                          const done = (defensePrep.completedSections || []).includes(sec.key);
                          return (
                            <div key={sec.key || idx} className={`p-3 rounded-lg border ${done ? 'bg-green-50 border-green-200' : 'bg-gray-50 border-gray-100'}`}>
                              <div className="flex items-start justify-between gap-2">
                                <div>
                                  <div className="text-xs font-semibold text-gray-800">{sec.title}</div>
                                  <p className="text-xs text-gray-600 mt-1">{sec.guidance}</p>
                                </div>
                                <button onClick={() => handleToggleSection(sec.key)}
                                  className={`text-xs px-2 py-1 rounded ${done ? 'bg-green-600 text-white' : 'bg-gray-200 text-gray-700'}`}>
                                  {done ? '✅' : 'Done'}
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  )}

                  {/* Viva Questions with Filters & Practice Mode */}
                  <div className="bg-white rounded-xl shadow-sm border p-5 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <h3 className="font-semibold text-gray-800">🎤 Technical Viva Practice ({filteredQuestions.length} questions)</h3>
                      <div className="flex gap-2">
                        <select value={difficultyFilter} onChange={e => setDifficultyFilter(e.target.value)}
                          className="text-xs border rounded px-2 py-1 bg-white">
                          <option value="ALL">All Difficulties</option>
                          <option value="BEGINNER">BEGINNER</option>
                          <option value="INTERMEDIATE">INTERMEDIATE</option>
                          <option value="ADVANCED">ADVANCED</option>
                        </select>
                        <select value={categoryFilter} onChange={e => setCategoryFilter(e.target.value)}
                          className="text-xs border rounded px-2 py-1 bg-white">
                          {uniqueCategories.map(c => <option key={c} value={c}>{c}</option>)}
                        </select>
                      </div>
                    </div>

                    {filteredQuestions.map(q => {
                      const fb = latestFeedback[q.id] || (q.practiceHistory && q.practiceHistory[0]);
                      return (
                        <div key={q.id} className={`p-4 rounded-xl border ${q.isMastered ? 'border-green-200 bg-green-50/30' : 'border-gray-200'}`}>
                          <div className="flex flex-wrap items-start justify-between gap-2 mb-2">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-semibold text-gray-900">{q.question}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-blue-100 text-blue-700 rounded-full">{q.category}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-orange-100 text-orange-700 rounded-full">{q.difficulty}</span>
                              <span className="text-[11px] px-2 py-0.5 bg-gray-100 text-gray-600 rounded-full">{q.generationSource || 'RULE_BASED'}</span>
                            </div>
                            <button onClick={() => handleUpdateVivaQuestion(q.id, 'isMastered', !q.isMastered)}
                              className={`text-xs px-2.5 py-1 rounded ${q.isMastered ? 'bg-green-600 text-white' : 'bg-gray-200 text-gray-700'}`}>
                              {q.isMastered ? '✅ Mastered' : 'Mark Mastered'}
                            </button>
                          </div>

                          <div className="text-[11px] text-gray-500 mb-2">
                            Component: <span className="font-medium">{q.relatedComponent || 'Project Architecture'}</span> · Source: <span className="font-medium">{q.sourceOfInformation || 'Project Telemetry'}</span>
                          </div>

                          {q.keyPoints?.length > 0 && (
                            <div className="flex flex-wrap gap-1.5 mb-2">
                              {q.keyPoints.map((kp, idx) => (
                                <span key={idx} className="text-[11px] px-2 py-0.5 bg-indigo-50 text-indigo-700 rounded border border-indigo-100">
                                  • {kp}
                                </span>
                              ))}
                            </div>
                          )}

                          <details className="mb-3 text-xs bg-gray-50 p-2 rounded border">
                            <summary className="cursor-pointer font-medium text-gray-700">View Suggested Answer</summary>
                            <p className="mt-1.5 text-gray-600">{q.suggestedAnswer}</p>
                          </details>

                          <div className="space-y-2">
                            <textarea
                              value={practiceAnswers[q.id] ?? q.studentPracticeNotes ?? ''}
                              onChange={e => setPracticeAnswers(a => ({ ...a, [q.id]: e.target.value }))}
                              placeholder="Type your spoken/written viva defense answer for key-point evaluation..."
                              rows={2}
                              className="w-full px-3 py-2 border rounded-lg text-xs"
                            />
                            <div className="flex items-center justify-between gap-2">
                              <button onClick={() => handleSubmitPractice(q.id)}
                                className="bg-indigo-600 text-white px-3 py-1 rounded text-xs hover:bg-indigo-700">
                                🎯 Evaluate Answer
                              </button>
                              {q.practiceHistory?.length > 0 && (
                                <span className="text-[11px] text-gray-500">Attempts: {q.practiceHistory.length}</span>
                              )}
                            </div>

                            {fb && (
                              <div className="p-2.5 bg-indigo-50/60 border border-indigo-200 rounded-lg text-xs space-y-1">
                                <div className="font-semibold text-indigo-900">Score: {fb.scorePercentage}% — {fb.feedbackSummary}</div>
                                {fb.matchedKeyPoints?.length > 0 && (
                                  <div className="text-green-700">Matched: {fb.matchedKeyPoints.join(', ')}</div>
                                )}
                                {fb.missingKeyPoints?.length > 0 && (
                                  <div className="text-amber-700">Missing: {fb.missingKeyPoints.join(', ')}</div>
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
      <div className="mt-8 bg-indigo-50/70 border border-indigo-200 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-indigo-700">Next Step</p>
          <h3 className="text-base font-bold text-gray-900 mt-0.5">Generate your final readiness report</h3>
          <p className="text-xs text-gray-600 mt-0.5">
            Consolidate feasibility, roadmap, risk, traceability, quality, and defense evidence into your final readiness assessment.
          </p>
        </div>
        <Link
          to="/readiness"
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl shadow-sm transition-colors shrink-0"
        >
          <span>Next: Final Readiness Report</span>
          <span>→</span>
        </Link>
      </div>
      )}
    </div>
  );
}
