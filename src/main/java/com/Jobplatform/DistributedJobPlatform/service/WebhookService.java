package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.WebhookDelivery;
import com.Jobplatform.DistributedJobPlatform.repository.WebhookDeliveryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;

@Service
@Slf4j
public class WebhookService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;
    private final RestTemplate restTemplate;

    public WebhookService(WebhookDeliveryRepository webhookDeliveryRepository,
                          RestTemplate restTemplate) {
        this.webhookDeliveryRepository = webhookDeliveryRepository;
        this.restTemplate = restTemplate;
    }

    /**
     * Called by JobWorker after a job reaches a final state (SUCCESS or DEAD),
     * if the job has a callbackUrl set. Fires the webhook and records the
     * outcome regardless of success or failure.
     */
    public void deliverWebhook(Job job, String status, String resultDataJson) {
        if (job.getCallbackUrl() == null || job.getCallbackUrl().isBlank()) {
            return;
        }

        String payload = buildPayload(job, status, resultDataJson);

        WebhookDelivery delivery = WebhookDelivery.builder()
                .jobId(job.getId())
                .callbackUrl(job.getCallbackUrl())
                .payloadSent(payload)
                .isDelivered(false)
                .attemptCount(0)
                .build();

        attemptDelivery(delivery);
    }

    /**
     * Performs the actual HTTP call and updates the delivery record.
     * Called both for the first attempt (from deliverWebhook) and
     * for subsequent retries (from WebhookRetryService).
     */
    public void attemptDelivery(WebhookDelivery delivery) {
        delivery.setAttemptCount(delivery.getAttemptCount() + 1);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> request = new HttpEntity<>(delivery.getPayloadSent(), headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    delivery.getCallbackUrl(), request, String.class);

            delivery.setHttpStatusCode(response.getStatusCode().value());

            if (response.getStatusCode().is2xxSuccessful()) {
                delivery.setIsDelivered(true);
                delivery.setDeliveredAt(LocalDateTime.now());
                log.info("Webhook delivered for job [{}] to [{}] - status {}",
                        delivery.getJobId(), delivery.getCallbackUrl(), response.getStatusCode());
            } else {
                scheduleRetryOrGiveUp(delivery, "Non-2xx response: " + response.getStatusCode());
            }

        } catch (Exception e) {
            delivery.setHttpStatusCode(null);
            scheduleRetryOrGiveUp(delivery, e.getMessage());
        }

        webhookDeliveryRepository.save(delivery);
    }

    private void scheduleRetryOrGiveUp(WebhookDelivery delivery, String error) {
        delivery.setLastError(error);

        if (delivery.getAttemptCount() >= delivery.getMaxAttempts()) {
            log.warn("Webhook for job [{}] failed permanently after {} attempts: {}",
                    delivery.getJobId(), delivery.getAttemptCount(), error);
            return;
        }

        long backoffSeconds = (long) Math.pow(2, delivery.getAttemptCount());
        delivery.setNextRetryAt(LocalDateTime.now().plusSeconds(backoffSeconds));

        log.warn("Webhook for job [{}] failed (attempt {}/{}): {}. Retrying in {}s",
                delivery.getJobId(), delivery.getAttemptCount(), delivery.getMaxAttempts(),
                error, backoffSeconds);
    }

    private String buildPayload(Job job, String status, String resultDataJson) {
        return String.format(
                "{\"jobId\":\"%s\",\"status\":\"%s\",\"result\":%s,\"timestamp\":\"%s\"}",
                job.getId(), status,
                resultDataJson != null ? resultDataJson : "null",
                LocalDateTime.now()
        );
    }
}