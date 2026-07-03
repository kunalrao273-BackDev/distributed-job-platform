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
public class TTLExpiryScheduler {

    private final JobRepository jobRepository;
    private final JobService jobService;

    public TTLExpiryScheduler(JobRepository jobRepository, JobService jobService) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
    }

    /**
     * Every 10 seconds: find jobs still PENDING or QUEUED whose TTL has
     * elapsed since creation, and mark them EXPIRED rather than letting
     * a worker execute something that's no longer useful.
     */
    @Scheduled(fixedRate = 10000)
    public void expireStaleJobs() {
        List<Job> pendingJobs = jobRepository.findByStatus(JobStatus.PENDING);
        List<Job> queuedJobs = jobRepository.findByStatus(JobStatus.QUEUED);

        LocalDateTime now = LocalDateTime.now();
        int expiredCount = 0;

        for (Job job : pendingJobs) {
            if (isExpired(job, now)) {
                expire(job);
                expiredCount++;
            }
        }

        for (Job job : queuedJobs) {
            if (isExpired(job, now)) {
                expire(job);
                expiredCount++;
            }
        }

        if (expiredCount > 0) {
            log.info("Expired {} job(s) past their TTL", expiredCount);
        }
    }

    private boolean isExpired(Job job, LocalDateTime now) {
        if (job.getTtlSeconds() == null) {
            return false; // no TTL set - job never expires
        }
        LocalDateTime expiryTime = job.getCreatedAt().plusSeconds(job.getTtlSeconds());
        return now.isAfter(expiryTime);
    }

    private void expire(Job job) {
        jobService.updateStatus(job.getId(), JobStatus.EXPIRED,
                "TTL of " + job.getTtlSeconds() + "s exceeded since creation");
        log.info("Job [{}] expired - exceeded TTL of {}s", job.getId(), job.getTtlSeconds());
    }
}