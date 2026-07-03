package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.DLQEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DLQEntryRepository extends JpaRepository<DLQEntry, UUID> {

    List<DLQEntry> findByIsRequeued(Boolean isRequeued);

    List<DLQEntry> findByTenantId(UUID tenantId);
}
