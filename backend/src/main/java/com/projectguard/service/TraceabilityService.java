package com.projectguard.service;

import com.projectguard.dto.change.ProjectRequirementDto;
import com.projectguard.dto.traceability.*;
import com.projectguard.entity.*;
import com.projectguard.entity.enums.Role;
import com.projectguard.exception.BadRequestException;
import com.projectguard.exception.ResourceNotFoundException;
import com.projectguard.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 21 — Requirement-Design-Implementation-Test Traceability Service.
 * Computes bidirectional traceability coverage strictly from persisted linked artifacts.
 * Never automatically marks requirements as implemented or tested without supporting records.
 */
@Service
@Transactional
public class TraceabilityService {

    private final ProjectRequirementRepository requirementRepository;
    private final TraceabilityDesignItemRepository designRepository;
    private final TraceabilityImplItemRepository implRepository;
    private final TraceabilityTestItemRepository testRepository;
    private final TraceabilityLinkRepository linkRepository;
    private final ProjectExecutionService executionService;

    public TraceabilityService(ProjectRequirementRepository requirementRepository,
                               TraceabilityDesignItemRepository designRepository,
                               TraceabilityImplItemRepository implRepository,
                               TraceabilityTestItemRepository testRepository,
                               TraceabilityLinkRepository linkRepository,
                               ProjectExecutionService executionService) {
        this.requirementRepository = requirementRepository;
        this.designRepository = designRepository;
        this.implRepository = implRepository;
        this.testRepository = testRepository;
        this.linkRepository = linkRepository;
        this.executionService = executionService;
    }

    // ─── Requirement CRUD (Student-Scoped + Safe on Catalog Projects) ─────────

    public ProjectRequirementDto createRequirement(String username, Long projectId, CreateRequirementRequest req) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        long count = requirementRepository.findEffectiveRequirements(projectId, profile.getId()).size();
        ProjectRequirement entity = new ProjectRequirement();
        entity.setProject(project);
        entity.setStudentProfile(profile);
        entity.setReqCode(req.getReqCode() != null && !req.getReqCode().isBlank()
                ? req.getReqCode().trim().toUpperCase()
                : String.format("REQ-%03d", count + 1));
        entity.setTitle(req.getTitle().trim());
        entity.setRequirementText(req.getRequirementText().trim());
        entity.setCategory(req.getCategory() != null ? req.getCategory().trim().toUpperCase() : "FUNCTIONAL");
        entity.setPriority(req.getPriority() != null ? req.getPriority().trim().toUpperCase() : "MEDIUM");
        entity.setComplexityLevel(req.getComplexityLevel() != null ? req.getComplexityLevel().trim().toUpperCase() : "MEDIUM");
        entity.setVersionNumber(1);
        entity.setStatus("ACTIVE");

