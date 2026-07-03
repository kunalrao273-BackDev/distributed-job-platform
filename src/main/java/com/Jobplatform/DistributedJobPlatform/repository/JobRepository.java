package com.Jobplatform.DistributedJobPlatform.repository;


import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    Optional<Job> findByIdempotencyKey(String idempotencyKey);

    List<Job> findByStatus(JobStatus status);

    List<Job> findByTenantIdAndStatus(UUID tenantId, JobStatus status);

    List<Job> findByChainId(UUID chainId);

    List<Job> findByWorkerId(String workerId);

    // jobs scheduled to run, whose time has come, still PENDING
    List<Job> findByStatusAndScheduledAtLessThanEqual(JobStatus status, LocalDateTime now);

    // jobs waiting for retry whose backoff window has passed
    List<Job> findByStatusAndNextRetryAtLessThanEqual(JobStatus status, LocalDateTime now);

    List<Job> findAllByOrderByCreatedAtDesc();

    List<Job> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    long countByStatus(JobStatus status);

    long countByTenantIdAndStatus(UUID tenantId, JobStatus status);
}
