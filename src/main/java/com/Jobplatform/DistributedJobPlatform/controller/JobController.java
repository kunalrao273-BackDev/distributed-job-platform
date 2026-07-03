package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.dto.JobResponse;
import com.Jobplatform.DistributedJobPlatform.dto.JobSubmitRequest;
import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.JobAuditLog;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.Jobplatform.DistributedJobPlatform.service.JobService;
import com.Jobplatform.DistributedJobPlatform.service.RateLimitService;
import com.Jobplatform.DistributedJobPlatform.service.TenantService;
import com.Jobplatform.DistributedJobPlatform.security.TenantContext;
import com.Jobplatform.DistributedJobPlatform.security.TenantContextHolder;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.Jobplatform.DistributedJobPlatform.dto.JobResultDTO;
import com.Jobplatform.DistributedJobPlatform.service.JobResultService;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
@Slf4j
public class JobController {

    private final JobService jobService;
    private final RateLimitService rateLimitService;
    private final TenantService tenantService;
    private final JobResultService jobResultService;
    private final JobRepository jobRepository;


    public JobController(JobService jobService,
                         RateLimitService rateLimitService,
                         TenantService tenantService,
                         JobResultService jobResultService,
                         JobRepository jobRepository
                         ) {
        this.jobService = jobService;
        this.rateLimitService = rateLimitService;
        this.tenantService = tenantService;
        this.jobResultService = jobResultService;
        this.jobRepository = jobRepository;
    }

    @PostMapping
    public ResponseEntity<?> submitJob(@Valid @RequestBody JobSubmitRequest request) {

        UUID tenantId = TenantContextHolder.getTenantId();

        if (tenantId != null) {
            TenantContext context = tenantService.buildContext(tenantId);
            if (context != null) {
                boolean allowed = rateLimitService.tryConsume(tenantId, context.getRateLimitPerMinute());
                if (!allowed) {
                    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                            .body("Rate limit exceeded. Try again next minute.");
                }
            }
        }

        Job job = Job.builder()
                .type(request.getType())
                .payload(request.getPayload())
                .priority(request.getPriority())
                .scheduledAt(request.getScheduledAt())
                .maxRetries(request.getMaxRetries() != null ? request.getMaxRetries() : 3)
                .ttlSeconds(request.getTtlSeconds())
                .idempotencyKey(request.getIdempotencyKey())
                .callbackUrl(request.getCallbackUrl())
                .build();

        Job submitted = jobService.submitJob(job);
        return ResponseEntity.status(HttpStatus.CREATED).body(JobResponse.fromEntity(submitted));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<?> getJob(@PathVariable UUID jobId) {
        return jobService.getJob(jobId)
                .map(job -> ResponseEntity.ok(JobResponse.fromEntity(job)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{jobId}/audit")
    public ResponseEntity<List<JobAuditLog>> getAuditTrail(@PathVariable UUID jobId) {
        return ResponseEntity.ok(jobService.getAuditTrail(jobId));
    }

    @PostMapping("/{jobId}/cancel")
    public ResponseEntity<?> cancelJob(@PathVariable UUID jobId) {
        try {
            Job cancelled = jobService.cancelJob(jobId);
            return ResponseEntity.ok(JobResponse.fromEntity(cancelled));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }
    @GetMapping("/{jobId}/result")
    public ResponseEntity<?> getJobResult(@PathVariable UUID jobId) {
        return jobResultService.getResult(jobId)
                .map(result -> ResponseEntity.ok(JobResultDTO.fromEntity(result)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> getAllJobs() {
        UUID tenantId = TenantContextHolder.getTenantId();

        List<Job> jobs = tenantId != null
                ? jobRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                : jobRepository.findAllByOrderByCreatedAtDesc();

        List<JobResponse> response = jobs.stream()
                .map(JobResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(response);
    }
}