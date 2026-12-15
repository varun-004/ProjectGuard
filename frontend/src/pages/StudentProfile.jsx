import React, { useState, useEffect, useContext } from 'react';
import { AuthContext } from '../context/AuthContext';
import studentService from '../services/studentService';
import {
    Badge,
    Button,
    Card,
    CardBody,
    CardHeader,
    CardTitle,
    ConfirmDialog,
    ErrorState,
    Icon,
    Input,
    KpiCard,
    PageHeader,
    Select,
    SkeletonCard,
    Textarea,
    ChartWrapper,
} from '../components/ui';

const PROFICIENCY_LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];

const ACADEMIC_LEVELS = [
    { value: 'UG', label: 'Undergraduate (UG)' },
    { value: 'PG', label: 'Postgraduate (PG)' },
];

const proficiencyVariant = {
    BEGINNER: 'neutral',
    INTERMEDIATE: 'info',
    ADVANCED: 'primary',
    EXPERT: 'primary',
};

const Toast = ({ message, type, onClose }) => {
    useEffect(() => {
        const t = setTimeout(onClose, 4000);
        return () => clearTimeout(t);
    }, [onClose]);

    return (
        <div
            role="status"
            aria-live="polite"
            className={`fixed top-5 right-5 z-50 flex items-center gap-3 px-4 py-3 rounded-card shadow-elevated text-sm font-medium transition-all animate-in ${
                type === 'success'
                    ? 'bg-surface border border-success/30 text-success-fg'
                    : 'bg-surface border border-danger/30 text-danger-fg'
            }`}
        >
            <span
                className={`h-7 w-7 rounded-full flex items-center justify-center shrink-0 ${
                    type === 'success' ? 'bg-success-bg text-success-fg' : 'bg-danger-bg text-danger-fg'
                }`}
            >
                <Icon name={type === 'success' ? 'checkCircle' : 'alertCircle'} className="w-4 h-4" />
            </span>
            <span>{message}</span>
            <button
                type="button"
                onClick={onClose}
                aria-label="Dismiss notification"
                className="ml-1 p-1 text-ink-muted-text hover:text-ink-primary rounded transition-colors cursor-pointer"
            >
                <Icon name="x" className="w-4 h-4" />
            </button>
        </div>
    );
};

const SectionCard = ({ title, icon, children }) => (
    <Card>
        <CardHeader>
            <CardTitle className="flex items-center gap-2">
                {icon && <Icon name={icon} className="w-4 h-4 text-primary" />}
                <span>{title}</span>
            </CardTitle>
        </CardHeader>
        <CardBody>{children}</CardBody>
    </Card>
);

const FieldRow = ({ label, value, fallback = 'Not specified' }) => (
    <div className="flex flex-col sm:flex-row sm:items-start gap-1 sm:gap-4 py-2.5 border-b border-divider last:border-0">
        <span className="text-sm font-medium text-ink-muted-text sm:w-48 shrink-0">{label}</span>
        <span className="text-sm text-ink-primary break-words">{value || fallback}</span>
    </div>
);

