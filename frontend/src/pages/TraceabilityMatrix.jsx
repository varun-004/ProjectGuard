import React, { useState, useEffect, useCallback, useContext } from 'react';
import traceabilityService from '../services/traceabilityService';
import { AuthContext } from '../context/AuthContext';
import { useActiveProject } from '../context/ActiveProjectContext';
import ProjectPicker, { EmptyProjectState } from '../components/ProjectPicker';

const STATUS_BADGE = {
  FULLY_TRACED_VERIFIED: 'bg-green-100 text-green-700',
  FULLY_TRACED_UNVERIFIED: 'bg-blue-100 text-blue-700',
  IMPLEMENTED_UNTESTED: 'bg-amber-100 text-amber-800',
  DESIGNED_ONLY: 'bg-orange-100 text-orange-800',
  NOT_DESIGNED: 'bg-red-100 text-red-700',
};

export default function TraceabilityMatrix({ embedded = false }) {
  const { user } = useContext(AuthContext);
  const { activeProjectId, setActiveProjectId, loading: loadingProjects } = useActiveProject();
  const selectedProjectId = activeProjectId ? String(activeProjectId) : '';
  const [summary, setSummary] = useState(null);
  const [activeTab, setActiveTab] = useState('matrix');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [reqForm, setReqForm] = useState({ title: '', requirementText: '', priority: 'HIGH', complexityLevel: 'MEDIUM' });
  const [desForm, setDesForm] = useState({ title: '', componentType: 'ARCHITECTURE', referencePath: '' });
  const [impForm, setImpForm] = useState({ title: '', artifactType: 'CONTROLLER', fileOrClassRef: '' });
  const [tstForm, setTstForm] = useState({ title: '', testType: 'INTEGRATION', testReference: '', executionStatus: 'PASSED' });
  const [linkForm, setLinkForm] = useState({ sourceType: 'REQUIREMENT', sourceId: '', targetType: 'DESIGN', targetId: '', isVerified: true });

  const loadSummary = useCallback(async (pid) => {
    if (!pid) return;
    setLoading(true); setError('');
    try {
      const res = await traceabilityService.getSummary(pid);
      setSummary(res.data);
    } catch (e) {
      setError('Failed to load traceability matrix: ' + (e.response?.data?.message || e.message));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    setSummary(null);
    if (activeProjectId) {
      loadSummary(activeProjectId);
    }
  }, [activeProjectId, loadSummary]);

  const handleProjectChange = (pid) => {
    setActiveProjectId(pid);
  };

  const handleCreate = async (fn, resetFn, label) => {
    setError(''); setSuccess('');
    try {
      await fn();
      setSuccess(`${label} added!`);
      resetFn();
      await loadSummary(selectedProjectId);
    } catch (e) {
      setError(e.response?.data?.message || e.message);
    }
  };

  const getSourceOptions = () => {
    if (!summary) return [];
    if (linkForm.sourceType === 'REQUIREMENT') return (summary.requirements || []).map(r => ({ id: r.id, label: `${r.reqCode}: ${r.title}` }));
    if (linkForm.sourceType === 'DESIGN') return (summary.designItems || []).map(d => ({ id: d.id, label: `${d.designCode}: ${d.title}` }));
    if (linkForm.sourceType === 'IMPLEMENTATION') return (summary.implItems || []).map(i => ({ id: i.id, label: `${i.implCode}: ${i.title}` }));
    return [];
  };

  const getTargetOptions = () => {
    if (!summary) return [];
    if (linkForm.targetType === 'DESIGN') return (summary.designItems || []).map(d => ({ id: d.id, label: `${d.designCode}: ${d.title}` }));
    if (linkForm.targetType === 'IMPLEMENTATION') return (summary.implItems || []).map(i => ({ id: i.id, label: `${i.implCode}: ${i.title}` }));
    if (linkForm.targetType === 'TEST') return (summary.testItems || []).map(t => ({ id: t.id, label: `${t.testCode}: ${t.title}` }));
    return [];
  };

  const handleSourceTypeChange = (st) => {
    const defaultTarget = st === 'REQUIREMENT' ? 'DESIGN' : st === 'DESIGN' ? 'IMPLEMENTATION' : 'TEST';
    setLinkForm({ sourceType: st, sourceId: '', targetType: defaultTarget, targetId: '', isVerified: true });
  };

  return (
    <div className={embedded ? '' : 'max-w-7xl mx-auto p-4'}>
      {!embedded && (
        <>
          <div className="mb-6">
            <h1 className="text-2xl font-bold text-gray-900">🔗 Requirement-Design-Implementation Traceability</h1>
            <p className="text-gray-500 text-sm mt-1">
              Maintain bidirectional Requirement → Design → Implementation → Test links, compute real coverage, and detect orphan or missing artifacts.
            </p>
          </div>
        </>
      )}

      {error && <div className="mb-4 p-3 bg-red-50 border border-red-200 text-red-700 rounded-lg text-sm">{error}</div>}
      {success && <div className="mb-4 p-3 bg-green-50 border border-green-200 text-green-700 rounded-lg text-sm">{success}</div>}

      {!embedded && (
        <div className="bg-white rounded-xl shadow-sm border p-4 mb-6">
          <ProjectPicker label="Select Project" value={activeProjectId} onChange={handleProjectChange} />
        </div>
      )}

      {!selectedProjectId && !loadingProjects && user?.role === 'STUDENT' && (
        <EmptyProjectState />
      )}

      {loading && <p className="text-sm text-gray-400">Loading traceability data...</p>}

      {summary && (
        <>
          {/* Summary KPI cards */}
          <div className="grid grid-cols-2 md:grid-cols-5 gap-3 mb-6">
            {[
              { label: 'Traceability Coverage', value: summary.insufficientData ? 'INSUFFICIENT DATA' : `${summary.overallTraceabilityCoveragePercentage}%`, cls: 'text-indigo-700' },
              { label: 'Verified Coverage', value: summary.insufficientData ? 'INSUFFICIENT DATA' : `${summary.verifiedTraceabilityCoveragePercentage ?? 0}%`, cls: 'text-emerald-700' },
              { label: 'Fully / Verified Traced', value: `${summary.fullyTracedRequirementsCount} / ${summary.verifiedTracedRequirementsCount} of ${summary.totalRequirementsCount}`, cls: 'text-green-700' },
              { label: 'Missing D / I / T Links', value: `${summary.missingDesignLinksCount} / ${summary.missingImplLinksCount} / ${summary.missingTestLinksCount}`, cls: 'text-orange-600' },
              { label: 'Unverified Links', value: summary.unverifiedLinksCount, cls: 'text-amber-700' },
            ].map(card => (
              <div key={card.label} className="bg-white rounded-xl shadow-sm border p-4 text-center">
                <div className={`text-xl font-bold ${card.cls}`}>{card.value}</div>
                <div className="text-xs text-gray-500 mt-1">{card.label}</div>
              </div>
            ))}
          </div>

          <div className="flex border-b mb-6">
            {[
              { key: 'matrix', label: '📊 Traceability Matrix' },
              { key: 'artifacts', label: '➕ Manage Artifacts & Links' },
              { key: 'gaps', label: '⚠️ Orphan & Gap Analysis' },
            ].map(tab => (
              <button key={tab.key} onClick={() => setActiveTab(tab.key)}
                className={`px-5 py-3 text-sm font-medium border-b-2 transition-colors ${activeTab === tab.key
                  ? 'border-indigo-600 text-indigo-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
                {tab.label}
              </button>
            ))}
          </div>

          {activeTab === 'matrix' && (
            <div className="bg-white rounded-xl shadow-sm border overflow-x-auto">
              <table className="w-full text-xs">
                <thead>
                  <tr className="bg-gray-50 text-gray-600 border-b">
                    <th className="p-3 text-left">Req ID</th>
                    <th className="p-3 text-left">Requirement</th>
                    <th className="p-3 text-left">Design Reference</th>
                    <th className="p-3 text-left">Implementation Reference</th>
                    <th className="p-3 text-left">Test Reference</th>
                    <th className="p-3 text-left">Status</th>
                  </tr>
                </thead>
                <tbody>
                  {(summary.matrix || []).length === 0 ? (
                    <tr><td colSpan={6} className="p-6 text-center text-gray-400">No requirements defined yet. Add one in "Manage Artifacts & Links".</td></tr>
                  ) : summary.matrix.map(row => (
                    <tr key={row.requirementId} className="border-b last:border-0 hover:bg-gray-50">
                      <td className="p-3 font-mono font-bold text-indigo-700">{row.reqCode}</td>
                      <td className="p-3 font-medium text-gray-900">{row.requirementTitle}</td>
                      <td className="p-3 text-gray-600">
                        {row.designReferences.length > 0 ? row.designReferences.join(', ') : <span className="text-red-500 italic">Missing Design Link</span>}
                      </td>
                      <td className="p-3 text-gray-600">
                        {row.implementationReferences.length > 0 ? row.implementationReferences.join(', ') : <span className="text-red-500 italic">Missing Impl Link</span>}
                      </td>
                      <td className="p-3 text-gray-600">
                        {row.testReferences.length > 0 ? row.testReferences.join(', ') : <span className="text-amber-600 italic">Missing Test Link</span>}
                      </td>
                      <td className="p-3">
                        <span className={`px-2 py-0.5 rounded-full font-medium ${STATUS_BADGE[row.completionStatus] || 'bg-gray-100'}`}>
                          {row.completionStatus}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {activeTab === 'artifacts' && (
            <div className="space-y-6">
              {/* 4 Creation Cards */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="bg-white rounded-xl shadow-sm border p-4 space-y-2">
                  <h3 className="font-semibold text-sm text-gray-800">1. Add Requirement</h3>
                  <input value={reqForm.title} onChange={e => setReqForm(f => ({ ...f, title: e.target.value }))}
                    placeholder="Title (e.g., Student Registration)" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <textarea value={reqForm.requirementText} onChange={e => setReqForm(f => ({ ...f, requirementText: e.target.value }))}
                    placeholder="Requirement specification..." rows={2} className="w-full px-3 py-1.5 border rounded text-sm" />
                  <button onClick={() => handleCreate(() => traceabilityService.createRequirement(selectedProjectId, reqForm),
                    () => setReqForm({ title: '', requirementText: '', priority: 'HIGH', complexityLevel: 'MEDIUM' }), 'Requirement')}
                    className="bg-indigo-600 text-white px-3 py-1.5 rounded text-xs hover:bg-indigo-700">+ Add Requirement</button>
                </div>

                <div className="bg-white rounded-xl shadow-sm border p-4 space-y-2">
                  <h3 className="font-semibold text-sm text-gray-800">2. Add Design Component</h3>
                  <input value={desForm.title} onChange={e => setDesForm(f => ({ ...f, title: e.target.value }))}
                    placeholder="Title (e.g., Authentication Design)" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <input value={desForm.referencePath} onChange={e => setDesForm(f => ({ ...f, referencePath: e.target.value }))}
                    placeholder="Design doc / diagram reference" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <button onClick={() => handleCreate(() => traceabilityService.createDesignItem(selectedProjectId, desForm),
                    () => setDesForm({ title: '', componentType: 'ARCHITECTURE', referencePath: '' }), 'Design component')}
                    className="bg-blue-600 text-white px-3 py-1.5 rounded text-xs hover:bg-blue-700">+ Add Design</button>
                </div>

                <div className="bg-white rounded-xl shadow-sm border p-4 space-y-2">
                  <h3 className="font-semibold text-sm text-gray-800">3. Add Implementation Artifact</h3>
                  <input value={impForm.title} onChange={e => setImpForm(f => ({ ...f, title: e.target.value }))}
                    placeholder="Title (e.g., AuthController)" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <input value={impForm.fileOrClassRef} onChange={e => setImpForm(f => ({ ...f, fileOrClassRef: e.target.value }))}
                    placeholder="Class / File / API path *" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <button onClick={() => handleCreate(() => traceabilityService.createImplItem(selectedProjectId, impForm),
                    () => setImpForm({ title: '', artifactType: 'CONTROLLER', fileOrClassRef: '' }), 'Implementation')}
                    className="bg-emerald-600 text-white px-3 py-1.5 rounded text-xs hover:bg-emerald-700">+ Add Implementation</button>
                </div>

                <div className="bg-white rounded-xl shadow-sm border p-4 space-y-2">
                  <h3 className="font-semibold text-sm text-gray-800">4. Add Test Case</h3>
                  <input value={tstForm.title} onChange={e => setTstForm(f => ({ ...f, title: e.target.value }))}
                    placeholder="Test Title (e.g., Registration Test)" className="w-full px-3 py-1.5 border rounded text-sm" />
                  <div className="flex gap-2">
                    <input value={tstForm.testReference} onChange={e => setTstForm(f => ({ ...f, testReference: e.target.value }))}
                      placeholder="Test class/method ref *" className="flex-1 px-3 py-1.5 border rounded text-sm" />
                    <select value={tstForm.executionStatus} onChange={e => setTstForm(f => ({ ...f, executionStatus: e.target.value }))}
                      className="px-2 py-1.5 border rounded text-xs bg-white">
                      <option value="NOT_RUN">NOT_RUN</option>
                      <option value="PASSED">PASSED</option>
                      <option value="FAILED">FAILED</option>
                    </select>
                  </div>
                  <button onClick={() => handleCreate(() => traceabilityService.createTestItem(selectedProjectId, tstForm),
                    () => setTstForm({ title: '', testType: 'INTEGRATION', testReference: '', executionStatus: 'PASSED' }), 'Test case')}
                    className="bg-purple-600 text-white px-3 py-1.5 rounded text-xs hover:bg-purple-700">+ Add Test</button>
                </div>
              </div>

              {/* Link Builder */}
              <div className="bg-white rounded-xl shadow-sm border p-5 space-y-3">
                <h3 className="font-semibold text-gray-800">Create Bidirectional Traceability Link</h3>
                <div className="grid grid-cols-1 md:grid-cols-5 gap-2 items-center">
                  <select value={linkForm.sourceType} onChange={e => handleSourceTypeChange(e.target.value)}
                    className="px-3 py-2 border rounded-lg text-sm bg-white">
                    <option value="REQUIREMENT">REQUIREMENT</option>
                    <option value="DESIGN">DESIGN</option>
                    <option value="IMPLEMENTATION">IMPLEMENTATION</option>
                  </select>
                  <select value={linkForm.sourceId} onChange={e => setLinkForm(f => ({ ...f, sourceId: e.target.value }))}
                    className="px-3 py-2 border rounded-lg text-sm bg-white">
                    <option value="">Select source...</option>
                    {getSourceOptions().map(o => <option key={o.id} value={o.id}>{o.label}</option>)}
                  </select>
                  <select value={linkForm.targetType} onChange={e => setLinkForm(f => ({ ...f, targetType: e.target.value, targetId: '' }))}
                    className="px-3 py-2 border rounded-lg text-sm bg-white">
                    {linkForm.sourceType === 'REQUIREMENT' && <><option value="DESIGN">DESIGN</option><option value="IMPLEMENTATION">IMPLEMENTATION</option></>}
                    {linkForm.sourceType === 'DESIGN' && <option value="IMPLEMENTATION">IMPLEMENTATION</option>}
                    {linkForm.sourceType === 'IMPLEMENTATION' && <option value="TEST">TEST</option>}
                  </select>
                  <select value={linkForm.targetId} onChange={e => setLinkForm(f => ({ ...f, targetId: e.target.value }))}
                    className="px-3 py-2 border rounded-lg text-sm bg-white">
                    <option value="">Select target...</option>
                    {getTargetOptions().map(o => <option key={o.id} value={o.id}>{o.label}</option>)}
                  </select>
                  <button onClick={() => handleCreate(() => traceabilityService.createLink(selectedProjectId, {
                    sourceType: linkForm.sourceType, sourceId: Number(linkForm.sourceId),
                    targetType: linkForm.targetType, targetId: Number(linkForm.targetId), isVerified: linkForm.isVerified
                  }), () => setLinkForm(f => ({ ...f, sourceId: '', targetId: '' })), 'Traceability link')}
                    className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-sm hover:bg-indigo-700">
                    🔗 Link Artifacts
                  </button>
                </div>

                {/* Links list */}
                {(summary.links || []).length > 0 && (
                  <div className="pt-3 border-t space-y-2">
                    <div className="text-xs font-semibold text-gray-500 uppercase">Existing Traceability Links</div>
                    {summary.links.map(l => (
                      <div key={l.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 bg-gray-50 rounded-lg text-xs">
                        <span><span className="font-medium">{l.sourceLabel}</span> → <span className="font-medium">{l.targetLabel}</span></span>
                        <div className="flex items-center gap-2">
                          <button onClick={() => handleCreate(() => traceabilityService.verifyLink(l.id, !l.isVerified), () => {}, 'Link verification')}
                            className={`px-2 py-0.5 rounded ${l.isVerified ? 'bg-green-100 text-green-700' : 'bg-yellow-100 text-yellow-700'}`}>
                            {l.isVerified ? '✅ Verified' : 'Mark Verified'}
                          </button>
                          <button onClick={() => handleCreate(() => traceabilityService.deleteLink(l.id), () => {}, 'Link deletion')}
                            className="text-red-600 hover:underline">Delete</button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {activeTab === 'gaps' && (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-sm text-red-700 mb-2">Requirements Without Implementation ({summary.requirementsWithoutImplementation?.length || 0})</h3>
                <ul className="text-xs text-gray-600 space-y-1 list-disc list-inside">
                  {(summary.requirementsWithoutImplementation || []).length === 0 ? <li className="list-none text-green-600">None! All requirements implemented.</li>
                    : summary.requirementsWithoutImplementation.map((r, i) => <li key={i}>{r}</li>)}
                </ul>
              </div>
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-sm text-purple-700 mb-2">Orphan Design Components ({summary.orphanDesignComponents?.length || 0})</h3>
                <ul className="text-xs text-gray-600 space-y-1 list-disc list-inside">
                  {(summary.orphanDesignComponents || []).length === 0 ? <li className="list-none text-green-600">None! All design items linked R→D→I.</li>
                    : summary.orphanDesignComponents.map((r, i) => <li key={i}>{r}</li>)}
                </ul>
              </div>
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-sm text-amber-700 mb-2">Untested Implementation Components ({summary.untestedImplementationComponents?.length || 0})</h3>
                <ul className="text-xs text-gray-600 space-y-1 list-disc list-inside">
                  {(summary.untestedImplementationComponents || []).length === 0 ? <li className="list-none text-green-600">None! All code components have test links.</li>
                    : summary.untestedImplementationComponents.map((r, i) => <li key={i}>{r}</li>)}
                </ul>
              </div>
              <div className="bg-white rounded-xl shadow-sm border p-4">
                <h3 className="font-semibold text-sm text-orange-700 mb-2">Unmapped Test Cases ({summary.unmappedTestCases?.length || 0})</h3>
                <ul className="text-xs text-gray-600 space-y-1 list-disc list-inside">
                  {(summary.unmappedTestCases || []).length === 0 ? <li className="list-none text-green-600">None! All test cases map cleanly to requirements.</li>
                    : summary.unmappedTestCases.map((r, i) => <li key={i}>{r}</li>)}
                </ul>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
