package com.Jobplatform.DistributedJobPlatform.scheduler;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.Jobplatform.DistributedJobPlatform.service.JobService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class DelayedJobScheduler {

    private final JobRepository jobRepository;
    private final JobService jobService;

    public DelayedJobScheduler(JobRepository jobRepository, JobService jobService) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
    }

    /**
     * Every 5 seconds: find PENDING jobs whose scheduledAt time has arrived,
     * and RETRYING jobs whose backoff window has elapsed - queue both.
     */
    @Scheduled(fixedRate = 5000)
    public void processDelayedJobs() {
        LocalDateTime now = LocalDateTime.now();

        processScheduledJobs(now);
        processRetryingJobs(now);
    }

    private void processScheduledJobs(LocalDateTime now) {
        List<Job> dueScheduled = jobRepository
                .findByStatusAndScheduledAtLessThanEqual(JobStatus.PENDING, now);

        if (dueScheduled.isEmpty()) {
            return;
        }

        log.info("Found {} scheduled job(s) due for execution", dueScheduled.size());

        for (Job job : dueScheduled) {
            jobService.queueJob(job);
        }
    }

    private void processRetryingJobs(LocalDateTime now) {
        List<Job> dueRetries = jobRepository
                .findByStatusAndNextRetryAtLessThanEqual(JobStatus.RETRYING, now);

        if (dueRetries.isEmpty()) {
            return;
        }

        log.info("Found {} retrying job(s) due for re-queue", dueRetries.size());

        for (Job job : dueRetries) {
            jobService.queueJob(job);
        }
    }
}