const SkillForm = ({ skills, onAdd, disabled }) => {
    const [skillSource, setSkillSource] = useState('existing');
    const [selectedSkillId, setSelectedSkillId] = useState('');
    const [customSkillName, setCustomSkillName] = useState('');
    const [proficiency, setProficiency] = useState('BEGINNER');
    const [years, setYears] = useState('0');
    const [skillInputError, setSkillInputError] = useState('');

    const handleAdd = () => {
        if (skillSource === 'existing' && !selectedSkillId) {
            setSkillInputError('Select a skill from the list first.');
            return;
        }
        if (skillSource === 'new' && !customSkillName.trim()) {
            setSkillInputError('Enter a custom skill name.');
            return;
        }
        setSkillInputError('');

        const entry = {
            proficiencyLevel: proficiency,
            yearsOfExperience: parseFloat(years) || 0,
        };

        if (skillSource === 'existing') {
            const found = skills.find((s) => String(s.id) === selectedSkillId);
            if (!found) return;
            entry.skillId = found.id;
            entry.skillName = found.name;
        } else {
            entry.skillName = customSkillName.trim();
        }

        onAdd(entry);
        setSelectedSkillId('');
        setCustomSkillName('');
        setProficiency('BEGINNER');
        setYears('0');
    };

    return (
        <div
            className={`border border-dashed border-primary/30 rounded-card p-5 bg-accent-soft/45 space-y-4 transition-opacity ${
                disabled ? 'opacity-50 pointer-events-none' : ''
            }`}
        >
            <p className="text-xs font-semibold text-primary uppercase tracking-wider">Add a Skill</p>

            <div className="flex flex-wrap gap-2">
                {['existing', 'new'].map((src) => (
                    <Button
                        key={src}
                        type="button"
                        size="md"
                        variant={skillSource === src ? 'primary' : 'outline'}
                        className="min-h-[44px]"
                        onClick={() => {
                            setSkillSource(src);
                            setSkillInputError('');
                        }}
                    >
                        {src === 'existing' ? 'From list' : 'Type custom'}
                    </Button>
                ))}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {skillSource === 'existing' ? (
                    <Select
                        id="skill-select"
                        label="Skill"
                        value={selectedSkillId}
                        onChange={(e) => {
                            setSelectedSkillId(e.target.value);
                            if (skillInputError) setSkillInputError('');
                        }}
                        error={skillInputError}
                    >
                        <option value="">— Select skill —</option>
                        {skills.map((s) => (
                            <option key={s.id} value={s.id}>{s.name}</option>
                        ))}
                    </Select>
                ) : (
                    <Input
                        id="custom-skill"
                        label="Skill Name"
                        type="text"
                        placeholder="e.g. React, Python, Docker..."
                        value={customSkillName}
                        onChange={(e) => {
                            setCustomSkillName(e.target.value);
                            if (skillInputError) setSkillInputError('');
                        }}
                        error={skillInputError}
                    />
                )}

                <Select
                    id="proficiency"
                    label="Proficiency"
                    value={proficiency}
                    onChange={(e) => setProficiency(e.target.value)}
                >
                    {PROFICIENCY_LEVELS.map((level) => (
                        <option key={level} value={level}>
                            {level.charAt(0) + level.slice(1).toLowerCase()}
                        </option>
                    ))}
                </Select>

                <Input
                    id="years-exp"
                    label="Years of Experience"
                    type="number"
                    min="0"
                    max="50"
                    step="0.5"
                    value={years}
                    onChange={(e) => setYears(e.target.value)}
                />

                <div className="flex items-end">
                    <Button type="button" onClick={handleAdd} className="w-full min-h-[44px]">
                        <Icon name="plus" className="w-4 h-4" />
                        <span>Add Skill</span>
                    </Button>
                </div>
            </div>
        </div>
    );
};

const SkillsList = ({ skillEntries, onRemove }) => {
    if (!skillEntries || skillEntries.length === 0) {
        return <p className="text-sm text-ink-muted-text py-2">No skills added yet.</p>;
    }

    return (
        <div className="flex flex-wrap gap-2">
            {skillEntries.map((entry, idx) => (
                <Badge
                    key={`${entry.skillName}-${idx}`}
                    variant={proficiencyVariant[entry.proficiencyLevel] || 'neutral'}
                    size="md"
                    className="gap-1.5"
                >
                    <span>{entry.skillName}</span>
                    <span className="opacity-50">·</span>
                    <span>
                        {entry.proficiencyLevel
                            ? entry.proficiencyLevel.charAt(0) + entry.proficiencyLevel.slice(1).toLowerCase()
                            : '—'}
                    </span>
                    <span className="opacity-50">·</span>
                    <span>{entry.yearsOfExperience ?? 0}y</span>
                    {entry.verifiedByAssessment === true ? (
                        <span className="ml-1 text-[11px] font-semibold text-success-fg">
                            · Verified{entry.latestAssessedPercentage != null ? ` (${Math.round(entry.latestAssessedPercentage)}%)` : ''}
                        </span>
                    ) : entry.verifiedByAssessment === false ? (
                        <span className="ml-1 text-[11px] text-warning-fg">· Unverified</span>
                    ) : null}

                    {onRemove && (
                        <button
                            type="button"
                            onClick={() => onRemove(idx)}
                            className="ml-0.5 min-h-[28px] min-w-[28px] sm:min-h-[20px] sm:min-w-[20px] rounded-full flex items-center justify-center hover:bg-black/10 transition-colors cursor-pointer"
                            aria-label={`Remove ${entry.skillName}`}
                        >
                            <Icon name="x" className="w-3.5 h-3.5" />
                        </button>
                    )}
                </Badge>
            ))}
        </div>
    );
};

