package com.Jobplatform.DistributedJobPlatform.repository;


import com.Jobplatform.DistributedJobPlatform.entity.JobAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
/*
public interface JobAuditLogRepository extends JpaRepository<JobAuditLog, UUID> {

    List<JobAuditLog> findByJobIdOrderByCreatedAtAsc(UUID jobId);
} */


import com.Jobplatform.DistributedJobPlatform.entity.JobAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface JobAuditLogRepository extends JpaRepository<JobAuditLog, UUID> {

    List<JobAuditLog> findByJobIdOrderByCreatedAtAsc(UUID jobId);

   // long countByCreatedAtBefore(LocalDateTime cutoff);

    @Modifying
    @Transactional
    @Query("DELETE FROM JobAuditLog a WHERE a.createdAt < :cutoff")
    int deleteByCreatedAtBefore(LocalDateTime cutoff);
}