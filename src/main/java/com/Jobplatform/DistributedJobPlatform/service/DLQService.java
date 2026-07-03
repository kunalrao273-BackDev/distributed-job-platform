package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.DLQEntry;
import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobPriority;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.DLQEntryRepository;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class DLQService {

    private final DLQEntryRepository dlqEntryRepository;
    private final JobRepository jobRepository;
    private final JobService jobService;

    public DLQService(DLQEntryRepository dlqEntryRepository,
                      JobRepository jobRepository,
                      JobService jobService) {
        this.dlqEntryRepository = dlqEntryRepository;
        this.jobRepository = jobRepository;
        this.jobService = jobService;
    }

    /**
     * Creates a frozen snapshot of a dead job into the DLQ table.
     * The original Job row stays as-is (status DEAD) for audit purposes -
     * this entry is what the admin dashboard's DLQ panel actually reads from.
     */
    public DLQEntry moveToDeadLetterQueue(Job job) {
        DLQEntry entry = DLQEntry.builder()
                .jobId(job.getId())
                .jobType(job.getType().name())
                .payload(job.getPayload())
                .totalAttempts(job.getRetryCount())
                .lastFailureReason(job.getFailureReason())
                .tenantId(job.getTenantId())
                .isRequeued(false)
                .build();

        DLQEntry saved = dlqEntryRepository.save(entry);
        log.info("Job [{}] moved to DLQ entry [{}]", job.getId(), saved.getId());
        return saved;
    }

    public List<DLQEntry> getAllDlqEntries() {
        return dlqEntryRepository.findAll();
    }

    public List<DLQEntry> getUnrequeuedEntries() {
        return dlqEntryRepository.findByIsRequeued(false);
    }

    /**
     * Admin action: creates a brand new Job from a DLQ entry's snapshot
     * and submits it fresh - new ID, retry count reset to 0.
     * Marks the original DLQ entry as requeued so it's clear in the
     * dashboard which entries have already been actioned.
     */
    public Job requeueFromDlq(UUID dlqEntryId) {
        DLQEntry entry = dlqEntryRepository.findById(dlqEntryId)
                .orElseThrow(() -> new IllegalArgumentException("DLQ entry not found: " + dlqEntryId));

        if (Boolean.TRUE.equals(entry.getIsRequeued())) {
            throw new IllegalStateException("This DLQ entry has already been requeued");
        }

        Job originalJob = jobRepository.findById(entry.getJobId())
                .orElseThrow(() -> new IllegalArgumentException("Original job not found: " + entry.getJobId()));

        Job newJob = Job.builder()
                .type(originalJob.getType())
                .payload(entry.getPayload())
                .priority(originalJob.getPriority() != null ? originalJob.getPriority() : JobPriority.MEDIUM)
                .tenantId(entry.getTenantId())
                .maxRetries(originalJob.getMaxRetries())
                .retryCount(0)
                .status(JobStatus.PENDING)
                .build();

        Job submittedJob = jobService.submitJob(newJob);

        entry.setIsRequeued(true);
        entry.setRequeuedAt(LocalDateTime.now());
        dlqEntryRepository.save(entry);

        log.info("DLQ entry [{}] requeued as new job [{}]", dlqEntryId, submittedJob.getId());
        return submittedJob;
    }
}