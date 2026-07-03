package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.JobMetrics;
import com.Jobplatform.DistributedJobPlatform.repository.JobMetricsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class AnalyticsService {

    private final JobMetricsRepository jobMetricsRepository;

    public AnalyticsService(JobMetricsRepository jobMetricsRepository) {
        this.jobMetricsRepository = jobMetricsRepository;
    }

    /**
     * Called by MetricsAggregationScheduler once per minute. Records that
     * a job of this type either succeeded or failed, incrementing the
     * correct bucket - creating it if this is the first event in this minute.
     */
    public void recordJobOutcome(Job job, boolean succeeded, Long executionTimeMs) {
        LocalDateTime bucketStart = truncateToMinute(job.getCompletedAt() != null
                ? job.getCompletedAt() : LocalDateTime.now());

        String jobType = job.getType().name();
        UUID tenantId = job.getTenantId();

        JobMetrics metrics = jobMetricsRepository
                .findByJobTypeAndTenantIdAndBucketStartAndBucketType(jobType, tenantId, bucketStart, "MINUTE")
                .orElseGet(() -> JobMetrics.builder()
                        .jobType(jobType)
                        .tenantId(tenantId)
                        .bucketStart(bucketStart)
                        .bucketType("MINUTE")
                        .build());

        metrics.setJobsSubmitted(metrics.getJobsSubmitted() + 1);

        if (succeeded) {
            metrics.setJobsSucceeded(metrics.getJobsSucceeded() + 1);
            if (executionTimeMs != null) {
                metrics.setTotalExecutionTimeMs(metrics.getTotalExecutionTimeMs() + executionTimeMs);
            }
        } else {
            metrics.setJobsFailed(metrics.getJobsFailed() + 1);
        }

        jobMetricsRepository.save(metrics);
    }

    /**
     * Aggregates raw MINUTE-bucket metrics into a single summary for a
     * given time range - what the analytics dashboard actually displays.
     */
    public AnalyticsSummary getSummary(UUID tenantId, LocalDateTime start, LocalDateTime end) {
        List<JobMetrics> buckets = (tenantId != null)
                ? jobMetricsRepository.findByTenantIdAndBucketTypeAndBucketStartBetween(tenantId, "MINUTE", start, end)
                : jobMetricsRepository.findByBucketTypeAndBucketStartBetween("MINUTE", start, end);

        long totalSubmitted = 0, totalSucceeded = 0, totalFailed = 0, totalExecTime = 0;

        for (JobMetrics bucket : buckets) {
            totalSubmitted += bucket.getJobsSubmitted();
            totalSucceeded += bucket.getJobsSucceeded();
            totalFailed += bucket.getJobsFailed();
            totalExecTime += bucket.getTotalExecutionTimeMs();
        }

        double successRate = totalSubmitted > 0 ? (totalSucceeded * 100.0 / totalSubmitted) : 0.0;
        double avgExecutionTimeMs = totalSucceeded > 0 ? ((double) totalExecTime / totalSucceeded) : 0.0;

        return new AnalyticsSummary(totalSubmitted, totalSucceeded, totalFailed, successRate, avgExecutionTimeMs);
    }

    private LocalDateTime truncateToMinute(LocalDateTime time) {
        return time.truncatedTo(ChronoUnit.MINUTES);
    }

    /**
     * Simple record for returning aggregated stats - avoids needing a
     * full DTO class for what's just 5 numbers.
     */
    public record AnalyticsSummary(
            long totalSubmitted,
            long totalSucceeded,
            long totalFailed,
            double successRatePercent,
            double avgExecutionTimeMs
    ) {}
}