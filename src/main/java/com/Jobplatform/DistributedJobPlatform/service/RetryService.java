package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class RetryService {

    private final JobRepository jobRepository;
    private final JobService jobService;
    private final DLQService dlqService;

    private static final int BASE_DELAY_SECONDS = 2;

    public RetryService(JobRepository jobRepository,
                        JobService jobService,
                        DLQService dlqService) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.dlqService = dlqService;
    }

    /**
     * Called by JobWorker when a job execution fails.
     * Decides whether to schedule a retry with backoff, or
     * escalate to the Dead Letter Queue if retries are exhausted.
     */
    public void handleFailure(Job job, String failureReason) {
        int newRetryCount = job.getRetryCount() + 1;

        job.setRetryCount(newRetryCount);
        job.setFailureReason(failureReason);

        if (newRetryCount >= job.getMaxRetries()) {
            log.warn("Job [{}] exhausted all {} retries. Moving to DLQ. Reason: {}",
                    job.getId(), job.getMaxRetries(), failureReason);

            jobRepository.save(job);
            jobService.updateStatus(job.getId(), JobStatus.DEAD,
                    "Max retries (" + job.getMaxRetries() + ") exhausted: " + failureReason);

            dlqService.moveToDeadLetterQueue(job);
            return;
        }

        long delaySeconds = calculateBackoffSeconds(newRetryCount);
        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(delaySeconds);

        job.setNextRetryAt(nextRetryAt);
        jobRepository.save(job);

        jobService.updateStatus(job.getId(), JobStatus.RETRYING,
                String.format("Attempt %d/%d failed: %s. Retrying in %ds",
                        newRetryCount, job.getMaxRetries(), failureReason, delaySeconds));

        log.info("Job [{}] scheduled for retry #{} in {}s (at {})",
                job.getId(), newRetryCount, delaySeconds, nextRetryAt);
    }

    /**
     * Exponential backoff: 2s, 4s, 8s, 16s, 32s...
     * delay = BASE_DELAY_SECONDS * (2 ^ (retryCount - 1))
     */
    private long calculateBackoffSeconds(int retryCount) {
        return (long) (BASE_DELAY_SECONDS * Math.pow(2, retryCount - 1));
    }
}