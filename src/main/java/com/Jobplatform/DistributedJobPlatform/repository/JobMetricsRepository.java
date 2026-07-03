package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.JobMetrics;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobMetricsRepository extends JpaRepository<JobMetrics, UUID> {

    Optional<JobMetrics> findByJobTypeAndTenantIdAndBucketStartAndBucketType(
            String jobType, UUID tenantId, LocalDateTime bucketStart, String bucketType);

    List<JobMetrics> findByBucketTypeAndBucketStartBetween(
            String bucketType, LocalDateTime start, LocalDateTime end);

    List<JobMetrics> findByTenantIdAndBucketTypeAndBucketStartBetween(
            UUID tenantId, String bucketType, LocalDateTime start, LocalDateTime end);
}