const ProfileForm = ({
    initialData,
    branches,
    domains,
    onBranchChange,
    onSubmit,
    isCreating,
    isSubmitting,
}) => {
    const initialBranchId = initialData?.branchId || initialData?.branch?.id || '';
    const initialDomainId = initialData?.domainId || initialData?.domain?.id || '';

    const [form, setForm] = useState({
        branchId: initialBranchId,
        academicLevel: initialData?.academicLevel || '',
        domainId: initialDomainId,
        teamSize: initialData?.teamSize || 2,
        availableTimeWeeks: initialData?.availableTimeWeeks || 8,
        previousExperience: initialData?.previousExperience || '',
        interests: initialData?.interests || '',
    });

    const [errors, setErrors] = useState({});

    const [skillEntries, setSkillEntries] = useState(
        initialData?.skills?.map((s) => ({
            skillId: s.skillId,
            skillName: s.skillName,
            proficiencyLevel: s.proficiencyLevel,
            yearsOfExperience: s.yearsOfExperience,
        })) || []
    );

    const [technologies, setTechnologies] = useState([]);
    const [selectedTechnologyId, setSelectedTechnologyId] = useState('');
    const [allSkills, setAllSkills] = useState([]);
    const [isLoadingTechs, setIsLoadingTechs] = useState(false);
    const [isLoadingSkills, setIsLoadingSkills] = useState(false);
    const [techLoadError, setTechLoadError] = useState(null);
    const [skillsLoadError, setSkillsLoadError] = useState(null);

    const [photoPreview, setPhotoPreview] = useState(initialData?.photoUrl || null);
    const [photoFile, setPhotoFile] = useState(null);
    const [removePhoto, setRemovePhoto] = useState(false);
    const [photoError, setPhotoError] = useState('');
    const [confirmPhotoDelete, setConfirmPhotoDelete] = useState(false);

    useEffect(() => {
        if (!initialDomainId) return;
        let cancelled = false;
        setIsLoadingTechs(true);
        setTechLoadError(null);
        studentService.getTechnologiesByDomain(initialDomainId)
            .then(res => { if (!cancelled) setTechnologies(res.data || []); })
            .catch(err => {
                if (!cancelled) {
                    setTechnologies([]);
                    setTechLoadError(err.response?.data?.message || 'Failed to load technologies for selected domain.');
                }
            })
            .finally(() => { if (!cancelled) setIsLoadingTechs(false); });
        return () => { cancelled = true; };
    }, []);

    useEffect(() => {
        if (!selectedTechnologyId) {
            setAllSkills([]);
            setSkillsLoadError(null);
            return;
        }
        let cancelled = false;
        setIsLoadingSkills(true);
        setSkillsLoadError(null);
        studentService.getSkillsByTechnology(selectedTechnologyId)
            .then(res => { if (!cancelled) setAllSkills(res.data || []); })
            .catch(err => {
                if (!cancelled) {
                    setAllSkills([]);
                    setSkillsLoadError(err.response?.data?.message || 'Failed to load skills for selected technology.');
                }
            })
            .finally(() => { if (!cancelled) setIsLoadingSkills(false); });
        return () => { cancelled = true; };
    }, [selectedTechnologyId]);

    const handlePhotoSelect = (e) => {
        const file = e.target.files[0];
        if (!file) return;
        if (file.size > 5 * 1024 * 1024) {
            setPhotoError('File is too large. Maximum size is 5 MB.');
            return;
        }
        setPhotoError('');
        setPhotoFile(file);
        setPhotoPreview(URL.createObjectURL(file));
        setRemovePhoto(false);
    };

    const handlePhotoRemoveConfirm = () => {
        setPhotoFile(null);
        setPhotoPreview(null);
        setRemovePhoto(true);
        setPhotoError('');
        setConfirmPhotoDelete(false);
    };

    const set = (field) => (e) => {
        setForm((prev) => ({ ...prev, [field]: e.target.value }));
        if (errors[field]) setErrors(prev => ({ ...prev, [field]: null }));
    };

    const addSkill = (entry) => {
        const isDuplicate = skillEntries.some(
            (s) => s.skillName?.toLowerCase() === entry.skillName?.toLowerCase()
        );
        if (!isDuplicate) {
            setSkillEntries((prev) => [...prev, entry]);
        }
    };

    const removeSkill = (idx) => {
        setSkillEntries((prev) => prev.filter((_, i) => i !== idx));
    };

    const handleBranchSelection = (e) => {
        const branchId = e.target.value;
        setForm((prev) => ({ ...prev, branchId, domainId: '' }));
        setErrors(prev => ({ ...prev, branchId: null, domainId: null }));
        setTechnologies([]);
        setSelectedTechnologyId('');
        setAllSkills([]);
        onBranchChange(branchId);
    };

    const handleDomainSelection = (e) => {
        const domainId = e.target.value;
        setForm((prev) => ({ ...prev, domainId }));
        setErrors(prev => ({ ...prev, domainId: null }));
        setSelectedTechnologyId('');
        setAllSkills([]);
        setSkillEntries([]);

        if (!domainId) {
            setTechnologies([]);
            return;
        }

        setIsLoadingTechs(true);
        studentService.getTechnologiesByDomain(domainId)
            .then(res => setTechnologies(res.data || []))
            .catch(() => setTechnologies([]))
            .finally(() => setIsLoadingTechs(false));
    };

    const handleTechnologySelection = (e) => {
        setSelectedTechnologyId(e.target.value);
    };

    const validate = () => {
        const errs = {};
        if (!form.branchId) errs.branchId = 'Please select your engineering branch.';
        if (!form.domainId) errs.domainId = 'Please select your project domain.';
        if (!form.teamSize) errs.teamSize = 'Team size is required.';
        if (!form.availableTimeWeeks) errs.availableTimeWeeks = 'Available time is required.';

        const selectedBranch = branches.find((b) => String(b.id) === String(form.branchId));
        if (selectedBranch) {
            const lower = selectedBranch.name.toLowerCase();
            const isEng = lower.includes('engineering') || ['cse', 'ise', 'ece', 'eee', 'mech', 'civil'].some(s => lower.includes(s));
            if (isEng && !form.academicLevel) {
                errs.academicLevel = 'Academic level (UG / PG) is required for engineering branches.';
            }
        }

        return errs;
    };

    const handleSubmit = (e) => {
        e.preventDefault();
        const errs = validate();
        if (Object.keys(errs).length) {
            setErrors(errs);
            const firstErrorEl = document.querySelector('[data-error="true"]');
            if (firstErrorEl) firstErrorEl.scrollIntoView({ behavior: 'smooth', block: 'center' });
            return;
        }

        onSubmit({
            profile: {
                branchId: Number(form.branchId),
                academicLevel: form.academicLevel || null,
                domainId: Number(form.domainId),
                technologyId: selectedTechnologyId ? Number(selectedTechnologyId) : null,
                teamSize: Number(form.teamSize),
                availableTimeWeeks: Number(form.availableTimeWeeks),
                previousExperience: form.previousExperience,
                interests: form.interests,
            },
            skills: skillEntries,
            photoFile,
            removePhoto,
        });
    };

    return (
        <form onSubmit={handleSubmit} className="space-y-6" noValidate>
            <ConfirmDialog
                open={confirmPhotoDelete}
                onClose={() => setConfirmPhotoDelete(false)}
                onConfirm={handlePhotoRemoveConfirm}
                title="Remove profile photo"
                description="Are you sure you want to remove your profile photo? Changes take effect when you save."
                confirmLabel="Remove Photo"
            />

            <SectionCard title="Profile Photo" icon="user">
                <div className="flex flex-col sm:flex-row sm:items-center gap-5">
                    <div className="h-20 w-20 shrink-0 rounded-full bg-surface-secondary overflow-hidden border border-border flex items-center justify-center">
                        {photoPreview ? (
                            <img src={photoPreview} alt="Profile preview" className="h-full w-full object-cover" />
                        ) : (
                            <Icon name="user" className="h-9 w-9 text-ink-muted-text" />
                        )}
                    </div>
                    <div className="space-y-2.5 flex-1">
                        <div className="flex gap-2.5 flex-wrap">
                            <label className="cursor-pointer inline-flex items-center min-h-[44px] bg-surface px-4 py-2 border border-input-border rounded-control text-sm font-medium text-ink-primary hover:bg-surface-secondary hover:border-primary transition-colors focus-within:outline-2 focus-within:outline-primary">
                                <span>Choose Image</span>
                                <input type="file" className="sr-only" accept=".jpg,.jpeg,.png,.webp" onChange={handlePhotoSelect} />
                            </label>
                            {(photoPreview || photoFile) && (
                                <Button variant="danger-outline" size="md" className="min-h-[44px]" onClick={() => setConfirmPhotoDelete(true)}>
                                    <Icon name="trash" className="w-4 h-4" />
                                    <span>Remove</span>
                                </Button>
                            )}
                        </div>
                        <p className="text-xs text-ink-muted-text">JPG, PNG, or WEBP · Max 5 MB</p>
                        {photoError && (
                            <p role="alert" className="text-xs font-medium text-danger-fg">{photoError}</p>
                        )}
                    </div>
                </div>
            </SectionCard>

            <SectionCard title="Education" icon="graduationCap">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div data-error={Boolean(errors.branchId)}>
                        <Select
                            id="branch"
                            label="Engineering Branch"
                            required
                            value={form.branchId}
                            onChange={handleBranchSelection}
                            error={errors.branchId}
                        >
                            <option value="">— Select branch —</option>
                            {branches.map((b) => (
                                <option key={b.id} value={b.id}>{b.name}</option>
                            ))}
                        </Select>
                    </div>

                    <div data-error={Boolean(errors.academicLevel)}>
                        <Select
                            id="academic-level"
                            label="Academic Level"
                            value={form.academicLevel}
                            onChange={set('academicLevel')}
                            error={errors.academicLevel}
                        >
                            <option value="">— Select level —</option>
                            {ACADEMIC_LEVELS.map((l) => (
                                <option key={l.value} value={l.value}>{l.label}</option>
                            ))}
                        </Select>
                    </div>

                    <div data-error={Boolean(errors.domainId)}>
                        <Select
                            id="domain"
                            label="Project Domain"
                            required
                            value={form.domainId}
                            onChange={handleDomainSelection}
                            disabled={!form.branchId}
                            error={errors.domainId}
                        >
                            <option value="">
                                {form.branchId ? '— Select domain —' : '— Select branch first —'}
                            </option>
                            {domains.map((d) => (
                                <option key={d.id} value={d.id}>{d.name}</option>
                            ))}
                        </Select>
                    </div>

                    <Select
                        id="technology"
                        label={isLoadingTechs ? 'Technology / Stack (loading...)' : 'Technology / Stack'}
                        value={selectedTechnologyId}
                        onChange={handleTechnologySelection}
                        disabled={!form.domainId || isLoadingTechs}
                    >
                        <option value="">
                            {!form.domainId
                                ? '— Select domain first —'
                                : isLoadingTechs
                                    ? 'Loading...'
                                    : technologies.length === 0
                                        ? '— No technologies mapped —'
                                        : '— Select technology —'}
                        </option>
                        {technologies.map((tech) => (
                            <option key={tech.id} value={tech.id}>{tech.name}</option>
                        ))}
                    </Select>

                    {(techLoadError || skillsLoadError) && (
                        <div className="sm:col-span-2 text-xs text-danger-fg bg-danger-bg border border-danger/30 rounded-control px-3 py-2" role="alert">
                            {techLoadError || skillsLoadError}
                        </div>
                    )}
                </div>
            </SectionCard>

            <SectionCard title="Project Preferences" icon="wrench">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
                    <div>
                        <label htmlFor="team-size" className="block text-sm font-medium text-ink-primary mb-1.5">
                            Preferred Team Size <span className="text-danger-fg">*</span>
                        </label>
                        <input
                            id="team-size"
                            type="range"
                            min={1}
                            max={20}
                            value={form.teamSize}
                            onChange={set('teamSize')}
                            className="w-full accent-primary"
                        />
                        <div className="flex justify-between items-center mt-2">
                            <span className="text-xs text-ink-muted-text">1</span>
                            <p className="text-primary font-bold text-lg">
                                {form.teamSize}{' '}
                                <span className="text-sm font-normal text-ink-secondary">
                                    {Number(form.teamSize) === 1 ? 'person' : 'people'}
                                </span>
                            </p>
                            <span className="text-xs text-ink-muted-text">20</span>
                        </div>
                    </div>

                    <div>
                        <label htmlFor="avail-weeks" className="block text-sm font-medium text-ink-primary mb-1.5">
                            Available Development Time <span className="text-danger-fg">*</span>
                        </label>
                        <input
                            id="avail-weeks"
                            type="range"
                            min={1}
                            max={52}
                            value={form.availableTimeWeeks}
                            onChange={set('availableTimeWeeks')}
                            className="w-full accent-primary"
                        />
                        <div className="flex justify-between items-center mt-2">
                            <span className="text-xs text-ink-muted-text">1w</span>
                            <p className="text-primary font-bold text-lg">
                                {form.availableTimeWeeks}{' '}
                                <span className="text-sm font-normal text-ink-secondary">
                                    {Number(form.availableTimeWeeks) === 1 ? 'week' : 'weeks'}
                                </span>
                            </p>
                            <span className="text-xs text-ink-muted-text">52w</span>
                        </div>
                    </div>
                </div>
            </SectionCard>

            <SectionCard title="Experience & Interests" icon="sparkles">
                <div className="space-y-4">
                    <Textarea
                        id="prev-exp"
                        label="Previous Experience"
                        rows={4}
                        placeholder="Describe any past projects, internships, or relevant work..."
                        value={form.previousExperience}
                        onChange={set('previousExperience')}
                    />
                    <Textarea
                        id="interests"
                        label="Interests"
                        rows={4}
                        placeholder="What topics, technologies, or domains excite you most?"
                        value={form.interests}
                        onChange={set('interests')}
                    />
                </div>
            </SectionCard>

            <SectionCard title="Skills" icon="layers">
                <div className="space-y-4">
                    {!selectedTechnologyId && (
                        <div className="flex items-start gap-3 rounded-card bg-warning-bg border border-warning/30 px-4 py-3 text-sm text-warning-fg">
                            <Icon name="alertTriangle" className="w-4 h-4 mt-0.5 shrink-0 text-warning-fg" />
                            <span>Select a <strong>Technology / Stack</strong> in the Education section above to load available skills. You can also type custom skill names.</span>
                        </div>
                    )}

                    {isLoadingSkills && (
                        <p className="text-sm text-primary">Loading skills for selected technology...</p>
                    )}

                    <SkillsList skillEntries={skillEntries} onRemove={removeSkill} />
                    <SkillForm skills={allSkills} onAdd={addSkill} disabled={false} />
                </div>
            </SectionCard>

            <div className="flex flex-col sm:flex-row gap-3 justify-end pt-2">
                <Button type="submit" size="lg" loading={isSubmitting}>
                    <Icon name="checkCircle" className="w-4 h-4" />
                    <span>
                        {isSubmitting
                            ? (isCreating ? 'Creating profile...' : 'Saving changes...')
                            : (isCreating ? 'Create Profile' : 'Save Changes')}
                    </span>
                </Button>
            </div>
        </form>
    );
};

