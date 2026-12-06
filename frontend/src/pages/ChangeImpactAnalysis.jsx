import React, { useState, useEffect, useCallback, useContext } from 'react';
import changeImpactService from '../services/changeImpactService';
import recommendationService from '../services/recommendationService';
import { AuthContext } from '../context/AuthContext';

const IMPACT_BADGE = {
  LOW: 'bg-emerald-100 text-emerald-700',
  MEDIUM: 'bg-amber-100 text-amber-800',
  HIGH: 'bg-orange-100 text-orange-800',
  CRITICAL: 'bg-red-100 text-red-700',
};

const STATUS_BADGE = {
  PENDING_REVIEW: 'bg-yellow-100 text-yellow-800',
  APPROVED: 'bg-blue-100 text-blue-700',
  REJECTED: 'bg-red-100 text-red-700',
  APPLIED: 'bg-green-100 text-green-700',
};

export default function ChangeImpactAnalysis() {
  const { user } = useContext(AuthContext);
  const [projects, setProjects] = useState([]);
  const [selectedProjectId, setSelectedProjectId] = useState('');
  const [requirements, setRequirements] = useState([]);
  const [changes, setChanges] = useState([]);
  const [history, setHistory] = useState([]);
  const [selectedChange, setSelectedChange] = useState(null);
  const [activeTab, setActiveTab] = useState('submit');

  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [projectsNotice, setProjectsNotice] = useState('');

  const [form, setForm] = useState({
    requirementId: '',
    requirementTitleAfter: '',
    requirementTextAfter: '',
    complexityAfter: 'HIGH',
    priorityAfter: 'HIGH',
    changeReason: '',
  });
  const [reviewComments, setReviewComments] = useState('');

  const isAdmin = user?.role === 'ROLE_ADMIN';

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

  useEffect(() => { loadProjects(); }, [loadProjects]);

  const loadProjectData = useCallback(async (pid) => {
    if (!pid) return;
    setLoading(true);
    setError('');
    try {
      const [reqsRes, chgsRes, histRes] = await Promise.all([
        changeImpactService.getEffectiveRequirements(pid),
        changeImpactService.getProjectChanges(pid),
        changeImpactService.getProjectChangeHistory(pid),
      ]);
      setRequirements(reqsRes.data || []);
      const chgList = chgsRes.data || [];
      setChanges(chgList);
      setHistory(histRes.data || []);
      if (chgList.length > 0 && !selectedChange) {
        setSelectedChange(chgList[0]);
      }
    } catch (e) {
      setError('Failed to load project change data: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, [selectedChange]);

  const handleProjectChange = (pid) => {
    setSelectedProjectId(pid);
    setSelectedChange(null);
    setRequirements([]);
    setChanges([]);
    setHistory([]);
    if (pid) loadProjectData(pid);
  };

  const handleSelectRequirement = (reqId) => {
    const found = requirements.find(r => String(r.id) === String(reqId));
    setForm(f => ({
      ...f,
      requirementId: reqId,
      requirementTitleAfter: found ? found.title : '',
      requirementTextAfter: found ? found.requirementText : '',
      complexityAfter: found?.complexityLevel || 'MEDIUM',
      priorityAfter: found?.priority || 'HIGH',
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedProjectId) return;
    setError(''); setSuccess(''); setSubmitting(true);
    try {
      const payload = {
        projectId: Number(selectedProjectId),
        requirementId: form.requirementId ? Number(form.requirementId) : null,
        requirementTitleAfter: form.requirementTitleAfter,
        requirementTextAfter: form.requirementTextAfter,
        complexityAfter: form.complexityAfter,
        priorityAfter: form.priorityAfter,
        changeReason: form.changeReason,
      };
      const res = await changeImpactService.submitChangeRequest(payload);
      setSuccess(`Change request ${res.data.changeCode} analyzed (${res.data.impactLevel} impact, +${res.data.additionalEffortHours}h).`);
      setSelectedChange(res.data);
      setForm(f => ({ ...f, changeReason: '' }));
      setActiveTab('requests');
      await loadProjectData(selectedProjectId);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleReview = async (changeId, decision) => {
    setError(''); setSuccess('');
    try {
      const res = await changeImpactService.reviewChangeRequest(changeId, {
        decision,
        reviewComments,
        applyToPlanning: decision === 'APPROVED',
      });
      setSelectedChange(res.data);
      setReviewComments('');
      setSuccess(`Change ${res.data.changeCode} marked ${res.data.status}.`);
      await loadProjectData(selectedProjectId);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const selectedOriginalReq = requirements.find(r => String(r.id) === String(form.requirementId));

  return (
    <div className="max-w-7xl mx-auto p-4">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">🔄 Change & Impact Analysis</h1>
        <p className="text-gray-500 text-sm mt-1">
          Propose requirement changes, inspect Before vs. After comparisons, calculate effort/timeline/risk impact, and propagate approved changes to Phases 11, 14 & 15.
        </p>
      </div>

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      <div className="bg-white rounded-xl shadow-sm border p-4 mb-6">
        <label className="text-sm font-medium text-gray-700 block mb-2">Select Project</label>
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
        <>
          <div className="flex border-b mb-6">
            {[
              { key: 'submit', label: '✏️ Propose & Analyze Change' },
              { key: 'requests', label: `📋 Change Requests (${changes.length})` },
              { key: 'history', label: `🕒 Version History (${history.length})` },
            ].map(tab => (
              <button key={tab.key} onClick={() => setActiveTab(tab.key)}
                className={`px-5 py-3 text-sm font-medium border-b-2 transition-colors ${activeTab === tab.key
                  ? 'border-indigo-600 text-indigo-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
                {tab.label}
              </button>
            ))}
          </div>

          {activeTab === 'submit' && (
            <div className="bg-white rounded-xl shadow-sm border p-6 space-y-5">
              <h2 className="text-lg font-semibold text-gray-800">Requirement Change Proposal</h2>
              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label className="text-xs font-medium text-gray-600 block mb-1">Existing Requirement (optional — leave blank for new requirement)</label>
                  <select value={form.requirementId} onChange={e => handleSelectRequirement(e.target.value)}
                    className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
                    <option value="">+ New Requirement Addition</option>
                    {requirements.map(r => (
                      <option key={r.id} value={r.id}>{r.reqCode} (v{r.versionNumber}) — {r.title}</option>
                    ))}
                  </select>
                </div>

                {selectedOriginalReq && (
                  <div className="p-3 bg-gray-50 border rounded-lg text-xs text-gray-700 space-y-1">
                    <div className="font-semibold text-gray-800">Current (Before) Version v{selectedOriginalReq.versionNumber}:</div>
                    <div><span className="font-medium">Title:</span> {selectedOriginalReq.title}</div>
                    <div><span className="font-medium">Spec:</span> {selectedOriginalReq.requirementText}</div>
                    <div><span className="font-medium">Complexity:</span> {selectedOriginalReq.complexityLevel} · <span className="font-medium">Priority:</span> {selectedOriginalReq.priority}</div>
                  </div>
                )}

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div>
                    <label className="text-xs font-medium text-gray-600 block mb-1">Updated Title *</label>
                    <input value={form.requirementTitleAfter} required
                      onChange={e => setForm(f => ({ ...f, requirementTitleAfter: e.target.value }))}
                      placeholder="e.g., Support 10,000 Concurrent Users"
                      className="w-full px-3 py-2 border rounded-lg text-sm" />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="text-xs font-medium text-gray-600 block mb-1">New Complexity</label>
                      <select value={form.complexityAfter} onChange={e => setForm(f => ({ ...f, complexityAfter: e.target.value }))}
                        className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
                        <option value="LOW">LOW</option>
                        <option value="MEDIUM">MEDIUM</option>
                        <option value="HIGH">HIGH</option>
                        <option value="CRITICAL">CRITICAL</option>
                      </select>
                    </div>
                    <div>
                      <label className="text-xs font-medium text-gray-600 block mb-1">New Priority</label>
                      <select value={form.priorityAfter} onChange={e => setForm(f => ({ ...f, priorityAfter: e.target.value }))}
                        className="w-full px-3 py-2 border rounded-lg text-sm bg-white">
                        <option value="LOW">LOW</option>
                        <option value="MEDIUM">MEDIUM</option>
                        <option value="HIGH">HIGH</option>
                        <option value="CRITICAL">CRITICAL</option>
                      </select>
                    </div>
                  </div>
                </div>

                <div>
                  <label className="text-xs font-medium text-gray-600 block mb-1">Updated Requirement Details *</label>
                  <textarea value={form.requirementTextAfter} required rows={3}
                    onChange={e => setForm(f => ({ ...f, requirementTextAfter: e.target.value }))}
                    placeholder="e.g., System must handle 10,000 concurrent users with distributed Redis caching and connection pooling..."
                    className="w-full px-3 py-2 border rounded-lg text-sm" />
                </div>

                <div>
                  <label className="text-xs font-medium text-gray-600 block mb-1">Reason for Change *</label>
                  <textarea value={form.changeReason} required rows={2}
                    onChange={e => setForm(f => ({ ...f, changeReason: e.target.value }))}
                    placeholder="Explain the stakeholder, architectural, or scale justification..."
                    className="w-full px-3 py-2 border rounded-lg text-sm" />
                </div>

                <button type="submit" disabled={submitting}
                  className="bg-indigo-600 text-white px-5 py-2.5 rounded-lg text-sm font-medium hover:bg-indigo-700 disabled:opacity-60">
                  {submitting ? '⏳ Calculating Impact...' : '⚡ Submit Change & Run Impact Analysis'}
                </button>
              </form>
            </div>
          )}

          {activeTab === 'requests' && (
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
              <div className="lg:col-span-1 bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-gray-800 mb-3">Submitted Requests</h3>
                {loading ? <p className="text-sm text-gray-400">Loading...</p> : changes.length === 0 ? (
                  <p className="text-sm text-gray-400 py-6 text-center">No change requests yet.</p>
                ) : (
                  <ul className="space-y-2">
                    {changes.map(c => (
                      <li key={c.id}>
                        <button onClick={() => setSelectedChange(c)}
                          className={`w-full text-left p-3 rounded-lg border transition-all ${selectedChange?.id === c.id ? 'border-indigo-500 bg-indigo-50' : 'border-gray-100 hover:bg-gray-50'}`}>
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-mono text-xs font-bold text-gray-700">{c.changeCode}</span>
                            <span className={`text-xs px-2 py-0.5 rounded-full ${IMPACT_BADGE[c.impactLevel] || ''}`}>{c.impactLevel}</span>
                          </div>
                          <div className="text-sm font-medium text-gray-900 mt-1 truncate">{c.requirementTitleAfter}</div>
                          <div className="flex items-center justify-between mt-1 text-xs text-gray-500">
                            <span>+{c.additionalEffortHours}h · +{c.timelineImpactDays}d</span>
                            <span className={`px-1.5 py-0.5 rounded ${STATUS_BADGE[c.status] || ''}`}>{c.status}</span>
                          </div>
                        </button>
                      </li>
                    ))}
                  </ul>
                )}
              </div>

              <div className="lg:col-span-2">
                {!selectedChange ? (
                  <div className="bg-white rounded-xl shadow-sm border p-8 text-center text-gray-400">
                    Select a change request to view full impact breakdown.
                  </div>
                ) : (
                  <div className="bg-white rounded-xl shadow-sm border p-6 space-y-5">
                    <div className="flex flex-wrap items-start justify-between gap-3 border-b pb-4">
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="font-mono text-sm font-bold text-indigo-700">{selectedChange.changeCode}</span>
                          <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${IMPACT_BADGE[selectedChange.impactLevel]}`}>
                            Impact: {selectedChange.impactLevel}
                          </span>
                          <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${STATUS_BADGE[selectedChange.status]}`}>
                            {selectedChange.status}
                          </span>
                        </div>
                        <h2 className="text-lg font-bold text-gray-900 mt-1">{selectedChange.requirementTitleAfter}</h2>
                        <p className="text-xs text-gray-500 mt-0.5">Requested by @{selectedChange.requestedByUsername} · Reason: {selectedChange.changeReason}</p>
                      </div>
                      <div className="grid grid-cols-3 gap-2 text-center">
                        <div className="p-2 bg-orange-50 rounded-lg">
                          <div className="text-base font-bold text-orange-700">+{selectedChange.additionalEffortHours}h</div>
                          <div className="text-[11px] text-gray-500">Add. Effort</div>
                        </div>
                        <div className="p-2 bg-blue-50 rounded-lg">
                          <div className="text-base font-bold text-blue-700">+{selectedChange.timelineImpactWeeks}w</div>
                          <div className="text-[11px] text-gray-500">+{selectedChange.timelineImpactDays} days</div>
                        </div>
                        <div className="p-2 bg-purple-50 rounded-lg">
                          <div className="text-base font-bold text-purple-700">{selectedChange.complexityDeltaScore}</div>
                          <div className="text-[11px] text-gray-500">Delta Score</div>
                        </div>
                      </div>
                    </div>

                    {/* Before vs After Diff */}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                      <div className="p-3 bg-rose-50/50 border border-rose-200 rounded-lg text-xs">
                        <div className="font-bold text-rose-700 mb-1">BEFORE ({selectedChange.complexityBefore} / {selectedChange.priorityBefore})</div>
                        <div className="font-medium text-gray-800">{selectedChange.requirementTitleBefore}</div>
                        <p className="text-gray-600 mt-1">{selectedChange.requirementTextBefore || 'N/A (New requirement)'}</p>
                      </div>
                      <div className="p-3 bg-emerald-50/50 border border-emerald-200 rounded-lg text-xs">
                        <div className="font-bold text-emerald-700 mb-1">AFTER ({selectedChange.complexityAfter} / {selectedChange.priorityAfter})</div>
                        <div className="font-medium text-gray-800">{selectedChange.requirementTitleAfter}</div>
                        <p className="text-gray-600 mt-1">{selectedChange.requirementTextAfter}</p>
                      </div>
                    </div>

                    {/* Technical & Planning Impact */}
                    <div className="space-y-2 text-xs text-gray-700 bg-gray-50 p-4 rounded-lg">
                      <div><span className="font-semibold">Architecture Impact:</span> {selectedChange.architectureImpactSummary}</div>
                      <div><span className="font-semibold">Tech Stack Compatibility:</span> {selectedChange.techCompatibilityImpact}</div>
                      <div><span className="font-semibold">Implementation Impact:</span> {selectedChange.implementationImpactSummary}</div>
                      <div className="italic text-gray-500 pt-1 border-t"><span className="font-semibold not-italic">Assumptions & Calculation:</span> {selectedChange.assumptionsExplanation}</div>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                      <div className="border rounded-lg p-3">
                        <div className="font-semibold text-gray-800 mb-1.5">Affected Components & Milestones</div>
                        <ul className="list-disc list-inside space-y-0.5 text-gray-600">
                          {(selectedChange.affectedComponents || []).map((c, i) => <li key={i}>{c}</li>)}
                          {(selectedChange.affectedMilestones || []).map((m, i) => <li key={`m-${i}`}>{m}</li>)}
                        </ul>
                      </div>
                      <div className="border rounded-lg p-3">
                        <div className="font-semibold text-gray-800 mb-1.5">New Risks & Recommended Mitigations</div>
                        <ul className="list-disc list-inside space-y-0.5 text-red-700 mb-2">
                          {(selectedChange.newTechnicalRisks || []).map((r, i) => <li key={i}>{r}</li>)}
                        </ul>
                        <ul className="list-disc list-inside space-y-0.5 text-emerald-700">
                          {(selectedChange.recommendedMitigations || []).map((m, i) => <li key={i}>{m}</li>)}
                        </ul>
                      </div>
                    </div>

                    {/* Review Controls (ADMIN or Authorized Non-Requester Reviewer) */}
                    {selectedChange.status === 'PENDING_REVIEW' && (
                      <div className="border-t pt-4 space-y-3">
                        <div className="text-xs font-semibold text-gray-700">
                          Review & Approval {isAdmin ? '(Admin Authorized)' : '(Authorized non-requester Team Lead/Reviewer required — self-approval disabled)'}
                        </div>
                        <input value={reviewComments} onChange={e => setReviewComments(e.target.value)}
                          placeholder="Review comments..." className="w-full px-3 py-2 border rounded-lg text-sm" />
                        <div className="flex gap-2">
                          <button onClick={() => handleReview(selectedChange.id, 'APPROVED')}
                            className="bg-emerald-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-emerald-700">
                            ✅ Approve & Apply to Planning
                          </button>
                          <button onClick={() => handleReview(selectedChange.id, 'REJECTED')}
                            className="bg-red-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-red-700">
                            ✕ Reject Change
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                )}
              </div>
            </div>
          )}

          {activeTab === 'history' && (
            <div className="bg-white rounded-xl shadow-sm border p-5">
              <h3 className="font-semibold text-gray-800 mb-4">Audit & Version History</h3>
              {history.length === 0 ? (
                <p className="text-sm text-gray-400 text-center py-6">No version history events recorded yet.</p>
              ) : (
                <ul className="space-y-3">
                  {history.map(h => (
                    <li key={h.id} className="p-3 bg-gray-50 rounded-lg border text-sm">
                      <div className="flex items-center justify-between text-xs text-gray-500 mb-1">
                        <span><span className="font-bold text-indigo-700">{h.actionType}</span> · v{h.versionNumber} · @{h.actorUsername} ({h.actorRole})</span>
                        <span>{h.createdAt ? new Date(h.createdAt).toLocaleString() : ''}</span>
                      </div>
                      <div className="font-medium text-gray-800">{h.requirementTitle}</div>
                      <p className="text-xs text-gray-600 mt-1">{h.notes}</p>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}

