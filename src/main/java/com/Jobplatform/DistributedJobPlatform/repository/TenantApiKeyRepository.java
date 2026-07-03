package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.TenantApiKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantApiKeyRepository extends JpaRepository<TenantApiKey, UUID> {

    Optional<TenantApiKey> findByApiKeyAndIsActive(String apiKey, Boolean isActive);

    java.util.List<TenantApiKey> findByTenantId(UUID tenantId);
}