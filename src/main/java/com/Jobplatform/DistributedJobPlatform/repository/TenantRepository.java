package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    List<Tenant> findByIsActive(Boolean isActive);
}
