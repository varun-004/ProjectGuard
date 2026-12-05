package com.projectguard.repository;

import com.projectguard.entity.ProjectTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectTeamRepository extends JpaRepository<ProjectTeam, Long> {

    Optional<ProjectTeam> findByInviteCode(String inviteCode);

    List<ProjectTeam> findByProjectId(Long projectId);

    @Query("SELECT DISTINCT t FROM ProjectTeam t JOIN t.members m WHERE m.user.id = :userId AND m.invitationStatus <> com.projectguard.entity.enums.TeamInviteStatus.REMOVED ORDER BY t.updatedAt DESC")
    List<ProjectTeam> findTeamsForUser(@Param("userId") Long userId);
}

