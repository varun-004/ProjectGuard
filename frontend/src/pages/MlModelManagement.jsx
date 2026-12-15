import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import mlModelService from '../services/mlModelService';
import {
    Icon,
    PageHeader,
    Button,
    Card,
    StatusIndicator,
    ErrorState,
    EmptyState,
    Skeleton,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
} from '../components/ui';

const MlModelManagement = () => {
    const [modelStatus, setModelStatus] = useState(null);
    const [metrics, setMetrics] = useState(null);
    const [versions, setVersions] = useState([]);
    const [trainingResult, setTrainingResult] = useState(null);
    const [loading, setLoading] = useState(true);
    const [trainingLoading, setTrainingLoading] = useState(false);
    const [activatingVersion, setActivatingVersion] = useState(null);
    const [message, setMessage] = useState(null);
    const [error, setError] = useState(null);

    const loadData = async () => {
        setLoading(true);
        setError(null);
        try {
            const [statusRes, versionsRes] = await Promise.all([
                mlModelService.getModelStatus().catch(err => ({ data: { modelAvailable: false, message: err.message } })),
                mlModelService.listVersions().catch(() => ({ data: { versions: [] } }))
            ]);

            setModelStatus(statusRes.data);
            setVersions(versionsRes.data?.versions || []);

            if (statusRes.data?.modelAvailable) {
                try {
                    const metricsRes = await mlModelService.getModelMetrics();
                    setMetrics(metricsRes.data);
                } catch {
                    setMetrics(null);
                }
            } else {
                setMetrics(null);
            }
        } catch (err) {
            setError('Failed to load ML model status: ' + (err.response?.data?.message || err.message));
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadData();
    }, []);

    const handleTrainModel = async () => {
        setTrainingLoading(true);
        setMessage(null);
        setError(null);
        setTrainingResult(null);

        try {
            const res = await mlModelService.trainModel();
            setTrainingResult(res.data);

            if (res.data?.status === 'TRAINING_COMPLETE') {
                setMessage(res.data.message || 'Model training completed and activated successfully!');
                await loadData();
            } else if (res.data?.status === 'TRAINING_BLOCKED') {
                setMessage(res.data.message || 'Training blocked by dataset readiness gate.');
            } else if (res.data?.status === 'TRAINING_QUALITY_REJECTED') {
                setError(res.data.message || 'Trained candidate rejected by minimum quality gate and not activated.');
            }
        } catch (err) {
            setError('Failed to trigger training: ' + (err.response?.data?.message || err.message));
        } finally {
            setTrainingLoading(false);
        }
    };

    const handleActivateVersion = async (version) => {
        setActivatingVersion(version);
        setMessage(null);
        setError(null);
        try {
            await mlModelService.activateVersion(version);
            setMessage(`Model version '${version}' is now active.`);
            await loadData();
        } catch (err) {
            setError(`Failed to activate version '${version}': ` + (err.response?.data?.message || err.message));
        } finally {
            setActivatingVersion(null);
        }
    };

    if (loading) {
        return (
            <div className="space-y-6">
                <Skeleton className="h-28 w-full rounded-panel" />
                <Skeleton className="h-56 w-full rounded-card" />
                <Skeleton className="h-44 w-full rounded-card" />
            </div>
        );
    }

    const isModelAvailable = modelStatus?.modelAvailable;
    const activeVersion = modelStatus?.activeVersion;
    const algorithm = modelStatus?.algorithm;

    return (
        <div className="space-y-6 pb-12">
            <PageHeader
                eyebrow="Admin Console"
                icon="cpu"
                title="ML Model Development & Evaluation"
                description="Supervised binary classification (Random Forest vs Gradient Boosting) for project feasibility prediction."
                actions={
                    <div className="flex flex-wrap items-center gap-2">
                        <Link
                            to="/predict"
                            className="inline-flex items-center min-h-[44px] sm:min-h-[38px] px-3.5 py-2 border border-primary/30 text-primary hover:bg-accent-soft font-semibold rounded-control text-xs transition-colors"
                        >
                            Feasibility Predictor
                        </Link>
                        <Link
                            to="/admin/ml-dataset"
                            className="inline-flex items-center min-h-[44px] sm:min-h-[38px] px-3.5 py-2 border border-border text-ink-primary hover:bg-surface-secondary font-semibold rounded-control text-xs transition-colors"
                        >
                            ML Dataset Studio
                        </Link>
                        <Button
                            variant="primary"
                            onClick={handleTrainModel}
                            disabled={trainingLoading}
                            loading={trainingLoading}
                            icon="cpu"
                        >
                            {trainingLoading ? 'Evaluating & Training...' : 'Run Model Training'}
                        </Button>
                    </div>
                }
            />

            {/* Notification messages */}
            {message && (
                <div className="p-4 bg-success-bg border border-success/30 rounded-card text-success-fg text-sm sm:text-xs font-medium flex items-center justify-between gap-3">
                    <div className="flex items-center gap-2">
                        <Icon name="info" className="w-4 h-4 shrink-0" />
                        <span>{message}</span>
                    </div>
                    <button
                        type="button"
                        onClick={() => setMessage(null)}
                        aria-label="Dismiss notification"
                        className="min-w-[36px] min-h-[36px] inline-flex items-center justify-center rounded-control hover:bg-surface/60 cursor-pointer"
                    >
                        <Icon name="x" className="w-4 h-4" />
                    </button>
                </div>
            )}
            {error && (
                <ErrorState
                    title="Model Action Failed"
                    message={error}
                    onRetry={loadData}
                />
            )}

            {/* Active Model Status Card */}
            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
                    <div className="flex flex-wrap items-center gap-2.5 min-w-0">
                        <StatusIndicator
                            tone={isModelAvailable ? 'success' : 'warning'}
                            label={isModelAvailable ? 'Active Model' : 'Pending Dataset'}
                        />
                        <h2 className="text-lg font-bold text-ink-on-dark break-words">
                            {isModelAvailable ? `${algorithm} (${activeVersion})` : 'No Production Model Trained'}
                        </h2>
                    </div>
                    <span className={`px-3 py-1 rounded-full text-xs font-bold border shrink-0 ${
                        isModelAvailable
                            ? 'bg-success-bg text-success-fg border-success/30'
                            : 'bg-warning-bg text-warning-fg border-warning/30'
                    }`}>
                        {isModelAvailable ? 'ACTIVE' : 'PENDING DATASET'}
                    </span>
                </div>

                <div className="text-sm text-ink-secondary-on-dark mb-6">
                    <p>{modelStatus?.message || 'Readiness gate requires verified authentic student-project outcome records before training.'}</p>
                    {modelStatus?.datasetFingerprint && (
                        <span className="block text-xs text-ink-secondary-on-dark font-mono mt-1 break-all">
                            Dataset Fingerprint (SHA-256): {modelStatus.datasetFingerprint}
                        </span>
                    )}
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                    <div className="bg-sidebar-hover border border-white/10 rounded-control p-4">
                        <span className="text-xs font-semibold text-ink-secondary-on-dark">Active Version</span>
                        <p className="text-xl font-bold text-ink-on-dark mt-1">{activeVersion || '—'}</p>
                    </div>
                    <div className="bg-sidebar-hover border border-white/10 rounded-control p-4">
                        <span className="text-xs font-semibold text-ink-secondary-on-dark">Algorithm</span>
                        <p className="text-xl font-bold text-ink-on-dark mt-1">{algorithm || '—'}</p>
                    </div>
                    <div className="bg-sidebar-hover border border-white/10 rounded-control p-4">
                        <span className="text-xs font-semibold text-ink-secondary-on-dark">F1-Weighted Score</span>
                        <p className="text-xl font-bold text-ink-on-dark mt-1 tabular-nums">
                            {modelStatus?.metrics?.f1_weighted ? (modelStatus.metrics.f1_weighted * 100).toFixed(1) + '%' : '—'}
                        </p>
                    </div>
                    <div className="bg-sidebar-hover border border-white/10 rounded-control p-4">
                        <span className="text-xs font-semibold text-ink-secondary-on-dark">Total Versions</span>
                        <p className="text-xl font-bold text-ink-on-dark mt-1 tabular-nums">{versions.length}</p>
                    </div>
                </div>
            </section>

            {/* Dataset Readiness Gate Section */}
            <Card className="bg-accent-soft/40 border-primary/20">
                <div className="flex items-center gap-3 mb-4">
                    <Icon name="shield" className="w-6 h-6 text-primary shrink-0" />
                    <div>
                        <h2 className="text-lg font-bold text-ink-primary">Dataset Readiness Gate</h2>
                        <p className="text-sm sm:text-xs text-ink-secondary">Requirements that must be satisfied before model training can execute</p>
                    </div>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
                    <div className="bg-surface border border-border rounded-control p-4">
                        <p className="text-sm sm:text-xs font-semibold text-ink-secondary">Minimum Verified Records</p>
                        <p className="text-2xl font-bold text-ink-primary mt-1 tabular-nums">50</p>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-1">Minimum pilot threshold for initial development</p>
                    </div>
                    <div className="bg-surface border border-border rounded-control p-4">
                        <p className="text-sm sm:text-xs font-semibold text-ink-secondary">Target Representation</p>
                        <p className="text-2xl font-bold text-ink-primary mt-1">Both Classes</p>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-1">Must contain both FEASIBLE and NOT_FEASIBLE examples</p>
                    </div>
                    <div className="bg-surface border border-border rounded-control p-4">
                        <p className="text-sm sm:text-xs font-semibold text-ink-secondary">Data Integrity</p>
                        <p className="text-2xl font-bold text-ink-primary mt-1">Authentic Only</p>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-1">Pending outcomes, illustrative test data, and rejected records blocked</p>
                    </div>
                </div>

                {trainingResult && trainingResult.status === 'TRAINING_BLOCKED' && (
                    <div className="p-4 bg-warning-bg border border-warning/30 rounded-control text-warning-fg text-sm sm:text-xs leading-relaxed">
                        <p className="font-bold text-sm mb-1">Training Blocked by Readiness Gate</p>
                        <p>{trainingResult.message}</p>
                        <div className="mt-2 flex flex-wrap gap-4 font-semibold tabular-nums">
                            <span>Available: {trainingResult.availableRecords ?? 0}</span>
                            <span>Required: {trainingResult.requiredRecords ?? 50}</span>
                            <span>Needed: {trainingResult.recordsNeeded ?? 50}</span>
                        </div>
                    </div>
                )}
            </Card>

            {/* Model Comparison Table (if metrics available) */}
            {metrics?.comparison && (
                <Card className="space-y-6">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                            <h2 className="text-lg font-bold text-ink-primary">Model Evaluation & Comparison</h2>
                            <p className="text-xs text-ink-secondary">Random Forest Classifier vs Gradient Boosting Classifier on held-out 20% test set</p>
                        </div>
                        <span className="text-xs text-ink-muted-text">Stratified 80/20 split (seed=42)</span>
                    </div>

                    <Table stackOnMobile ariaLabel="Model comparison table">
                        <TableHead>
                            <TableRow>
                                <TableHeader>Model Algorithm</TableHeader>
                                <TableHeader>Accuracy</TableHeader>
                                <TableHeader>Precision (Weighted)</TableHeader>
                                <TableHeader>Recall (Weighted)</TableHeader>
                                <TableHeader>F1-Score (Weighted)</TableHeader>
                                <TableHeader>ROC-AUC</TableHeader>
                                <TableHeader>Status</TableHeader>
                            </TableRow>
                        </TableHead>
                        <TableBody>
                            {Object.entries(metrics.comparison).map(([name, m]) => {
                                const isBest = name === metrics.algorithm;
                                return (
                                    <TableRow key={name} className={isBest ? 'bg-accent-soft/50 font-medium' : ''}>
                                        <TableCell label="Algorithm">
                                            <div className="flex items-center gap-2">
                                                {isBest && <Icon name="sparkles" className="w-4 h-4 text-warning-fg shrink-0" />}
                                                <span className="font-bold text-ink-primary">{name}</span>
                                            </div>
                                        </TableCell>
                                        <TableCell label="Accuracy" className="tabular-nums">{(m.accuracy * 100).toFixed(1)}%</TableCell>
                                        <TableCell label="Precision" className="tabular-nums">{(m.precision_weighted * 100).toFixed(1)}%</TableCell>
                                        <TableCell label="Recall" className="tabular-nums">{(m.recall_weighted * 100).toFixed(1)}%</TableCell>
                                        <TableCell label="F1-Score" className="font-bold text-primary tabular-nums">{(m.f1_weighted * 100).toFixed(1)}%</TableCell>
                                        <TableCell label="ROC-AUC" className="tabular-nums">{m.roc_auc !== null ? m.roc_auc.toFixed(3) : 'N/A'}</TableCell>
                                        <TableCell label="Status">
                                            {isBest ? (
                                                <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-success-bg text-success-fg border border-success/30">
                                                    SELECTED (BEST F1)
                                                </span>
                                            ) : (
                                                <span className="text-xs text-ink-muted-text">Evaluated</span>
                                            )}
                                        </TableCell>
                                    </TableRow>
                                );
                            })}
                        </TableBody>
                    </Table>

                    {/* Feature Importance & Confusion Matrix */}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-4 border-t border-border">
                        <div>
                            <h3 className="text-sm font-bold text-ink-primary mb-3">Feature Importance (Top Predictors)</h3>
                            <div className="space-y-2">
                                {metrics?.metrics?.feature_importance &&
                                    Object.entries(metrics.metrics.feature_importance)
                                        .sort((a, b) => b[1] - a[1])
                                        .map(([feat, imp]) => (
                                            <div key={feat} className="flex items-center gap-3 text-xs">
                                                <span className="w-44 text-ink-secondary truncate">{feat}</span>
                                                <div className="flex-1 h-2 bg-surface-secondary rounded-full overflow-hidden">
                                                    <div
                                                        className="h-full bg-primary rounded-full"
                                                        style={{ width: `${Math.min(100, imp * 100)}%` }}
                                                    />
                                                </div>
                                                <span className="w-12 text-right font-semibold text-ink-primary tabular-nums">
                                                    {(imp * 100).toFixed(1)}%
                                                </span>
                                            </div>
                                        ))}
                            </div>
                        </div>

                        <div>
                            <h3 className="text-sm font-bold text-ink-primary mb-3">Confusion Matrix (Held-out Test Set)</h3>
                            {metrics?.metrics?.confusion_matrix ? (
                                <div className="border border-border rounded-control p-4 bg-surface-secondary">
                                    <div className="grid grid-cols-2 gap-3 text-center text-xs">
                                        <div className="bg-success-bg border border-success/30 rounded-control p-3">
                                            <p className="text-xs text-success-fg font-semibold uppercase">True Negative (NOT_FEASIBLE)</p>
                                            <p className="text-2xl font-bold text-success-fg mt-1 tabular-nums">
                                                {metrics.metrics.confusion_matrix[0]?.[0] ?? 0}
                                            </p>
                                        </div>
                                        <div className="bg-danger-bg border border-danger/30 rounded-control p-3">
                                            <p className="text-xs text-danger-fg font-semibold uppercase">False Positive (Type I)</p>
                                            <p className="text-2xl font-bold text-danger-fg mt-1 tabular-nums">
                                                {metrics.metrics.confusion_matrix[0]?.[1] ?? 0}
                                            </p>
                                        </div>
                                        <div className="bg-warning-bg border border-warning/30 rounded-control p-3">
                                            <p className="text-xs text-warning-fg font-semibold uppercase">False Negative (Type II)</p>
                                            <p className="text-2xl font-bold text-warning-fg mt-1 tabular-nums">
                                                {metrics.metrics.confusion_matrix[1]?.[0] ?? 0}
                                            </p>
                                        </div>
                                        <div className="bg-success-bg border border-success/30 rounded-control p-3">
                                            <p className="text-xs text-success-fg font-semibold uppercase">True Positive (FEASIBLE)</p>
                                            <p className="text-2xl font-bold text-success-fg mt-1 tabular-nums">
                                                {metrics.metrics.confusion_matrix[1]?.[1] ?? 0}
                                            </p>
                                        </div>
                                    </div>
                                </div>
                            ) : (
                                <p className="text-xs text-ink-muted-text">No confusion matrix recorded.</p>
                            )}
                        </div>
                    </div>
                </Card>
            )}

            {/* Model Version Registry */}
            <Card>
                <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
                    <div>
                        <h2 className="text-lg font-bold text-ink-primary">Saved Model Versions Registry</h2>
                        <p className="text-sm sm:text-xs text-ink-secondary">Persistent joblib model artifacts saved in ml-service/models/</p>
                    </div>
                    <span className="text-xs font-semibold text-ink-muted-text">{versions.length} versions recorded</span>
                </div>

                {versions.length === 0 ? (
                    <EmptyState
                        icon="cpu"
                        title="No Model Versions Saved Yet"
                        description="Run model training when verified dataset records are ready."
                    />
                ) : (
                    <Table stackOnMobile ariaLabel="Saved model versions">
                        <TableHead>
                            <TableRow>
                                <TableHeader>Version</TableHeader>
                                <TableHeader>Algorithm</TableHeader>
                                <TableHeader>F1-Score</TableHeader>
                                <TableHeader>Accuracy</TableHeader>
                                <TableHeader>Trained Timestamp</TableHeader>
                                <TableHeader className="text-right">Actions</TableHeader>
                            </TableRow>
                        </TableHead>
                        <TableBody>
                            {versions.map((v) => (
                                <TableRow key={v.version} className={v.is_active ? 'bg-success-bg/50' : ''}>
                                    <TableCell label="Version">
                                        <div className="flex items-center gap-2 font-bold text-ink-primary">
                                            <span>{v.version}</span>
                                            {v.is_active && (
                                                <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-success-bg text-success-fg border border-success/30">
                                                    ACTIVE
                                                </span>
                                            )}
                                        </div>
                                    </TableCell>
                                    <TableCell label="Algorithm" className="text-ink-secondary">{v.algorithm || '—'}</TableCell>
                                    <TableCell label="F1-Score" className="font-semibold text-primary tabular-nums">
                                        {v.f1_weighted ? (v.f1_weighted * 100).toFixed(1) + '%' : '—'}
                                    </TableCell>
                                    <TableCell label="Accuracy" className="text-ink-secondary tabular-nums">
                                        {v.accuracy ? (v.accuracy * 100).toFixed(1) + '%' : '—'}
                                    </TableCell>
                                    <TableCell label="Trained Timestamp" className="text-xs text-ink-muted-text">{v.saved_at || '—'}</TableCell>
                                    <TableCell label="Actions" className="text-right">
                                        {!v.is_active && (
                                            <Button
                                                variant="secondary"
                                                size="md"
                                                className="min-h-[44px] sm:min-h-[36px]"
                                                onClick={() => handleActivateVersion(v.version)}
                                                disabled={activatingVersion === v.version}
                                            >
                                                {activatingVersion === v.version ? 'Activating...' : 'Activate'}
                                            </Button>
                                        )}
                                    </TableCell>
                                </TableRow>
                            ))}
                        </TableBody>
                    </Table>
                )}
            </Card>
        </div>
    );
};

export default MlModelManagement;

