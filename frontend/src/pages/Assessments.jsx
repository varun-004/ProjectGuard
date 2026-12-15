import React, { useEffect, useState } from 'react';
import assessmentService from '../services/assessmentService';
import studentService from '../services/studentService';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ConfirmDialog,
    EmptyState,
    ErrorState,
    Icon,
    Input,
    KpiCard,
    PageHeader,
    Select,
    SkeletonCard,
    ChartWrapper,
    Table,
    TableHead,
    TableBody,
    TableRow,
    TableHeader,
    TableCell,
} from '../components/ui';

const levelVariant = (level) => {
    if (level === 'ADVANCED') return 'success';
    if (level === 'INTERMEDIATE') return 'info';
    return 'neutral';
};

const levelRing = (pct) => {
    if (pct >= 75) return 'text-success-fg';
    if (pct >= 50) return 'text-primary';
    if (pct >= 25) return 'text-warning-fg';
    return 'text-danger-fg';
};

const diffVariant = (d) => {
    if (d === 'EASY') return 'success';
    if (d === 'MEDIUM') return 'warning';
    return 'danger';
};

const fmt = (dt) => {
    if (!dt) return '';
    const d = new Date(dt);
    return (
        d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' }) +
        ' · ' +
        d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
    );
};

const Assessments = () => {
    const [view, setView] = useState('dashboard'); // dashboard | tech | quiz | result

    const [profile, setProfile] = useState(null);
    const [technologies, setTechnologies] = useState([]);
    const [skills, setSkills] = useState([]);
    const [results, setResults] = useState([]);
    const [currentPage, setCurrentPage] = useState(0);
    const [totalPages, setTotalPages] = useState(0);
    const [hasNext, setHasNext] = useState(false);
    const [hasPrevious, setHasPrevious] = useState(false);
    const [historyLoading, setHistoryLoading] = useState(false);

    // Search & Filters
    const [techQuery, setTechQuery] = useState('');
    const [historyQuery, setHistoryQuery] = useState('');
    const [historyLevel, setHistoryLevel] = useState('ALL');

    const [selectedTech, setSelectedTech] = useState(null);
    const [selectedSkillIds, setSelectedSkillIds] = useState([]);

    const [attemptId, setAttemptId] = useState(null);
    const [questions, setQuestions] = useState([]);
    const [answers, setAnswers] = useState({});
    const [confirmIncompleteSubmit, setConfirmIncompleteSubmit] = useState(false);

    const [currentResult, setCurrentResult] = useState(null);

    const [loading, setLoading] = useState(true);
    const [techLoading, setTechLoading] = useState(false);
    const [quizLoading, setQuizLoading] = useState(false);
    const [error, setError] = useState('');

    useEffect(() => {
        if (view === 'dashboard') loadDashboard();
    }, [view]);

    const loadResults = async (page = 0) => {
        setHistoryLoading(true);
        try {
            const res = await assessmentService.getMyResults(page, 10);
            const data = res.data || {};
            setResults(Array.isArray(data.content) ? data.content : []);
            setCurrentPage(data.number ?? page);
            setTotalPages(data.totalPages ?? 0);
            setHasNext(Boolean(data.last === false));
            setHasPrevious(Boolean(data.first === false));
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to load assessment history.');
            setResults([]);
        } finally {
            setHistoryLoading(false);
        }
    };

    const loadDashboard = async () => {
        setLoading(true);
        setError('');
        try {
            const [profileRes] = await Promise.all([studentService.getMyProfile()]);
            const p = profileRes.data;
            setProfile(p);
            await loadResults(0);

            if (p?.domainId) {
                const techRes = await studentService.getTechnologiesByDomain(p.domainId);
                setTechnologies(techRes.data || []);
            } else {
                setTechnologies([]);
            }
        } catch (err) {
            if (err.response?.status === 400 || err.response?.status === 404) {
                setError('Please complete your Student Profile with Branch and Domain first.');
            } else {
                setError(err.response?.data?.message || 'Failed to load assessment data.');
            }
        } finally {
            setLoading(false);
        }
    };

    const loadSkillsForTech = async (tech) => {
        setTechLoading(true);
        setError('');
        try {
            const res = await studentService.getSkillsByTechnology(tech.id);
            setSkills(res.data || []);
            setSelectedTech(tech);
            setSelectedSkillIds([]);
            setView('tech');
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to load skills.');
        } finally {
            setTechLoading(false);
        }
    };

    const toggleSkill = (id) => {
        setSelectedSkillIds(prev =>
            prev.includes(id) ? prev.filter(x => x !== id) : [...prev, id]
        );
    };

    const selectAll = () => setSelectedSkillIds(skills.map(s => s.id));
    const clearAll = () => setSelectedSkillIds([]);

    const generateQuiz = async (skillIdsToUse = selectedSkillIds) => {
        if (skillIdsToUse.length === 0) return;
        setQuizLoading(true);
        setError('');
        try {
            const res = await assessmentService.getQuestionsForSkills(skillIdsToUse);
            if (res.data?.questions?.length > 0) {
                setAttemptId(res.data.attemptId);
                setQuestions(res.data.questions);
                setAnswers({});
                if (skillIdsToUse !== selectedSkillIds) setSelectedSkillIds(skillIdsToUse);
                setView('quiz');
            } else {
                setError('No questions available for the selected skills. Please try different skills.');
            }
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to load questions.');
        } finally {
            setQuizLoading(false);
        }
    };

    const handleAnswerChange = (questionId, optionIndex) => {
        setAnswers(prev => ({ ...prev, [questionId]: optionIndex }));
    };

    const executeSubmit = async () => {
        setConfirmIncompleteSubmit(false);
        setQuizLoading(true);
        setError('');
        try {
            const submissions = questions.map(q => ({
                questionId: Number(q.id),
                selectedOptionIndex: answers[q.id] !== undefined ? Number(answers[q.id]) : -1,
            }));
            const res = await assessmentService.submitAssessment(attemptId, selectedSkillIds.map(Number), submissions);
            setCurrentResult(res.data);
            setView('result');
        } catch (err) {
            setError(err.response?.data?.message || 'Failed to submit assessment.');
        } finally {
            setQuizLoading(false);
        }
    };

    const handleSubmit = () => {
        if (Object.keys(answers).length < questions.length) {
            setConfirmIncompleteSubmit(true);
            return;
        }
        executeSubmit();
    };

    if (loading) {
        return (
            <div className="max-w-5xl mx-auto space-y-6">
                <SkeletonCard lines={2} />
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                    <SkeletonCard lines={4} />
                    <SkeletonCard lines={4} />
                </div>
            </div>
        );
    }

    if (view === 'quiz') {
        const answered = Object.keys(answers).length;
        const progress = questions.length > 0 ? Math.round((answered / questions.length) * 100) : 0;

        return (
            <div className="max-w-3xl mx-auto space-y-5">
                <ConfirmDialog
                    open={confirmIncompleteSubmit}
                    onClose={() => setConfirmIncompleteSubmit(false)}
                    onConfirm={executeSubmit}
                    variant="primary"
                    title="Submit incomplete assessment?"
                    description={`You still have ${questions.length - answered} unanswered question${questions.length - answered === 1 ? '' : 's'}. Unanswered items will be scored as incorrect.`}
                    confirmLabel="Submit Assessment"
                    loading={quizLoading}
                />

                {error && <ErrorState message={error} onRetry={() => setError('')} retryLabel="Dismiss" />}

                <Card>
                    <CardHeader
                        actions={
                            <Button variant="outline" size="md" className="min-h-[44px]" onClick={() => setView('tech')}>
                                <Icon name="chevronLeft" className="w-4 h-4" />
                                <span>Back</span>
                            </Button>
                        }
                    >
                        <p className="text-xs font-semibold uppercase tracking-wider text-primary">Domain Assessment</p>
                        <CardTitle as="h1" className="text-xl mt-0.5">{selectedTech?.name} Quiz</CardTitle>
                    </CardHeader>

                    <div className="px-5 pt-4">
                        <div className="flex justify-between text-xs text-ink-secondary mb-2 font-medium">
                            <span>{answered} of {questions.length} answered</span>
                            <span className="text-primary font-bold">{progress}%</span>
                        </div>
                        <div className="h-2 bg-surface-subtle rounded-full overflow-hidden">
                            <div
                                className="h-full bg-primary rounded-full transition-all"
                                style={{ width: `${progress}%` }}
                            />
                        </div>
                    </div>

                    <CardBody className="space-y-5">
                        {questions.map((q, i) => (
                            <fieldset
                                key={q.id}
                                className={`p-4 sm:p-5 rounded-card border transition-colors ${
                                    answers[q.id] !== undefined
                                        ? 'border-primary/40 bg-accent-soft/50'
                                        : 'border-border bg-surface-secondary'
                                }`}
                            >
                                <div className="flex flex-col sm:flex-row sm:justify-between sm:items-start gap-2 mb-3.5">
                                    <legend className="font-semibold text-ink-primary text-sm sm:text-base leading-snug">
                                        <span className="text-primary font-bold mr-2">Q{i + 1}.</span>
                                        {q.questionText}
                                    </legend>
                                    <div className="flex shrink-0 gap-1.5">
                                        <Badge size="sm" variant="info">{q.skillName}</Badge>
                                        <Badge size="sm" variant={diffVariant(q.difficulty)}>{q.difficulty}</Badge>
                                    </div>
                                </div>
                                <div className="space-y-2">
                                    {q.options.map((opt, idx) => (
                                        <label
                                            key={opt.id}
                                            className={`flex items-center gap-3 min-h-[44px] p-3 border rounded-control cursor-pointer transition-colors ${
                                                answers[q.id] === idx
                                                    ? 'bg-accent-soft border-primary/50'
                                                    : 'bg-surface border-border hover:bg-surface-secondary'
                                            }`}
                                        >
                                            <input
                                                type="radio"
                                                name={`q-${q.id}`}
                                                className="h-4 w-4 accent-primary shrink-0"
                                                checked={answers[q.id] === idx}
                                                onChange={() => handleAnswerChange(q.id, idx)}
                                            />
                                            <span className="text-ink-primary text-sm">{opt.optionText}</span>
                                        </label>
                                    ))}
                                </div>
                            </fieldset>
                        ))}
                    </CardBody>

                    <div className="px-5 py-4 border-t border-divider bg-surface-secondary flex flex-wrap justify-between items-center gap-3 rounded-b-card">
                        <p className="text-sm text-ink-secondary inline-flex items-center gap-1.5">
                            {questions.length - answered > 0 ? (
                                `${questions.length - answered} question${questions.length - answered > 1 ? 's' : ''} remaining`
                            ) : (
                                <>
                                    <Icon name="checkCircle" className="w-4 h-4 text-success-fg" />
                                    <span>All questions answered</span>
                                </>
                            )}
                        </p>
                        <Button onClick={handleSubmit} loading={quizLoading} className="min-h-[44px]">
                            {quizLoading ? 'Submitting...' : 'Submit Assessment'}
                        </Button>
                    </div>
                </Card>
            </div>
        );
    }

    if (view === 'result' && currentResult) {
        const pct = Number(currentResult.percentage) || 0;
        const skillChartItems = (currentResult.skillResults || []).map((sr) => {
            const sPct = Math.max(0, Math.min(100, Math.round(Number(sr.percentage) || 0)));
            return {
                label: sr.skillName,
                value: sPct,
                text: `${sPct}% (${sr.level || 'Recorded'})`,
                tone: sPct >= 75 ? 'success' : sPct >= 50 ? 'primary' : 'warning',
            };
        });
        return (
            <div className="max-w-5xl mx-auto space-y-6">
                <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-8 text-center space-y-6">
                    <div>
                        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/15">
                            <Icon name="clipboardCheck" className="w-3.5 h-3.5 text-accent" />
                            <span>Assessment Complete</span>
                        </span>
                        <h1 className="text-2xl sm:text-3xl font-bold text-ink-on-dark mt-3">{selectedTech?.name}</h1>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 max-w-2xl mx-auto">
                        {[
                            { val: `${pct.toFixed(0)}%`, sub: 'Overall Score' },
                            { val: `${currentResult.correctAnswers}/${currentResult.totalQuestions}`, sub: 'Correct Answers' },
                            { val: `${currentResult.score}/${currentResult.maxWeightedScore}`, sub: 'Weighted Points' },
                        ].map(({ val, sub }) => (
                            <div key={sub} className="p-4 rounded-card bg-sidebar-hover border border-white/10">
                                <span className="block text-3xl font-extrabold text-ink-on-dark tabular-nums">{val}</span>
                                <span className="text-ink-secondary-on-dark text-xs font-medium mt-1 block">{sub}</span>
                            </div>
                        ))}
                    </div>

                    <div>
                        <Badge size="md" variant={levelVariant(currentResult.level)}>
                            Proficiency: {currentResult.level}
                        </Badge>
                    </div>

                    <div className="flex flex-wrap justify-center gap-3">
                        <button
                            type="button"
                            onClick={() => setView('dashboard')}
                            className="inline-flex items-center justify-center gap-2 min-h-[44px] px-4 py-2 rounded-control bg-sidebar-hover hover:bg-sidebar-active text-ink-on-dark border border-white/15 text-sm font-medium transition-colors cursor-pointer"
                        >
                            Back to Assessments
                        </button>
                        <button
                            type="button"
                            onClick={() => generateQuiz(currentResult.skillResults.map(s => s.skillId))}
                            className="inline-flex items-center justify-center gap-2 min-h-[44px] px-4 py-2 rounded-control bg-primary hover:bg-primary-hover text-ink-on-dark text-sm font-semibold transition-colors cursor-pointer"
                        >
                            <Icon name="refresh" className="w-4 h-4" />
                            <span>Retake Same Skills</span>
                        </button>
                    </div>
                </section>

                {skillChartItems.length > 0 && (
                    <ChartWrapper
                        title="Skill Score Distribution"
                        subtitle="Verified weighted accuracy per assessed skill"
                        items={skillChartItems}
                        valueSuffix="%"
                        ariaLabel="Skill score breakdown chart"
                    />
                )}

                {currentResult.skillResults?.length > 0 && (
                    <Card>
                        <CardHeader>
                            <CardTitle>Skill-wise Performance</CardTitle>
                        </CardHeader>
                        <CardBody>
                            <Table stackOnMobile ariaLabel="Skill-wise assessment performance">
                                <TableHead>
                                    <TableRow>
                                        <TableHeader>Skill</TableHeader>
                                        <TableHeader>Score</TableHeader>
                                        <TableHeader>Percentage</TableHeader>
                                        <TableHeader>Level</TableHeader>
                                    </TableRow>
                                </TableHead>
                                <TableBody>
                                    {currentResult.skillResults.map(sr => (
                                        <TableRow key={sr.skillId}>
                                            <TableCell label="Skill" className="font-medium text-ink-primary">{sr.skillName}</TableCell>
                                            <TableCell label="Score" className="text-ink-secondary">{sr.score}/{sr.maxWeightedScore} pts</TableCell>
                                            <TableCell label="Percentage">
                                                <div className="flex items-center gap-2">
                                                    <div className="h-1.5 w-20 bg-surface-subtle rounded-full overflow-hidden">
                                                        <div
                                                            className={`h-full rounded-full ${
                                                                Number(sr.percentage) >= 75
                                                                    ? 'bg-success'
                                                                    : Number(sr.percentage) >= 50
                                                                        ? 'bg-primary'
                                                                        : 'bg-warning'
                                                            }`}
                                                            style={{ width: `${sr.percentage}%` }}
                                                        />
                                                    </div>
                                                    <span className={`font-semibold ${levelRing(Number(sr.percentage))}`}>
                                                        {Number(sr.percentage).toFixed(0)}%
                                                    </span>
                                                </div>
                                            </TableCell>
                                            <TableCell label="Level">
                                                <Badge size="sm" variant={levelVariant(sr.level)}>{sr.level}</Badge>
                                            </TableCell>
                                        </TableRow>
                                    ))}
                                </TableBody>
                            </Table>
                        </CardBody>
                    </Card>
                )}

                {currentResult.reviews?.length > 0 && (
                    <div className="space-y-3">
                        <h2 className="text-lg font-bold text-ink-primary">Detailed Review</h2>
                        {currentResult.reviews.map((r, i) => (
                            <div
                                key={r.questionId}
                                className={`p-4 sm:p-5 rounded-card border ${
                                    r.correct
                                        ? 'bg-success-bg/70 border-success/30'
                                        : 'bg-danger-bg/70 border-danger/30'
                                }`}
                            >
                                <div className="flex items-start gap-3">
                                    <Icon
                                        name={r.correct ? 'checkCircle' : 'alertCircle'}
                                        className={`w-5 h-5 shrink-0 mt-0.5 ${r.correct ? 'text-success-fg' : 'text-danger-fg'}`}
                                    />
                                    <div>
                                        <p className="font-semibold text-ink-primary">Q{i + 1}. {r.questionText}</p>
                                        <p className="text-sm text-ink-secondary mt-1.5">
                                            <strong className="text-ink-primary">Explanation: </strong>{r.explanation}
                                        </p>
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                )}
            </div>
        );
    }

    if (view === 'tech' && selectedTech) {
        return (
            <div className="max-w-2xl mx-auto space-y-5">
                {error && <ErrorState message={error} onRetry={() => setError('')} retryLabel="Dismiss" />}

                <Card>
                    <CardHeader
                        actions={
                            <Button variant="outline" size="md" className="min-h-[44px]" onClick={() => setView('dashboard')}>
                                <Icon name="chevronLeft" className="w-4 h-4" />
                                <span>Back</span>
                            </Button>
                        }
                    >
                        <p className="text-xs text-ink-muted-text uppercase tracking-wider font-semibold">{profile?.domainName}</p>
                        <CardTitle as="h1" className="text-xl mt-0.5">{selectedTech.name}</CardTitle>
                        <p className="text-sm text-ink-secondary mt-1">Select the skills to include in your quiz</p>
                    </CardHeader>

                    <CardBody>
                        {skills.length === 0 ? (
                            <EmptyState
                                icon="layers"
                                title="No skills configured"
                                description="No assessment skills are mapped for this technology yet."
                            />
                        ) : (
                            <div className="space-y-4">
                                <div className="flex flex-wrap items-center gap-3 text-sm">
                                    <button type="button" onClick={selectAll} className="inline-flex items-center min-h-[44px] px-2 text-primary hover:underline font-semibold cursor-pointer">
                                        Select All
                                    </button>
                                    <span className="text-divider">|</span>
                                    <button type="button" onClick={clearAll} className="inline-flex items-center min-h-[44px] px-2 text-ink-secondary hover:text-ink-primary cursor-pointer">
                                        Clear
                                    </button>
                                    <span className="text-ink-muted-text ml-1 text-xs">
                                        ({selectedSkillIds.length}/{skills.length} selected)
                                    </span>
                                </div>

                                <div className="flex flex-wrap gap-2">
                                    {skills.map(s => {
                                        const selected = selectedSkillIds.includes(s.id);
                                        return (
                                            <button
                                                key={s.id}
                                                type="button"
                                                aria-pressed={selected}
                                                onClick={() => toggleSkill(s.id)}
                                                className={`inline-flex items-center gap-1.5 min-h-[44px] px-3.5 py-2 rounded-full text-sm font-medium border transition-colors cursor-pointer ${
                                                    selected
                                                        ? 'bg-primary border-primary text-ink-on-dark'
                                                        : 'bg-surface border-input-border text-ink-primary hover:border-primary hover:text-primary'
                                                }`}
                                            >
                                                {selected && <Icon name="checkCircle" className="w-4 h-4" />}
                                                <span>{s.name}</span>
                                            </button>
                                        );
                                    })}
                                </div>
                            </div>
                        )}
                    </CardBody>

                    <div className="px-5 py-4 border-t border-divider bg-surface-secondary rounded-b-card">
                        <Button
                            onClick={() => generateQuiz()}
                            disabled={selectedSkillIds.length === 0}
                            loading={quizLoading}
                            className="w-full"
                        >
                            {quizLoading
                                ? 'Generating Quiz...'
                                : selectedSkillIds.length === 0
                                    ? 'Select at least one skill'
                                    : `Generate Quiz — ${selectedSkillIds.length} skill${selectedSkillIds.length > 1 ? 's' : ''} selected`}
                        </Button>
                    </div>
                </Card>
            </div>
        );
    }

    const filteredTechnologies = technologies.filter((t) =>
        t.name?.toLowerCase().includes(techQuery.trim().toLowerCase())
    );

    const filteredResults = results.filter((r) => {
        const matchesLevel = historyLevel === 'ALL' || r.level === historyLevel;
        const skillNames = (r.skillResults || []).map((s) => s.skillName || '').join(' ').toLowerCase();
        const q = historyQuery.trim().toLowerCase();
        const matchesQuery = !q || skillNames.includes(q) || (r.level || '').toLowerCase().includes(q);
        return matchesLevel && matchesQuery;
    });

    const latestAttempt = results[0] || null;
    const latestPct = latestAttempt?.percentage != null ? `${Math.round(Number(latestAttempt.percentage))}%` : 'Not available';

    return (
        <div className="max-w-6xl mx-auto space-y-6">
            <PageHeader
                eyebrow="Get Started"
                icon="clipboardCheck"
                title="Domain Assessments"
                description="Pick a technology stack, choose the skills to evaluate, and take a combined proficiency quiz."
                badge={
                    profile?.domainName
                        ? { variant: 'primary', label: `${profile.branchName || 'Branch'} · ${profile.domainName}` }
                        : null
                }
            />

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <KpiCard
                    icon="compass"
                    label="Domain"
                    value={profile?.domainName || 'Not available'}
                    sub={profile?.branchName || 'Set in profile'}
                    tone="primary"
                />
                <KpiCard
                    icon="layers"
                    label="Tech Stacks"
                    value={technologies.length}
                    sub="available for testing"
                    tone="info"
                />
                <KpiCard
                    icon="clipboardCheck"
                    label="Attempts"
                    value={results.length}
                    sub={totalPages > 1 ? `Page ${currentPage + 1} of ${totalPages}` : 'recorded attempts'}
                    tone="success"
                />
                <KpiCard
                    icon="target"
                    label="Latest Score"
                    value={latestPct}
                    sub={latestAttempt?.level || 'No quiz completed'}
                    tone="warning"
                />
            </div>

            {error && <ErrorState message={error} onRetry={loadDashboard} />}

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                {/* Technology Stacks */}
                <Card className="flex flex-col">
                    <CardHeader>
                        <CardTitle>Technology Stacks</CardTitle>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">Pick a stack to choose skills and start a quiz</p>
                    </CardHeader>
                    <CardBody className="flex-1 space-y-4">
                        {technologies.length > 0 && (
                            <Input
                                label="Search stacks"
                                type="search"
                                placeholder="Filter technologies..."
                                value={techQuery}
                                onChange={(e) => setTechQuery(e.target.value)}
                            />
                        )}

                        {filteredTechnologies.length === 0 ? (
                            <EmptyState
                                icon="search"
                                title={technologies.length === 0 ? 'No technology stacks found' : 'No matching stacks'}
                                description={
                                    technologies.length === 0
                                        ? 'Update your Student Profile with a Branch and Domain first.'
                                        : 'Try a different search term.'
                                }
                            />
                        ) : (
                            <div className="space-y-2.5">
                                {filteredTechnologies.map(tech => (
                                    <button
                                        key={tech.id}
                                        type="button"
                                        onClick={() => loadSkillsForTech(tech)}
                                        disabled={techLoading}
                                        className="w-full min-h-[44px] text-left flex justify-between items-center p-3.5 rounded-card border border-border hover:border-primary hover:bg-accent-soft/50 transition-colors group disabled:opacity-50 cursor-pointer focus-visible:outline-2 focus-visible:outline-primary"
                                    >
                                        <span className="font-semibold text-ink-primary group-hover:text-primary text-sm">{tech.name}</span>
                                        <Icon name="chevronRight" className="w-4 h-4 text-ink-muted-text group-hover:text-primary" />
                                    </button>
                                ))}
                            </div>
                        )}
                    </CardBody>
                </Card>

                {/* Assessment History */}
                <Card className="flex flex-col">
                    <CardHeader
                        actions={
                            totalPages > 0 ? (
                                <span className="text-xs font-medium text-ink-muted-text">
                                    Page {currentPage + 1} of {totalPages}
                                </span>
                            ) : null
                        }
                    >
                        <CardTitle>Assessment History</CardTitle>
                        <p className="text-sm sm:text-xs text-ink-secondary mt-0.5">Your evaluated skill attempts and proficiencies</p>
                    </CardHeader>
                    <CardBody className="flex-1 flex flex-col space-y-4">
                        {results.length > 0 && (
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                <Input
                                    label="Filter by skill"
                                    type="search"
                                    placeholder="e.g. Python, React..."
                                    value={historyQuery}
                                    onChange={(e) => setHistoryQuery(e.target.value)}
                                />
                                <Select
                                    label="Filter by level"
                                    value={historyLevel}
                                    onChange={(e) => setHistoryLevel(e.target.value)}
                                >
                                    <option value="ALL">All levels</option>
                                    <option value="BEGINNER">Beginner</option>
                                    <option value="INTERMEDIATE">Intermediate</option>
                                    <option value="ADVANCED">Advanced</option>
                                </Select>
                            </div>
                        )}

                        {historyLoading ? (
                            <SkeletonCard lines={4} />
                        ) : filteredResults.length === 0 ? (
                            <EmptyState
                                icon="target"
                                title={results.length === 0 ? 'No assessments taken yet' : 'No matching attempts'}
                                description={
                                    results.length === 0
                                        ? 'Pick a technology stack on the left to start your first quiz.'
                                        : 'Clear filters to view all loaded assessment attempts.'
                                }
                            />
                        ) : (
                            <>
                                <div className="space-y-3 flex-1 overflow-y-auto max-h-[420px] pr-1">
                                    {filteredResults.map(r => {
                                        const pct = Number(r.percentage) || 0;
                                        const skillNames = r.skillResults?.map(s => s.skillName).filter(Boolean) || [];
                                        return (
                                            <div key={r.id} className="p-4 border border-border rounded-card bg-surface-secondary hover:border-primary/40 transition-colors">
                                                <div className="flex justify-between items-start gap-3 mb-2">
                                                    <div className="min-w-0">
                                                        <p className="text-sm font-semibold text-ink-primary truncate">
                                                            Domain Assessment
                                                        </p>
                                                        <p className="text-sm sm:text-xs text-ink-muted-text mt-0.5">{fmt(r.createdAt)}</p>
                                                    </div>
                                                    <div className="text-right shrink-0 flex flex-col items-end gap-1">
                                                        <Badge size="sm" variant={levelVariant(r.level)}>{r.level}</Badge>
                                                        <span className={`text-sm font-bold ${levelRing(pct)}`}>{pct.toFixed(0)}%</span>
                                                    </div>
                                                </div>

                                                <div className="h-1.5 bg-surface-subtle rounded-full overflow-hidden mb-3">
                                                    <div
                                                        className={`h-full rounded-full ${
                                                            pct >= 75
                                                                ? 'bg-success'
                                                                : pct >= 50
                                                                    ? 'bg-primary'
                                                                    : pct >= 25
                                                                        ? 'bg-warning'
                                                                        : 'bg-danger'
                                                        }`}
                                                        style={{ width: `${pct}%` }}
                                                    />
                                                </div>

                                                {skillNames.length > 0 && (
                                                    <div className="flex flex-wrap gap-1.5">
                                                        {skillNames.slice(0, 5).map((name, idx) => {
                                                            const sr = r.skillResults[idx];
                                                            return (
                                                                <Badge key={sr?.skillId ?? idx} size="sm" variant={levelVariant(sr?.level)}>
                                                                    {name} · {Number(sr?.percentage || 0).toFixed(0)}%
                                                                </Badge>
                                                            );
                                                        })}
                                                        {skillNames.length > 5 && (
                                                            <Badge size="sm" variant="neutral">+{skillNames.length - 5} more</Badge>
                                                        )}
                                                    </div>
                                                )}
                                            </div>
                                        );
                                    })}
                                </div>

                                {totalPages > 1 && (
                                    <div className="flex items-center justify-between pt-4 border-t border-divider">
                                        <Button
                                            variant="outline"
                                            size="md"
                                            className="min-h-[44px]"
                                            disabled={!hasPrevious || historyLoading}
                                            onClick={() => loadResults(currentPage - 1)}
                                        >
                                            <Icon name="chevronLeft" className="w-4 h-4" />
                                            <span>Prev</span>
                                        </Button>

                                        <span className="text-xs font-medium text-ink-secondary">
                                            {currentPage + 1} / {totalPages}
                                        </span>

                                        <Button
                                            variant="outline"
                                            size="md"
                                            className="min-h-[44px]"
                                            disabled={!hasNext || historyLoading}
                                            onClick={() => loadResults(currentPage + 1)}
                                        >
                                            <span>Next</span>
                                            <Icon name="chevronRight" className="w-4 h-4" />
                                        </Button>
                                    </div>
                                )}
                            </>
                        )}
                    </CardBody>
                </Card>
            </div>
        </div>
    );
};

export default Assessments;