const ProfileView = ({ profile, onEdit }) => {
    const skillCount = profile.skills?.length || 0;
    const verifiedCount = (profile.skills || []).filter((s) => s.verifiedByAssessment === true).length;
    const profLevels = ['EXPERT', 'ADVANCED', 'INTERMEDIATE', 'BEGINNER'];
    const skillChartItems = skillCount > 0
        ? profLevels
            .map((lvl) => {
                const count = profile.skills.filter((s) => (s.proficiencyLevel || 'BEGINNER') === lvl).length;
                if (count === 0) return null;
                return {
                    label: lvl.charAt(0) + lvl.slice(1).toLowerCase(),
                    value: Math.round((count / skillCount) * 100),
                    text: `${count} skill${count === 1 ? '' : 's'}`,
                    tone: lvl === 'EXPERT' || lvl === 'ADVANCED' ? 'success' : lvl === 'INTERMEDIATE' ? 'info' : 'neutral',
                };
            })
            .filter(Boolean)
        : [];

    return (
        <div className="space-y-6">
            <section className="rounded-panel bg-navy text-ink-on-dark border border-sidebar-active shadow-elevated p-5 sm:p-6">
                <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-5">
                    <div className="flex items-center gap-4 min-w-0">
                        <div className="h-16 w-16 sm:h-20 sm:w-20 rounded-full bg-sidebar-active border border-white/15 overflow-hidden flex items-center justify-center shrink-0">
                            {profile.photoUrl ? (
                                <img src={profile.photoUrl} alt={profile.username} className="h-full w-full object-cover" />
                            ) : (
                                <span className="text-2xl font-bold uppercase text-ink-on-dark">{profile.username?.charAt(0)}</span>
                            )}
                        </div>
                        <div className="min-w-0">
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sidebar-active text-ink-on-dark border border-white/10">
                                <Icon name="user" className="w-3.5 h-3.5 text-accent" />
                                <span>Student Profile</span>
                            </span>
                            <h2 className="text-xl sm:text-2xl font-bold text-ink-on-dark mt-2 truncate">{profile.username}</h2>
                            <p className="text-ink-secondary-on-dark text-sm mt-0.5 break-words">
                                {profile.branchName || profile.branch?.name || 'Not specified'}
                                {' · '}
                                {profile.domainName || profile.domain?.name || 'Not specified'}
                                {profile.academicLevel && ` · ${ACADEMIC_LEVELS.find(l => l.value === profile.academicLevel)?.label || profile.academicLevel}`}
                            </p>
                        </div>
                    </div>

                    <button
                        type="button"
                        onClick={onEdit}
                        className="inline-flex items-center justify-center gap-2 min-h-[44px] px-4 py-2 rounded-control bg-primary hover:bg-primary-hover text-ink-on-dark text-sm font-semibold transition-colors cursor-pointer self-start sm:self-auto shrink-0"
                    >
                        <Icon name="edit" className="w-4 h-4" />
                        <span>Edit Profile</span>
                    </button>
                </div>
            </section>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                <KpiCard
                    icon="layers"
                    label="Skills"
                    value={skillCount}
                    sub="Registered competencies"
                    tone="primary"
                />
                <KpiCard
                    icon="checkCircle"
                    label="Verified"
                    value={verifiedCount}
                    sub="Verified by quiz"
                    tone="success"
                />
                <KpiCard
                    icon="clock"
                    label="Timeline"
                    value={`${profile.availableTimeWeeks || 0}w`}
                    sub="Available duration"
                    tone="info"
                />
                <KpiCard
                    icon="users"
                    label="Team Size"
                    value={profile.teamSize || 0}
                    sub={profile.teamSize === 1 ? 'Solo contributor' : 'Project members'}
                    tone="warning"
                />
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <SectionCard title="Education" icon="graduationCap">
                    <FieldRow label="Branch" value={profile.branchName || profile.branch?.name} />
                    <FieldRow label="Domain" value={profile.domainName || profile.domain?.name} />
                    <FieldRow
                        label="Academic Level"
                        value={ACADEMIC_LEVELS.find(l => l.value === profile.academicLevel)?.label}
                    />
                </SectionCard>

                <SectionCard title="Project Preferences" icon="wrench">
                    <FieldRow
                        label="Team Size"
                        value={`${profile.teamSize || 0} ${profile.teamSize === 1 ? 'person' : 'people'}`}
                    />
                    <FieldRow
                        label="Available Time"
                        value={`${profile.availableTimeWeeks || 0} ${profile.availableTimeWeeks === 1 ? 'week' : 'weeks'}`}
                    />
                </SectionCard>
            </div>

            <SectionCard title="Experience & Interests" icon="sparkles">
                <FieldRow label="Previous Experience" value={profile.previousExperience} />
                <FieldRow label="Interests" value={profile.interests} />
            </SectionCard>

            <SectionCard title="Skills & Proficiency" icon="layers">
                {profile.skills && profile.skills.length > 0 ? (
                    <div className="space-y-5">
                        <SkillsList skillEntries={profile.skills} onRemove={null} />
                        <div className="pt-3 border-t border-divider">
                            <ChartWrapper
                                title="Skill Proficiency Breakdown"
                                subtitle="Share of registered skills by declared level"
                                items={skillChartItems}
                                valueSuffix="%"
                            />
                        </div>
                    </div>
                ) : (
                    <p className="text-sm text-ink-secondary">
                        No skills added yet.{' '}
                        <button
                            type="button"
                            onClick={onEdit}
                            className="inline-flex items-center min-h-[44px] sm:min-h-0 text-primary font-semibold hover:underline cursor-pointer"
                        >
                            Edit your profile
                        </button>{' '}
                        to add skills.
                    </p>
                )}
            </SectionCard>

            <p className="text-sm sm:text-xs text-ink-muted-text text-right">
                Last updated:{' '}
                {profile.updatedAt
                    ? new Date(profile.updatedAt).toLocaleString()
                    : 'Not available'}
            </p>
        </div>
    );
};

