package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.ChainStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChainStepRepository extends JpaRepository<ChainStep, UUID> {

    List<ChainStep> findByChainIdOrderByStepOrderAsc(UUID chainId);
}