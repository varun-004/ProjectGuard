package com.projectguard.repository;

import com.projectguard.entity.TeamMember;
import com.projectguard.entity.enums.TeamInviteStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    List<TeamMember> findByTeamIdOrderByCreatedAtAsc(Long teamId);

    Optional<TeamMember> findByTeamIdAndUserId(Long teamId, Long userId);

    boolean existsByTeamProjectIdAndUserIdAndInvitationStatus(Long projectId, Long userId, TeamInviteStatus status);

    List<TeamMember> findByUserIdAndInvitationStatus(Long userId, TeamInviteStatus status);
}

