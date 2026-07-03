package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.WebhookDelivery;
import com.Jobplatform.DistributedJobPlatform.repository.WebhookDeliveryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class WebhookRetryService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;
    private final WebhookService webhookService;

    public WebhookRetryService(WebhookDeliveryRepository webhookDeliveryRepository,
                               WebhookService webhookService) {
        this.webhookDeliveryRepository = webhookDeliveryRepository;
        this.webhookService = webhookService;
    }

    /**
     * Finds all undelivered webhooks whose backoff window has passed,
     * and retries each one. Called by WebhookRetryScheduler on a fixed
     * interval (e.g. every 15 seconds).
     */
    public void retryDueWebhooks() {
        List<WebhookDelivery> dueForRetry = webhookDeliveryRepository
                .findByIsDeliveredAndNextRetryAtLessThanEqual(false, LocalDateTime.now());

        if (dueForRetry.isEmpty()) {
            return;
        }

        log.info("Found {} webhook(s) due for retry", dueForRetry.size());

        for (WebhookDelivery delivery : dueForRetry) {
            // skip ones that have already exhausted their attempts -
            // they'll have nextRetryAt left stale, but attemptCount check
            // in attemptDelivery's scheduleRetryOrGiveUp prevents infinite retry
            if (delivery.getAttemptCount() >= delivery.getMaxAttempts()) {
                continue;
            }
            webhookService.attemptDelivery(delivery);
        }
    }
}