package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.JobChain;
import com.Jobplatform.DistributedJobPlatform.enums.ChainStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JobChainRepository extends JpaRepository<JobChain, UUID> {

    List<JobChain> findByTenantId(UUID tenantId);

    List<JobChain> findByStatus(ChainStatus status);
}