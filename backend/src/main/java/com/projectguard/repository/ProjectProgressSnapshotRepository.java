package com.projectguard.repository;

import com.projectguard.entity.ProjectProgressSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectProgressSnapshotRepository extends JpaRepository<ProjectProgressSnapshot, Long> {

    List<ProjectProgressSnapshot> findByProjectIdOrderBySnapshotDateAsc(Long projectId);

    List<ProjectProgressSnapshot> findByProjectIdAndStudentProfileIdOrderBySnapshotDateAsc(Long projectId, Long studentProfileId);

    Optional<ProjectProgressSnapshot> findByProjectIdAndSnapshotDate(Long projectId, LocalDate snapshotDate);

    Optional<ProjectProgressSnapshot> findByProjectIdAndStudentProfileIdAndSnapshotDate(Long projectId, Long studentProfileId, LocalDate snapshotDate);

    Optional<ProjectProgressSnapshot> findFirstByProjectIdOrderBySnapshotDateDesc(Long projectId);

    Optional<ProjectProgressSnapshot> findFirstByProjectIdAndStudentProfileIdOrderBySnapshotDateDesc(Long projectId, Long studentProfileId);
}

