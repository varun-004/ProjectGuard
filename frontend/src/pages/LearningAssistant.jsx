import React, { useState, useEffect, useCallback } from 'react';
import learningService from '../services/learningService';
import recommendationService from '../services/recommendationService';

const STATUS_COLORS = {
  NOT_STARTED: 'bg-gray-100 text-gray-600',
  IN_PROGRESS: 'bg-blue-100 text-blue-700',
  COMPLETED: 'bg-green-100 text-green-700',
};

const PRIORITY_COLORS = {
  CRITICAL: 'bg-red-100 text-red-700',
  HIGH: 'bg-orange-100 text-orange-700',
  MEDIUM: 'bg-yellow-100 text-yellow-700',
  LOW: 'bg-green-100 text-green-700',
};

export default function LearningAssistant() {
  const [paths, setPaths] = useState([]);
  const [selectedPath, setSelectedPath] = useState(null);
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [generating, setGenerating] = useState(false);
  const [adapting, setAdapting] = useState(false);

  const [genForm, setGenForm] = useState({ projectId: '', dailyStudyHours: 1.5 });
  const [scoreInputs, setScoreInputs] = useState({});

  const loadPaths = useCallback(async () => {
    setLoading(true);
    try {
      const res = await learningService.getMyLearningPaths();
      setPaths(res.data || []);
    } catch (e) {
      setError('Failed to load learning paths: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, []);

  const loadProjects = useCallback(async () => {
    try {
      const res = await recommendationService.getRecommendations();
      const list = res.data?.recommendations || (Array.isArray(res.data) ? res.data : []);
      setProjects(list.filter(r => r.projectId || r.id));
    } catch (_) {}
  }, []);

  useEffect(() => {
    loadPaths();
    loadProjects();
  }, [loadPaths, loadProjects]);

  const handleGenerate = async (e) => {
    e.preventDefault();
    setError(''); setSuccess(''); setGenerating(true);
    try {
      const payload = {
        projectId: genForm.projectId ? parseInt(genForm.projectId, 10) : null,
        dailyStudyHours: genForm.dailyStudyHours ? parseFloat(genForm.dailyStudyHours) : 1.5,
      };
      const res = await learningService.generateLearningPath(payload);
      setSuccess('Personalized learning path generated!');
      await loadPaths();
      setSelectedPath(res.data);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setGenerating(false);
    }
  };

  const handleAdapt = async () => {
    if (!selectedPath) return;
    setError(''); setSuccess(''); setAdapting(true);
    try {
      const res = await learningService.adaptLearningPath(selectedPath.id);
      setSuccess('Learning path adapted to your latest skills, assessments, and progress!');
      setSelectedPath(res.data);
      await loadPaths();
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setAdapting(false);
    }
  };

  const handleUpdateItem = async (itemId, status, postLearningAssessmentScore = null) => {
    setError(''); setSuccess('');
    try {
      const payload = { status };
      if (postLearningAssessmentScore !== null && postLearningAssessmentScore !== '') {
        payload.postLearningAssessmentScore = Number(postLearningAssessmentScore);
      }
      const res = await learningService.updateLearningItem(itemId, payload);
      setSelectedPath(res.data);
      await loadPaths();
      setSuccess('Learning progress saved.');
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const completedItems = selectedPath?.items?.filter(i => i.status === 'COMPLETED').length ?? 0;
  const totalItems = selectedPath?.items?.length ?? 0;
  const progressPct = selectedPath?.completionPercentage ?? (totalItems > 0 ? Math.round((completedItems / totalItems) * 100) : 0);

  return (
    <div className="max-w-7xl mx-auto p-4">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">📚 Intelligent Learning Assistant</h1>
        <p className="text-gray-500 text-sm mt-1">
          Personalized learning paths derived from your student profile, assessments, skill gaps, and project technology stack.
        </p>
      </div>

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left: generate + path list */}
        <div className="lg:col-span-1 space-y-4">
          <div className="bg-white rounded-xl shadow-sm border p-4">
            <h2 className="font-semibold text-gray-800 mb-3">Generate Learning Path</h2>
            <form onSubmit={handleGenerate} className="space-y-3">
              <div>
                <label className="text-xs text-gray-500 block mb-1">Project (optional)</label>
                <select value={genForm.projectId} onChange={e => setGenForm(f => ({ ...f, projectId: e.target.value }))}
                  className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
                  <option value="">General (profile & assessment gaps)</option>
                  {projects.map(p => {
                    const pid = p.projectId || p.id;
                    return <option key={pid} value={pid}>{p.projectTitle || p.title || p.projectName}</option>;
                  })}
                </select>
              </div>
              <div>
                <label className="text-xs text-gray-500 block mb-1">Daily Study Hours Budget</label>
                <input type="number" step="0.5" min={0.5} max={8} value={genForm.dailyStudyHours}
                  onChange={e => setGenForm(f => ({ ...f, dailyStudyHours: e.target.value }))}
                  className="w-full px-3 py-2 border rounded-lg text-sm" />
              </div>
              <button type="submit" disabled={generating}
                className="w-full bg-blue-600 text-white py-2 rounded-lg text-sm hover:bg-blue-700 disabled:opacity-60">
                {generating ? '⏳ Generating...' : '✨ Generate Learning Path'}
              </button>
            </form>
            <p className="text-xs text-gray-400 mt-2">
              Uses transparent rule-based analysis of your real skills, assessments, Phase 13 validation, and roadmap unless an external AI provider is explicitly configured.
            </p>
          </div>

          <div className="bg-white rounded-xl shadow-sm border p-4">
            <h2 className="font-semibold text-gray-800 mb-3">My Learning Paths</h2>
            {loading ? (
              <p className="text-gray-400 text-sm">Loading...</p>
            ) : paths.length === 0 ? (
              <p className="text-gray-400 text-sm text-center py-6">No paths yet. Generate one above.</p>
            ) : (
              <ul className="space-y-2">
                {paths.map(p => (
                  <li key={p.id}>
                    <button onClick={() => setSelectedPath(p)}
                      className={`w-full text-left p-3 rounded-lg border transition-all ${selectedPath?.id === p.id
                        ? 'border-blue-500 bg-blue-50' : 'border-gray-100 hover:border-blue-200 hover:bg-blue-50'}`}>
                      <div className="text-sm font-medium text-gray-800 truncate">{p.title || `Path #${p.id}`}</div>
                      <div className="text-xs text-gray-400 mt-0.5">
                        {p.completionPercentage ?? 0}% complete · {p.completedHours ?? 0}/{p.totalEstimatedHours ?? 0}h · {p.items?.length ?? 0} items
                      </div>
                      <div className="text-xs text-gray-400 mt-0.5">
                        {p.aiProviderUsed ? '🤖 AI Provider' : '📋 Rule-Based Engine'} ({p.generationSource})
                      </div>
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        {/* Right: selected path details */}
        <div className="lg:col-span-2">
          {!selectedPath ? (
            <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
              Select or generate a learning path to view scheduled topics, resources, and skill-improvement milestones
            </div>
          ) : (
            <div className="space-y-4">
              {/* Path header */}
              <div className="bg-white rounded-xl shadow-sm border p-5">
                <div className="flex flex-wrap items-start justify-between gap-3 mb-3">
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">{selectedPath.title || `Learning Path #${selectedPath.id}`}</h2>
                    {selectedPath.projectTitle && (
                      <div className="text-xs text-indigo-600 mt-0.5">Project: {selectedPath.projectTitle}</div>
                    )}
                    {selectedPath.summary && <p className="text-sm text-gray-600 mt-1">{selectedPath.summary}</p>}
                    <div className="mt-2 inline-flex items-center gap-2 text-xs px-2.5 py-1 rounded-full bg-slate-100 text-slate-700">
                      {selectedPath.aiProviderUsed ? '🤖 AI-Generated' : '📋 Rule-Based Transparent Analysis'} · Source: {selectedPath.generationSource}
                    </div>
                  </div>
                  <button onClick={handleAdapt} disabled={adapting}
                    className="text-xs bg-purple-600 text-white px-3 py-1.5 rounded-lg hover:bg-purple-700 disabled:opacity-60">
                    {adapting ? '⏳ Adapting...' : '🔄 Adapt to Progress'}
                  </button>
                </div>

                {/* Progress bar */}
                <div className="mt-4">
                  <div className="flex justify-between text-xs text-gray-500 mb-1">
                    <span>{completedItems} of {totalItems} milestones completed · {selectedPath.completedHours ?? 0} / {selectedPath.totalEstimatedHours ?? 0} hrs</span>
                    <span>{progressPct}%</span>
                  </div>
                  <div className="w-full bg-gray-200 rounded-full h-2.5">
                    <div className="bg-green-500 h-2.5 rounded-full transition-all" style={{ width: `${Math.min(100, progressPct)}%` }} />
                  </div>
                </div>
              </div>

              {/* Items */}
              <div className="bg-white rounded-xl shadow-sm border p-5">
                <h3 className="font-semibold text-gray-800 mb-4">Scheduled Learning Topics & Milestones</h3>
                {(!selectedPath.items || selectedPath.items.length === 0) ? (
                  <p className="text-gray-400 text-sm text-center py-6">No items in this path.</p>
                ) : (
                  <ul className="space-y-3">
                    {selectedPath.items.map(item => (
                      <li key={item.id} className={`p-4 rounded-xl border transition-all ${item.status === 'COMPLETED' ? 'border-green-200 bg-green-50/40' : 'border-gray-100'}`}>
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div className="flex-1">
                            <div className="flex items-center gap-2 flex-wrap mb-1">
                              <span className="text-sm font-semibold text-gray-900">{item.topicTitle}</span>
                              {item.skillName && (
                                <span className="text-xs px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700">{item.skillName}</span>
                              )}
                              <span className={`text-xs px-2 py-0.5 rounded-full ${PRIORITY_COLORS[item.priority] || 'bg-gray-100 text-gray-600'}`}>
                                {item.priority}
                              </span>
                              <span className={`text-xs px-2 py-0.5 rounded-full ${STATUS_COLORS[item.status] || 'bg-gray-100 text-gray-600'}`}>
                                {item.status?.replace('_', ' ')}
                              </span>
                            </div>
                            {item.reason && <p className="text-xs text-gray-600 mb-1.5">{item.reason}</p>}
                            {item.milestoneObjective && (
                              <p className="text-xs text-indigo-700 mb-2">🎯 Milestone: {item.milestoneObjective}</p>
                            )}
                            <div className="flex flex-wrap gap-3 text-xs text-gray-500 mb-2">
                              {item.category && <span>📌 {item.category}</span>}
                              {item.estimatedHours != null && <span>⏱ {item.estimatedHours}h</span>}
                              {item.scheduledStartDate && item.scheduledDueDate && (
                                <span>📅 {item.scheduledStartDate} → {item.scheduledDueDate}</span>
                              )}
                              {item.postLearningAssessmentScore != null && (
                                <span className="text-emerald-700 font-medium">✅ Post-score: {item.postLearningAssessmentScore}%</span>
                              )}
                            </div>
                            {item.recommendedResources?.length > 0 && (
                              <div className="text-xs text-gray-600 bg-gray-50 p-2 rounded-lg space-y-1">
                                <div className="font-medium text-gray-700">Recommended Resources:</div>
                                <ul className="list-disc list-inside space-y-0.5">
                                  {item.recommendedResources.map((r, idx) => <li key={idx}>{r}</li>)}
                                </ul>
                              </div>
                            )}
                          </div>

                          <div className="flex flex-col gap-2 min-w-36">
                            <select value={item.status} onChange={e => handleUpdateItem(item.id, e.target.value, scoreInputs[item.id])}
                              className="text-xs border rounded-lg px-2 py-1.5 bg-white">
                              <option value="NOT_STARTED">NOT_STARTED</option>
                              <option value="IN_PROGRESS">IN_PROGRESS</option>
                              <option value="COMPLETED">COMPLETED</option>
                            </select>
                            <div className="flex gap-1">
                              <input type="number" min={0} max={100} placeholder="Post-score %"
                                value={scoreInputs[item.id] ?? item.postLearningAssessmentScore ?? ''}
                                onChange={e => setScoreInputs(s => ({ ...s, [item.id]: e.target.value }))}
                                className="w-24 text-xs border rounded px-2 py-1" />
                              <button onClick={() => handleUpdateItem(item.id, item.status, scoreInputs[item.id])}
                                className="text-xs bg-indigo-600 text-white px-2 py-1 rounded hover:bg-indigo-700">
                                Save
                              </button>
                            </div>
                          </div>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
