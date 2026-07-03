package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.JobAuditLog;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.JobAuditLogRepository;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.Jobplatform.DistributedJobPlatform.security.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.Jobplatform.DistributedJobPlatform.dto.JobResultDTO;
import com.Jobplatform.DistributedJobPlatform.service.JobResultService;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class JobService {

    private final JobRepository jobRepository;
    private final JobAuditLogRepository auditLogRepository;
    private final QueueService queueService;
    private final IdempotencyService idempotencyService;
    private final JobResultService jobResultService;


    public JobService(JobRepository jobRepository,
                      JobAuditLogRepository auditLogRepository,
                      QueueService queueService,
                      IdempotencyService idempotencyService,
    JobResultService jobResultService) {
        this.jobRepository = jobRepository;
        this.auditLogRepository = auditLogRepository;
        this.queueService = queueService;
        this.idempotencyService = idempotencyService;
        this.jobResultService=jobResultService;
    }

    /**
     * Submits a new job. Handles idempotency check, persists the job,
     * writes the first audit log entry, and either queues it immediately
     * or leaves it PENDING if scheduled for the future.
     */

    /*
    public Job submitJob(Job job) {

        // Idempotency check - reject duplicate submissions with same key
        if (job.getIdempotencyKey() != null && !job.getIdempotencyKey().isBlank()) {
            Optional<Job> existing = jobRepository.findByIdempotencyKey(job.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Duplicate submission rejected for idempotency key [{}], returning existing job [{}]",
                        job.getIdempotencyKey(), existing.get().getId());
                return existing.get();
            }
        }

        // Attach tenant from request context
        job.setTenantId(TenantContextHolder.getTenantId());
        job.setStatus(JobStatus.PENDING);

        Job savedJob = jobRepository.save(job);
        writeAuditLog(savedJob.getId(), null, JobStatus.PENDING, "Job created and submitted");

        // If not scheduled for later, queue it immediately
        if (savedJob.getScheduledAt() == null || savedJob.getScheduledAt().isBefore(LocalDateTime.now())) {
            queueJob(savedJob);
        } else {
            log.info("Job [{}] scheduled for future execution at [{}]",
                    savedJob.getId(), savedJob.getScheduledAt());
        }

        return savedJob;
    }   */

    /**
     * Moves a job from PENDING to QUEUED and publishes it to RabbitMQ.
     * Called either immediately on submission, or later by DelayedJobScheduler.
     */

    /**
     * Submits a new job. Checks Redis-backed idempotency claim first (fast path),
     * falls back to the database unique constraint as the permanent guarantee,
     * persists the job, writes the first audit log entry, and either queues it
     * immediately or leaves it PENDING if scheduled for the future.
     */
    public Job submitJob(Job job) {

        String idempotencyKey = job.getIdempotencyKey();
        boolean hasIdempotencyKey = idempotencyKey != null && !idempotencyKey.isBlank();

        // Fast path: try to claim the key in Redis first
        if (hasIdempotencyKey) {
            boolean claimed = idempotencyService.tryClaim(idempotencyKey);
            if (!claimed) {
                // Someone already claimed this key very recently - check DB for the actual job
                Optional<Job> existing = jobRepository.findByIdempotencyKey(idempotencyKey);
                if (existing.isPresent()) {
                    log.info("Duplicate submission rejected for idempotency key [{}], returning existing job [{}]",
                            idempotencyKey, existing.get().getId());
                    return existing.get();
                }
                // Edge case: claimed in Redis but DB row not yet visible (race during creation) -
                // treat as duplicate and reject rather than risk a double-create
                throw new IllegalStateException("Duplicate job submission in progress for idempotency key: " + idempotencyKey);
            }
        }

        try {
            // Permanent safety net: DB-level check in case Redis TTL expired between
            // submissions, or Redis was unavailable when an earlier identical request came in
            if (hasIdempotencyKey) {
                Optional<Job> existing = jobRepository.findByIdempotencyKey(idempotencyKey);
                if (existing.isPresent()) {
                    log.info("Duplicate submission rejected at DB level for idempotency key [{}], returning existing job [{}]",
                            idempotencyKey, existing.get().getId());
                    return existing.get();
                }
            }

            job.setTenantId(TenantContextHolder.getTenantId());
            job.setStatus(JobStatus.PENDING);

            Job savedJob = jobRepository.save(job);
            writeAuditLog(savedJob.getId(), null, JobStatus.PENDING, "Job created and submitted");

            if (savedJob.getScheduledAt() == null || savedJob.getScheduledAt().isBefore(LocalDateTime.now())) {
                queueJob(savedJob);
            } else {
                log.info("Job [{}] scheduled for future execution at [{}]",
                        savedJob.getId(), savedJob.getScheduledAt());
            }

            return savedJob;

        } catch (Exception e) {
            // Something went wrong after claiming the key - release it so a
            // corrected resubmission with the same key isn't wrongly blocked
            if (hasIdempotencyKey) {
                idempotencyService.release(idempotencyKey);
            }
            throw e;
        }
    }

    public void queueJob(Job job) {
        updateStatus(job.getId(), JobStatus.QUEUED, "Job published to queue");
        queueService.publishJob(job);
    }

    public Optional<Job> getJob(UUID jobId) {
        return jobRepository.findById(jobId);
    }

    public List<JobAuditLog> getAuditTrail(UUID jobId) {
        return auditLogRepository.findByJobIdOrderByCreatedAtAsc(jobId);
    }

    public Job cancelJob(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        if (job.getStatus() == JobStatus.SUCCESS || job.getStatus() == JobStatus.DEAD) {
            throw new IllegalStateException("Cannot cancel a job that is already " + job.getStatus());
        }

        updateStatus(jobId, JobStatus.CANCELLED, "Job cancelled by user");
        return jobRepository.findById(jobId).orElseThrow();
    }

    /**
     * Updates a job's status and writes a corresponding audit log entry.
     * This is the single place status transitions happen, so every
     * change is guaranteed to be logged.
     */
    public void updateStatus(UUID jobId, JobStatus newStatus, String message) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        JobStatus previousStatus = job.getStatus();
        job.setStatus(newStatus);

        if (newStatus == JobStatus.RUNNING) {
            job.setStartedAt(LocalDateTime.now());
        }
        if (newStatus == JobStatus.SUCCESS || newStatus == JobStatus.DEAD
                || newStatus == JobStatus.CANCELLED || newStatus == JobStatus.EXPIRED) {
            job.setCompletedAt(LocalDateTime.now());
        }

        jobRepository.save(job);
        writeAuditLog(jobId, previousStatus, newStatus, message);
    }

    private void writeAuditLog(UUID jobId, JobStatus previousStatus, JobStatus newStatus, String message) {
        JobAuditLog auditLog = JobAuditLog.builder()
                .jobId(jobId)
                .previousStatus(previousStatus != null ? previousStatus.name() : null)
                .newStatus(newStatus.name())
                .message(message)
                .build();
        auditLogRepository.save(auditLog);
    }
}