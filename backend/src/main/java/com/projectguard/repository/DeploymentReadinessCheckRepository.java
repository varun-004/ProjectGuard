package com.projectguard.repository;

import com.projectguard.entity.DeploymentReadinessCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeploymentReadinessCheckRepository extends JpaRepository<DeploymentReadinessCheck, Long> {
    Optional<DeploymentReadinessCheck> findByCheckKey(String checkKey);
    List<DeploymentReadinessCheck> findAllByOrderByCategoryAscIdAsc();
}

