package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.entity.WebhookDelivery;
import com.Jobplatform.DistributedJobPlatform.repository.WebhookDeliveryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final WebhookDeliveryRepository webhookDeliveryRepository;

    public WebhookController(WebhookDeliveryRepository webhookDeliveryRepository) {
        this.webhookDeliveryRepository = webhookDeliveryRepository;
    }

    @GetMapping("/job/{jobId}")
    public ResponseEntity<List<WebhookDelivery>> getDeliveriesForJob(@PathVariable UUID jobId) {
        return ResponseEntity.ok(webhookDeliveryRepository.findByJobId(jobId));
    }
}