package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.JobResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JobResultRepository extends JpaRepository<JobResult, UUID> {

    Optional<JobResult> findByJobId(UUID jobId);
}