package com.projectguard.repository;

import com.projectguard.entity.TeamDiscussion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamDiscussionRepository extends JpaRepository<TeamDiscussion, Long> {
    List<TeamDiscussion> findByTeamIdOrderByCreatedAtDesc(Long teamId);
}

