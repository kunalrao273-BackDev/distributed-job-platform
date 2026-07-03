package com.Jobplatform.DistributedJobPlatform.scheduler;

import com.Jobplatform.DistributedJobPlatform.service.WebhookRetryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class WebhookRetryScheduler {

    private final WebhookRetryService webhookRetryService;

    public WebhookRetryScheduler(WebhookRetryService webhookRetryService) {
        this.webhookRetryService = webhookRetryService;
    }

    /**
     * Every 15 seconds: check for failed webhook deliveries whose
     * backoff window has passed, and retry them.
     */
    @Scheduled(fixedRate = 15000)
    public void retryFailedWebhooks() {
        webhookRetryService.retryDueWebhooks();
    }
}