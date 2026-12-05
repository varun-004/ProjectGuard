package com.projectguard.service;

import com.projectguard.dto.admin.AdminStatsResponse;
import com.projectguard.entity.enums.MlOutcomeStatus;
import com.projectguard.entity.enums.MlValidationStatus;
import com.projectguard.entity.enums.Role;
import com.projectguard.repository.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AdminService — aggregates platform-wide statistics for the admin dashboard.
 */
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProjectRepository projectRepository;
    private final EngineeringBranchRepository branchRepository;
    private final ProjectDomainRepository domainRepository;
    private final SkillRepository skillRepository;
    private final TechnologyRepository technologyRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final MlDatasetRepository mlDatasetRepository;
    // Phase 16–19 repos
    private final ProjectTeamRepository projectTeamRepository;
    private final LearningPathRepository learningPathRepository;
    private final ProjectQualityAuditRepository qualityAuditRepository;
    private final ProjectDefensePrepRepository defensePrepRepository;
    private final DeploymentReadinessCheckRepository deploymentReadinessCheckRepository;
    private final PlatformAuditLogRepository platformAuditLogRepository;
    private final DatabaseBackupRecordRepository databaseBackupRecordRepository;

    public AdminService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            ProjectRepository projectRepository,
            EngineeringBranchRepository branchRepository,
            ProjectDomainRepository domainRepository,
            SkillRepository skillRepository,
            TechnologyRepository technologyRepository,
            AssessmentAttemptRepository assessmentAttemptRepository,
            AssessmentResultRepository assessmentResultRepository,
            MlDatasetRepository mlDatasetRepository,
            ProjectTeamRepository projectTeamRepository,
            LearningPathRepository learningPathRepository,
            ProjectQualityAuditRepository qualityAuditRepository,
            ProjectDefensePrepRepository defensePrepRepository,
            DeploymentReadinessCheckRepository deploymentReadinessCheckRepository,
            PlatformAuditLogRepository platformAuditLogRepository,
            DatabaseBackupRecordRepository databaseBackupRecordRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.projectRepository = projectRepository;
        this.branchRepository = branchRepository;
        this.domainRepository = domainRepository;
        this.skillRepository = skillRepository;
        this.technologyRepository = technologyRepository;
        this.assessmentAttemptRepository = assessmentAttemptRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.mlDatasetRepository = mlDatasetRepository;
        this.projectTeamRepository = projectTeamRepository;
        this.learningPathRepository = learningPathRepository;
        this.qualityAuditRepository = qualityAuditRepository;
        this.defensePrepRepository = defensePrepRepository;
        this.deploymentReadinessCheckRepository = deploymentReadinessCheckRepository;
        this.platformAuditLogRepository = platformAuditLogRepository;
        this.databaseBackupRecordRepository = databaseBackupRecordRepository;
    }

    /**
     * Returns aggregate platform statistics.
     */
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        AdminStatsResponse stats = new AdminStatsResponse();

        // User counts
        long totalUsers = userRepository.count();
        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long totalAdmins = userRepository.countByRole(Role.ADMIN);
        stats.setTotalUsers(totalUsers);
        stats.setTotalStudents(totalStudents);
        stats.setTotalAdmins(totalAdmins);

        // Project counts
        long totalProjects = projectRepository.count();
        long catalogProjects = projectRepository.countByIsCatalogTrue();
        long approvedProjects = projectRepository.countByIsCatalogTrueAndQualityApprovedTrue();
        long aiGeneratedProjects = projectRepository.countByStudentProfileIdIsNotNull();
        stats.setTotalProjects(totalProjects);
        stats.setCatalogProjects(catalogProjects);
        stats.setApprovedProjects(approvedProjects);
        stats.setAiGeneratedProjects(aiGeneratedProjects);

        // Reference data counts
        stats.setTotalBranches(branchRepository.count());
        stats.setTotalDomains(domainRepository.count());
        stats.setTotalSkills(skillRepository.count());
        stats.setTotalTechnologies(technologyRepository.count());

        // Assessment counts
        stats.setTotalAssessmentAttempts(assessmentAttemptRepository.count());
        stats.setTotalAssessmentResults(assessmentResultRepository.count());

        // ML Dataset counts
        if (mlDatasetRepository != null) {
            stats.setTotalMlDatasetRecords(mlDatasetRepository.count());
            stats.setPendingOutcomeRecords(mlDatasetRepository.countByOutcomeStatus(MlOutcomeStatus.PENDING_OUTCOME));
            stats.setTrainingReadyRecords(mlDatasetRepository.countByValidationStatus(MlValidationStatus.VALIDATED));
        }

        // Phase 16–19 counts
        stats.setTotalTeams(projectTeamRepository.count());
        stats.setTotalLearningPaths(learningPathRepository.count());
        stats.setTotalQualityAudits(qualityAuditRepository.count());
        stats.setTotalDefensePreps(defensePrepRepository.count());
        stats.setTotalDeploymentChecks(deploymentReadinessCheckRepository.count());
        // Count checks with status PASS
        long passedChecks = deploymentReadinessCheckRepository.findAllByOrderByCategoryAscIdAsc()
                .stream().filter(c -> "PASS".equals(c.getStatus())).count();
        stats.setPassedDeploymentChecks(passedChecks);
        stats.setTotalAuditLogs(platformAuditLogRepository.count());
        stats.setTotalBackupRecords(databaseBackupRecordRepository.count());

        return stats;
    }
}
