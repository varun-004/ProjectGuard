package com.projectguard.repository;

import com.projectguard.entity.TeamActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamActivityLogRepository extends JpaRepository<TeamActivityLog, Long> {
    List<TeamActivityLog> findTop50ByTeamIdOrderByCreatedAtDesc(Long teamId);
}