const StudentProfilePage = () => {
    useContext(AuthContext);

    const [mode, setMode] = useState('loading');
    const [profile, setProfile] = useState(null);

    const [branches, setBranches] = useState([]);
    const [domains, setDomains] = useState([]);
    const [toast, setToast] = useState(null);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [isLoadingDomains, setIsLoadingDomains] = useState(false);
    const [loadError, setLoadError] = useState(null);

    const showToast = (message, type = 'success') => setToast({ message, type });

    const loadProfilePageData = React.useCallback(async (isCancelled = () => false) => {
        setMode('loading');
        setLoadError(null);
        try {
            const branchRes = await studentService.getBranches();
            if (!isCancelled()) setBranches(branchRes.data || []);
        } catch (err) {
            console.error('Failed to load branches:', err);
            if (!isCancelled()) showToast('Failed to load engineering branches', 'error');
        }

        try {
            const profileRes = await studentService.getMyProfile();
            if (isCancelled()) return;
            const existingProfile = profileRes.data;
            setProfile(existingProfile);

            const branchId = existingProfile?.branchId || existingProfile?.branch?.id;
            if (branchId) {
                try {
                    setIsLoadingDomains(true);
                    const domainRes = await studentService.getDomainsByBranch(branchId);
                    if (!isCancelled()) setDomains(domainRes.data || []);
                } catch {
                    if (!isCancelled()) showToast('Failed to load project domains', 'error');
                } finally {
                    if (!isCancelled()) setIsLoadingDomains(false);
                }
            }

            if (!isCancelled()) setMode('view');
        } catch (err) {
            if (isCancelled()) return;
            if (err.response?.status === 400 || err.response?.status === 404) {
                setMode('create');
            } else {
                console.error('Failed to load profile:', err);
                setLoadError(err.response?.data?.message || err.message || 'Failed to load your student profile.');
                setMode('error');
            }
        }
    }, []);

    useEffect(() => {
        let cancelled = false;
        loadProfilePageData(() => cancelled);
        return () => { cancelled = true; };
    }, [loadProfilePageData]);

    const handleBranchChange = async (branchId) => {
        setDomains([]);
        if (!branchId) return;

        try {
            setIsLoadingDomains(true);
            const response = await studentService.getDomainsByBranch(branchId);
            setDomains(response.data || []);
        } catch (err) {
            console.error('Failed to load domains for branch:', err);
            showToast('Failed to load project domains', 'error');
        } finally {
            setIsLoadingDomains(false);
        }
    };

    const handleCreateOrUpdate = async ({ profile: profileData, skills, photoFile, removePhoto }) => {
        setIsSubmitting(true);

        try {
            let savedProfile;

            if (mode === 'create') {
                const res = await studentService.createProfile(profileData);
                savedProfile = res.data;
                showToast('Profile created successfully!');
            } else {
                const res = await studentService.updateProfile(profile.id, profileData);
                savedProfile = res.data;
                showToast('Profile updated successfully!');
            }

            const skillsRes = await studentService.replaceSkills(savedProfile.id, {
                skills: skills.map((s) => ({
                    skillId: s.skillId || null,
                    skillName: s.skillName || null,
                    proficiencyLevel: s.proficiencyLevel || 'BEGINNER',
                    yearsOfExperience: s.yearsOfExperience != null ? Number(s.yearsOfExperience) : 0.0,
                })),
            });
            let finalProfile = skillsRes.data;

            if (removePhoto) {
                const photoRes = await studentService.deletePhoto(finalProfile.id);
                finalProfile = photoRes.data;
            } else if (photoFile) {
                const formData = new FormData();
                formData.append('photo', photoFile);
                const photoRes = await studentService.uploadPhoto(finalProfile.id, formData);
                finalProfile = photoRes.data;
            }

            setProfile(finalProfile);
            setMode('view');
        } catch (err) {
            console.error('Profile save error:', err);
            const msg =
                err.response?.data?.error ||
                err.response?.data?.message ||
                Object.values(err.response?.data || {}).join(', ') ||
                'Something went wrong';
            showToast(msg, 'error');
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="max-w-4xl mx-auto space-y-6">
            {toast && (
                <Toast
                    message={toast.message}
                    type={toast.type}
                    onClose={() => setToast(null)}
                />
            )}

            <PageHeader
                eyebrow="Get Started"
                icon="user"
                title={mode === 'create' ? 'Create Your Profile' : 'My Profile'}
                description={
                    mode === 'create'
                        ? 'Tell us about your academic branch, project domain, and skills so we can match suitable projects.'
                        : mode === 'edit'
                            ? 'Update your profile details, project availability, and skills below.'
                            : 'Your academic branch, project domain, availability, and registered technical skills.'
                }
                actions={
                    mode === 'edit' ? (
                        <Button variant="outline" size="sm" onClick={() => setMode('view')}>
                            <Icon name="chevronLeft" className="w-4 h-4" />
                            <span>Cancel editing</span>
                        </Button>
                    ) : null
                }
            />

            {mode === 'loading' && (
                <div className="space-y-4">
                    <SkeletonCard lines={3} />
                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                        <SkeletonCard lines={3} />
                        <SkeletonCard lines={3} />
                    </div>
                </div>
            )}

            {mode === 'error' && (
                <ErrorState
                    title="Unable to load your profile"
                    message={loadError || 'An unexpected error occurred while fetching your profile.'}
                    onRetry={() => loadProfilePageData()}
                />
            )}

            {(mode === 'create' || mode === 'edit') && (
                <ProfileForm
                    initialData={mode === 'edit' ? profile : null}
                    branches={branches}
                    domains={domains}
                    onBranchChange={handleBranchChange}
                    isLoadingDomains={isLoadingDomains}
                    onSubmit={handleCreateOrUpdate}
                    isCreating={mode === 'create'}
                    isSubmitting={isSubmitting}
                />
            )}

            {mode === 'view' && profile && (
                <ProfileView
                    profile={profile}
                    onEdit={() => setMode('edit')}
                />
            )}
        </div>
    );
};

export default StudentProfilePage;
