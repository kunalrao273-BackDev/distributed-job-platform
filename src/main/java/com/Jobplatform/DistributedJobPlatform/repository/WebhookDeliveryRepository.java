package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, UUID> {

    List<WebhookDelivery> findByJobId(UUID jobId);

    // failed deliveries still eligible for retry
    List<WebhookDelivery> findByIsDeliveredAndNextRetryAtLessThanEqual(
            Boolean isDelivered, LocalDateTime now);
}