        return toRequirementDto(requirementRepository.save(entity));
    }

    public DesignItemDto createDesignItem(String username, Long projectId, DesignItemDto dto) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        String title = validateMeaningfulText(dto.getTitle(), "Design component title");
        String refPath = dto.getReferencePath() != null
                ? validateArtifactReference(dto.getReferencePath(), "Design reference path")
                : null;

        long count = designRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profile.getId()).size();
        TraceabilityDesignItem entity = new TraceabilityDesignItem();
        entity.setProject(project);
        entity.setStudentProfile(profile);
        entity.setDesignCode(dto.getDesignCode() != null && !dto.getDesignCode().isBlank()
                ? dto.getDesignCode().trim().toUpperCase()
                : String.format("DES-%03d", count + 1));
        entity.setTitle(title);
        entity.setComponentType(dto.getComponentType() != null ? dto.getComponentType().trim().toUpperCase() : "ARCHITECTURE");
        entity.setReferencePath(refPath);
        entity.setDescription(dto.getDescription());
        return toDesignDto(designRepository.save(entity));
    }

    public ImplItemDto createImplItem(String username, Long projectId, ImplItemDto dto) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        String title = validateMeaningfulText(dto.getTitle(), "Implementation component title");
        String fileRef = validateArtifactReference(dto.getFileOrClassRef(), "Implementation file/class reference");

        long count = implRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profile.getId()).size();
        TraceabilityImplItem entity = new TraceabilityImplItem();
        entity.setProject(project);
        entity.setStudentProfile(profile);
        entity.setImplCode(dto.getImplCode() != null && !dto.getImplCode().isBlank()
                ? dto.getImplCode().trim().toUpperCase()
                : String.format("IMP-%03d", count + 1));
        entity.setTitle(title);
        entity.setArtifactType(dto.getArtifactType() != null ? dto.getArtifactType().trim().toUpperCase() : "CLASS");
        entity.setFileOrClassRef(fileRef);
        entity.setModuleName(dto.getModuleName());
        entity.setDescription(dto.getDescription());
        return toImplDto(implRepository.save(entity));
    }

    public TestItemDto createTestItem(String username, Long projectId, TestItemDto dto) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        String title = validateMeaningfulText(dto.getTitle(), "Test case title");
        String testRef = validateArtifactReference(dto.getTestReference(), "Test reference");
        String execStatus = dto.getExecutionStatus() != null && !dto.getExecutionStatus().isBlank()
                ? dto.getExecutionStatus().trim().toUpperCase()
                : "NOT_RUN";
        if (!Set.of("NOT_RUN", "PASSED", "FAILED").contains(execStatus)) {
            throw new BadRequestException("Execution status must be NOT_RUN, PASSED, or FAILED.");
        }

        long count = testRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profile.getId()).size();
        TraceabilityTestItem entity = new TraceabilityTestItem();
        entity.setProject(project);
        entity.setStudentProfile(profile);
        entity.setTestCode(dto.getTestCode() != null && !dto.getTestCode().isBlank()
                ? dto.getTestCode().trim().toUpperCase()
                : String.format("TST-%03d", count + 1));
        entity.setTitle(title);
        entity.setTestType(dto.getTestType() != null ? dto.getTestType().trim().toUpperCase() : "INTEGRATION");
        entity.setTestReference(testRef);
        entity.setExecutionStatus(execStatus);
        if ("PASSED".equals(execStatus) || "FAILED".equals(execStatus)) {
            entity.setLastVerifiedAt(LocalDateTime.now());
        }
        return toTestDto(testRepository.save(entity));
    }

    public TestItemDto updateTestExecutionStatus(String username, Long testItemId, String executionStatus) {
        User user = executionService.getUser(username);
        TraceabilityTestItem item = testRepository.findById(testItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Test item not found: " + testItemId));
        enforceOwnership(item.getProject(), item.getStudentProfile(), user);
        String upper = executionStatus.trim().toUpperCase();
        if (!Set.of("NOT_RUN", "PASSED", "FAILED").contains(upper)) {
            throw new BadRequestException("Execution status must be NOT_RUN, PASSED, or FAILED.");
        }
        item.setExecutionStatus(upper);
        item.setLastVerifiedAt(LocalDateTime.now());
        return toTestDto(testRepository.save(item));
    }

    // ─── Bidirectional Link Creation & Verification ───────────────────────────

    public TraceabilityLinkDto createLink(String username, Long projectId, CreateTraceabilityLinkRequest req) {
        User user = executionService.getUser(username);
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);

        String srcType = req.getSourceType().trim().toUpperCase();
        String tgtType = req.getTargetType().trim().toUpperCase();

        validateLinkPairAndOwnership(srcType, req.getSourceId(), tgtType, req.getTargetId(), project.getId(), profile.getId(), user);

        Optional<TraceabilityLink> existing = linkRepository
                .findByProjectIdAndStudentProfileIdAndSourceTypeAndSourceIdAndTargetTypeAndTargetId(
                        project.getId(), profile.getId(), srcType, req.getSourceId(), tgtType, req.getTargetId());
        if (existing.isPresent()) {
            throw new BadRequestException("This traceability link already exists.");
        }

        TraceabilityLink link = new TraceabilityLink();
        link.setProject(project);
        link.setStudentProfile(profile);
        link.setSourceType(srcType);
        link.setSourceId(req.getSourceId());
        link.setTargetType(tgtType);
        link.setTargetId(req.getTargetId());
        link.setIsVerified(Boolean.TRUE.equals(req.getIsVerified()));
        if (Boolean.TRUE.equals(req.getIsVerified())) {
            link.setVerifiedByUsername(user.getUsername());
            link.setVerifiedAt(LocalDateTime.now());
        }
        link.setNotes(req.getNotes());

        TraceabilityLink saved = linkRepository.save(link);
        return toLinkDto(saved, buildLabelMap(project.getId(), profile.getId()));
    }

    public TraceabilityLinkDto verifyLink(String username, Long linkId, boolean verified) {
        User user = executionService.getUser(username);
        TraceabilityLink link = linkRepository.findById(linkId)
                .orElseThrow(() -> new ResourceNotFoundException("Traceability link not found: " + linkId));
        enforceOwnership(link.getProject(), link.getStudentProfile(), user);
        link.setIsVerified(verified);
        link.setVerifiedByUsername(verified ? user.getUsername() : null);
        link.setVerifiedAt(verified ? LocalDateTime.now() : null);
        TraceabilityLink saved = linkRepository.save(link);
        return toLinkDto(saved, buildLabelMap(link.getProject().getId(), link.getStudentProfile().getId()));
    }

    public void deleteLink(String username, Long linkId) {
        User user = executionService.getUser(username);
        TraceabilityLink link = linkRepository.findById(linkId)
                .orElseThrow(() -> new ResourceNotFoundException("Traceability link not found: " + linkId));
        enforceOwnership(link.getProject(), link.getStudentProfile(), user);
        linkRepository.delete(link);
    }

    // ─── Traceability Matrix & Gap Analysis ───────────────────────────────────

    @Transactional(readOnly = true)
    public TraceabilitySummaryResponse getTraceabilitySummary(String username, Long projectId) {
        User user = executionService.getUser(username);
        if (user.getRole() == Role.ADMIN) {
            Project project = executionService.getAuthorizedProject(projectId, null, user);
            StudentProfile ownerProfile = project.getStudentProfile();
            if (ownerProfile == null) {
                TraceabilitySummaryResponse emptyAdmin = new TraceabilitySummaryResponse();
                emptyAdmin.setProjectId(project.getId());
                emptyAdmin.setProjectTitle(project.getTitle());
                emptyAdmin.setInsufficientData(true);
                return emptyAdmin;
            }
            return computeSummary(project, ownerProfile);
        }
        StudentProfile profile = executionService.resolveStudentProfile(user);
        Project project = executionService.getAuthorizedProject(projectId, profile, user);
        return computeSummary(project, profile);
    }

    @Transactional(readOnly = true)
    public TraceabilitySummaryResponse computeSummary(Project project, StudentProfile profile) {
        Long projectId = project.getId();
        Long studentProfileId = profile != null ? profile.getId() : null;

        List<ProjectRequirement> requirements = studentProfileId != null
                ? requirementRepository.findEffectiveRequirements(projectId, studentProfileId)
                : requirementRepository.findByProjectId(projectId);
        List<TraceabilityDesignItem> designs = studentProfileId != null
                ? designRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, studentProfileId)
                : Collections.emptyList();
        List<TraceabilityImplItem> impls = studentProfileId != null
                ? implRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, studentProfileId)
                : Collections.emptyList();
        List<TraceabilityTestItem> tests = studentProfileId != null
                ? testRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, studentProfileId)
                : Collections.emptyList();
        List<TraceabilityLink> links = studentProfileId != null
                ? linkRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, studentProfileId)
                : Collections.emptyList();

        Map<Long, TraceabilityDesignItem> designMap = designs.stream().collect(Collectors.toMap(TraceabilityDesignItem::getId, d -> d));
        Map<Long, TraceabilityImplItem> implMap = impls.stream().collect(Collectors.toMap(TraceabilityImplItem::getId, i -> i));
        Map<Long, TraceabilityTestItem> testMap = tests.stream().collect(Collectors.toMap(TraceabilityTestItem::getId, t -> t));

        Map<String, String> labelMap = buildLabelMapFromLists(requirements, designs, impls, tests);

        // Index edges
        Map<Long, List<TraceabilityLink>> reqToDesignLinks = new HashMap<>();
        Map<Long, List<TraceabilityLink>> designToImplLinks = new HashMap<>();
        Map<Long, List<TraceabilityLink>> implToTestLinks = new HashMap<>();
        Map<Long, List<TraceabilityLink>> reqToImplDirect = new HashMap<>();

        Set<Long> designsLinkedFromReq = new HashSet<>();
        Set<Long> implsWithTests = new HashSet<>();
        Set<Long> testsMappedToImpl = new HashSet<>();

        for (TraceabilityLink l : links) {
            if ("REQUIREMENT".equals(l.getSourceType()) && "DESIGN".equals(l.getTargetType())) {
                reqToDesignLinks.computeIfAbsent(l.getSourceId(), k -> new ArrayList<>()).add(l);
                designsLinkedFromReq.add(l.getTargetId());
            } else if ("DESIGN".equals(l.getSourceType()) && "IMPLEMENTATION".equals(l.getTargetType())) {
                designToImplLinks.computeIfAbsent(l.getSourceId(), k -> new ArrayList<>()).add(l);
            } else if ("IMPLEMENTATION".equals(l.getSourceType()) && "TEST".equals(l.getTargetType())) {
                implToTestLinks.computeIfAbsent(l.getSourceId(), k -> new ArrayList<>()).add(l);
                implsWithTests.add(l.getSourceId());
                testsMappedToImpl.add(l.getTargetId());
            } else if ("REQUIREMENT".equals(l.getSourceType()) && "IMPLEMENTATION".equals(l.getTargetType())) {
                reqToImplDirect.computeIfAbsent(l.getSourceId(), k -> new ArrayList<>()).add(l);
            }
        }

        List<TraceabilityMatrixRowDto> matrix = new ArrayList<>();
        int fullyTraced = 0;
        int verifiedTraced = 0;
        int missingDesignCount = 0;
        int missingImplCount = 0;
        int missingTestCount = 0;
        List<String> reqsWithoutImpl = new ArrayList<>();

        // Also track which impls and tests actually reach back to at least one requirement
        Set<Long> implsLinkedFromRequirement = new HashSet<>();
        Set<Long> testsLinkedFromRequirement = new HashSet<>();

        for (ProjectRequirement req : requirements) {
            List<TraceabilityLink> dLinks = reqToDesignLinks.getOrDefault(req.getId(), Collections.emptyList());
            List<TraceabilityDesignItem> linkedDesigns = dLinks.stream()
                    .map(l -> designMap.get(l.getTargetId()))
                    .filter(Objects::nonNull)
                    .distinct().toList();

            List<TraceabilityLink> iLinks = new ArrayList<>(reqToImplDirect.getOrDefault(req.getId(), Collections.emptyList()));
            for (TraceabilityDesignItem d : linkedDesigns) {
                iLinks.addAll(designToImplLinks.getOrDefault(d.getId(), Collections.emptyList()));
            }
            List<TraceabilityImplItem> linkedImpls = iLinks.stream()
                    .map(l -> implMap.get(l.getTargetId()))
                    .filter(Objects::nonNull)
                    .distinct().toList();
            linkedImpls.forEach(i -> implsLinkedFromRequirement.add(i.getId()));

            List<TraceabilityLink> tLinks = new ArrayList<>();
            for (TraceabilityImplItem i : linkedImpls) {
                tLinks.addAll(implToTestLinks.getOrDefault(i.getId(), Collections.emptyList()));
            }
            List<TraceabilityTestItem> linkedTests = tLinks.stream()
                    .map(l -> testMap.get(l.getTargetId()))
                    .filter(Objects::nonNull)
                    .distinct().toList();
            linkedTests.forEach(t -> testsLinkedFromRequirement.add(t.getId()));

            boolean missDesign = linkedDesigns.isEmpty();
            boolean missImpl = linkedImpls.isEmpty();
            boolean missTest = linkedTests.isEmpty();

            if (missDesign) missingDesignCount++;
            if (missImpl) {
                missingImplCount++;
                reqsWithoutImpl.add((req.getReqCode() != null ? req.getReqCode() : "REQ-" + req.getId())
                        + ": " + (req.getTitle() != null ? req.getTitle() : req.getRequirementText()));
            }
            if (missTest) missingTestCount++;

            List<TraceabilityLink> chainLinks = new ArrayList<>();
            chainLinks.addAll(dLinks);
            chainLinks.addAll(iLinks);
            chainLinks.addAll(tLinks);
            boolean hasUnverified = chainLinks.stream().anyMatch(l -> !Boolean.TRUE.equals(l.getIsVerified()));

            String completionStatus;
            String coverageStatus;
            if (!missDesign && !missImpl && !missTest) {
                fullyTraced++;
                if (!hasUnverified) {
                    verifiedTraced++;
                    completionStatus = "FULLY_TRACED_VERIFIED";
                    coverageStatus = "COMPLETE";
                } else {
                    completionStatus = "FULLY_TRACED_UNVERIFIED";
                    coverageStatus = "UNVERIFIED_LINKS";
                }
            } else if (!missImpl) {
                completionStatus = "IMPLEMENTED_UNTESTED";
                coverageStatus = "PARTIAL_MISSING_TEST";
            } else if (!missDesign) {
                completionStatus = "DESIGNED_ONLY";
                coverageStatus = "PARTIAL_MISSING_IMPL";
            } else {
                completionStatus = "NOT_DESIGNED";
                coverageStatus = "UNCOVERED";
            }

            TraceabilityMatrixRowDto row = new TraceabilityMatrixRowDto();
            String safeReqText = req.getRequirementText() != null ? req.getRequirementText() : "";
            row.setRequirementId(req.getId());
            row.setReqCode(req.getReqCode() != null ? req.getReqCode() : "REQ-" + req.getId());
            row.setRequirementTitle(req.getTitle() != null ? req.getTitle()
                    : (safeReqText.length() > 70 ? safeReqText.substring(0, 70) + "..." : safeReqText));
            row.setRequirementText(safeReqText);
            row.setDesignReferences(linkedDesigns.stream().map(d -> d.getDesignCode() + ": " + d.getTitle()).toList());
            row.setImplementationReferences(linkedImpls.stream().map(i -> i.getImplCode() + ": " + i.getFileOrClassRef()).toList());
            row.setTestReferences(linkedTests.stream().map(t -> t.getTestCode() + ": " + t.getTitle() + " [" + t.getExecutionStatus() + "]").toList());
            row.setCompletionStatus(completionStatus);
            row.setCoverageStatus(coverageStatus);
            row.setMissingDesign(missDesign);
            row.setMissingImplementation(missImpl);
            row.setMissingTest(missTest);
            row.setHasUnverifiedLinks(hasUnverified);
            matrix.add(row);
        }

        List<String> orphanDesigns = designs.stream()
                .filter(d -> !designsLinkedFromReq.contains(d.getId())
                        || designToImplLinks.getOrDefault(d.getId(), Collections.emptyList()).isEmpty())
                .map(d -> d.getDesignCode() + ": " + d.getTitle()
                        + (d.getReferencePath() != null ? " (" + d.getReferencePath() + ")" : ""))
                .toList();

        List<String> untestedImpls = impls.stream()
                .filter(i -> !implsWithTests.contains(i.getId()))
                .map(i -> i.getImplCode() + ": " + i.getTitle() + " (" + i.getFileOrClassRef() + ")")
                .toList();

        List<String> unmappedTests = tests.stream()
                .filter(t -> !testsMappedToImpl.contains(t.getId()) || !testsLinkedFromRequirement.contains(t.getId()))
                .map(t -> t.getTestCode() + ": " + t.getTitle() + " (" + t.getTestReference() + ")")
                .toList();

        int unverifiedLinks = (int) links.stream().filter(l -> !Boolean.TRUE.equals(l.getIsVerified())).count();
        int totalReqs = requirements.size();
        double coveragePct = totalReqs > 0 ? Math.round(((double) fullyTraced / totalReqs) * 1000.0) / 10.0 : 0.0;
        double verifiedCoveragePct = totalReqs > 0 ? Math.round(((double) verifiedTraced / totalReqs) * 1000.0) / 10.0 : 0.0;

        TraceabilitySummaryResponse resp = new TraceabilitySummaryResponse();
        resp.setProjectId(projectId);
        resp.setProjectTitle(project.getTitle());
        resp.setTotalRequirementsCount(totalReqs);
        resp.setFullyTracedRequirementsCount(fullyTraced);
        resp.setVerifiedTracedRequirementsCount(verifiedTraced);
        resp.setMissingDesignLinksCount(missingDesignCount);
        resp.setMissingImplLinksCount(missingImplCount);
        resp.setMissingTestLinksCount(missingTestCount);
        resp.setUnverifiedLinksCount(unverifiedLinks);
        resp.setOverallTraceabilityCoveragePercentage(coveragePct);
        resp.setVerifiedTraceabilityCoveragePercentage(verifiedCoveragePct);
        resp.setInsufficientData(totalReqs == 0);
        resp.setMatrix(matrix);
        resp.setRequirements(requirements.stream().map(this::toRequirementDto).toList());
        resp.setDesignItems(designs.stream().map(this::toDesignDto).toList());
        resp.setImplItems(impls.stream().map(this::toImplDto).toList());
        resp.setTestItems(tests.stream().map(this::toTestDto).toList());
        resp.setLinks(links.stream().map(l -> toLinkDto(l, labelMap)).toList());
        resp.setRequirementsWithoutImplementation(reqsWithoutImpl);
        resp.setOrphanDesignComponents(orphanDesigns);
        resp.setUntestedImplementationComponents(untestedImpls);
        resp.setUnmappedTestCases(unmappedTests);
        return resp;
    }

    private static final Set<String> PLACEHOLDER_REFS = Set.of("n/a", "na", "none", "todo", "tbd", "nil", "null", "placeholder", "test");

    private String validateMeaningfulText(String value, String label) {
        if (value == null || value.isBlank() || value.trim().length() < 3) {
            throw new BadRequestException(label + " must be at least 3 non-whitespace characters.");
        }
        return value.trim();
    }

    private String validateArtifactReference(String ref, String label) {
        if (ref == null || ref.isBlank()) {
            throw new BadRequestException(label + " is required.");
        }
        String trimmed = ref.trim();
        if (trimmed.length() < 3 || PLACEHOLDER_REFS.contains(trimmed.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException(label + " must be a real file, class, or test reference (placeholders like '" + trimmed + "' are rejected).");
        }
        return trimmed;
    }

    // ─── Validation & Mapping Helpers ─────────────────────────────────────────

    private void validateLinkPairAndOwnership(String srcType, Long srcId, String tgtType, Long tgtId,
                                              Long projectId, Long profileId, User user) {
        boolean validPair = ("REQUIREMENT".equals(srcType) && ("DESIGN".equals(tgtType) || "IMPLEMENTATION".equals(tgtType)))
                || ("DESIGN".equals(srcType) && "IMPLEMENTATION".equals(tgtType))
                || ("IMPLEMENTATION".equals(srcType) && "TEST".equals(tgtType));
        if (!validPair) {
            throw new BadRequestException("Unsupported traceability link pair: " + srcType + " -> " + tgtType);
        }
        assertArtifactExistsAndOwned(srcType, srcId, projectId, profileId, user);
        assertArtifactExistsAndOwned(tgtType, tgtId, projectId, profileId, user);
    }

    private void assertArtifactExistsAndOwned(String type, Long id, Long projectId, Long profileId, User user) {
        switch (type) {
            case "REQUIREMENT" -> {
                ProjectRequirement r = requirementRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Requirement not found: " + id));
                if (!r.getProject().getId().equals(projectId)
                        || (r.getStudentProfile() != null && !r.getStudentProfile().getId().equals(profileId) && user.getRole() != Role.ADMIN)) {
                    throw new AccessDeniedException("Requirement does not belong to this project/student.");
                }
            }
            case "DESIGN" -> {
                TraceabilityDesignItem d = designRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Design item not found: " + id));
                if (!d.getProject().getId().equals(projectId) || (!d.getStudentProfile().getId().equals(profileId) && user.getRole() != Role.ADMIN)) {
                    throw new AccessDeniedException("Design item does not belong to this project/student.");
                }
            }
            case "IMPLEMENTATION" -> {
                TraceabilityImplItem i = implRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Implementation item not found: " + id));
                if (!i.getProject().getId().equals(projectId) || (!i.getStudentProfile().getId().equals(profileId) && user.getRole() != Role.ADMIN)) {
                    throw new AccessDeniedException("Implementation item does not belong to this project/student.");
                }
            }
            case "TEST" -> {
                TraceabilityTestItem t = testRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Test item not found: " + id));
                if (!t.getProject().getId().equals(projectId) || (!t.getStudentProfile().getId().equals(profileId) && user.getRole() != Role.ADMIN)) {
                    throw new AccessDeniedException("Test item does not belong to this project/student.");
                }
            }
            default -> throw new BadRequestException("Invalid artifact type: " + type);
        }
    }

    private void enforceOwnership(Project project, StudentProfile ownerProfile, User user) {
        if (user.getRole() == Role.ADMIN) return;
        StudentProfile caller = executionService.resolveStudentProfile(user);
        executionService.getAuthorizedProject(project.getId(), caller, user);
        if (!ownerProfile.getId().equals(caller.getId())) {
            throw new AccessDeniedException("Access denied: Artifact belongs to another student.");
        }
    }

    private Map<String, String> buildLabelMap(Long projectId, Long profileId) {
        return buildLabelMapFromLists(
                requirementRepository.findEffectiveRequirements(projectId, profileId),
                designRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profileId),
                implRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profileId),
                testRepository.findByProjectIdAndStudentProfileIdOrderByIdAsc(projectId, profileId));
    }

    private Map<String, String> buildLabelMapFromLists(List<ProjectRequirement> reqs,
                                                       List<TraceabilityDesignItem> designs,
                                                       List<TraceabilityImplItem> impls,
                                                       List<TraceabilityTestItem> tests) {
        Map<String, String> map = new HashMap<>();
        reqs.forEach(r -> map.put("REQUIREMENT:" + r.getId(),
                (r.getReqCode() != null ? r.getReqCode() : "REQ-" + r.getId()) + " " + (r.getTitle() != null ? r.getTitle() : "")));
        designs.forEach(d -> map.put("DESIGN:" + d.getId(), d.getDesignCode() + " " + d.getTitle()));
        impls.forEach(i -> map.put("IMPLEMENTATION:" + i.getId(), i.getImplCode() + " " + i.getTitle()));
        tests.forEach(t -> map.put("TEST:" + t.getId(), t.getTestCode() + " " + t.getTitle()));
        return map;
    }

    private ProjectRequirementDto toRequirementDto(ProjectRequirement r) {
        ProjectRequirementDto dto = new ProjectRequirementDto();
        dto.setId(r.getId());
        dto.setProjectId(r.getProject().getId());
        dto.setReqCode(r.getReqCode() != null ? r.getReqCode() : "REQ-" + r.getId());
        String safeReqText = r.getRequirementText() != null ? r.getRequirementText() : "";
        dto.setTitle(r.getTitle() != null ? r.getTitle()
                : (safeReqText.length() > 70 ? safeReqText.substring(0, 70) + "..." : safeReqText));
        dto.setRequirementText(safeReqText);
        dto.setCategory(r.getCategory());
        dto.setPriority(r.getPriority());
        dto.setComplexityLevel(r.getComplexityLevel());
        dto.setVersionNumber(r.getVersionNumber());
        dto.setStatus(r.getStatus());
        dto.setStudentCustomized(r.getStudentProfile() != null);
        dto.setUpdatedAt(r.getUpdatedAt());
        return dto;
    }

    private DesignItemDto toDesignDto(TraceabilityDesignItem d) {
        DesignItemDto dto = new DesignItemDto();
        dto.setId(d.getId());
        dto.setProjectId(d.getProject().getId());
        dto.setDesignCode(d.getDesignCode());
        dto.setTitle(d.getTitle());
        dto.setComponentType(d.getComponentType());
        dto.setReferencePath(d.getReferencePath());
        dto.setDescription(d.getDescription());
        return dto;
    }

    private ImplItemDto toImplDto(TraceabilityImplItem i) {
        ImplItemDto dto = new ImplItemDto();
        dto.setId(i.getId());
        dto.setProjectId(i.getProject().getId());
        dto.setImplCode(i.getImplCode());
        dto.setTitle(i.getTitle());
        dto.setArtifactType(i.getArtifactType());
        dto.setFileOrClassRef(i.getFileOrClassRef());
        dto.setModuleName(i.getModuleName());
        dto.setDescription(i.getDescription());
        return dto;
    }

    private TestItemDto toTestDto(TraceabilityTestItem t) {
        TestItemDto dto = new TestItemDto();
        dto.setId(t.getId());
        dto.setProjectId(t.getProject().getId());
        dto.setTestCode(t.getTestCode());
        dto.setTitle(t.getTitle());
        dto.setTestType(t.getTestType());
        dto.setTestReference(t.getTestReference());
        dto.setExecutionStatus(t.getExecutionStatus());
        dto.setLastVerifiedAt(t.getLastVerifiedAt());
        return dto;
    }

    private TraceabilityLinkDto toLinkDto(TraceabilityLink l, Map<String, String> labels) {
        TraceabilityLinkDto dto = new TraceabilityLinkDto();
        dto.setId(l.getId());
        dto.setSourceType(l.getSourceType());
        dto.setSourceId(l.getSourceId());
        dto.setSourceLabel(labels.getOrDefault(l.getSourceType() + ":" + l.getSourceId(), l.getSourceType() + " #" + l.getSourceId()));
        dto.setTargetType(l.getTargetType());
        dto.setTargetId(l.getTargetId());
        dto.setTargetLabel(labels.getOrDefault(l.getTargetType() + ":" + l.getTargetId(), l.getTargetType() + " #" + l.getTargetId()));
        dto.setIsVerified(l.getIsVerified());
        dto.setVerifiedByUsername(l.getVerifiedByUsername());
        dto.setVerifiedAt(l.getVerifiedAt());
        dto.setNotes(l.getNotes());
        return dto;
    }
}
