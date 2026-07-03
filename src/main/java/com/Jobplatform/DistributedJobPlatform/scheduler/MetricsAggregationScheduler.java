package com.Jobplatform.DistributedJobPlatform.scheduler;

import com.Jobplatform.DistributedJobPlatform.entity.JobMetrics;
import com.Jobplatform.DistributedJobPlatform.repository.JobMetricsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class MetricsAggregationScheduler {

    private final JobMetricsRepository jobMetricsRepository;

    public MetricsAggregationScheduler(JobMetricsRepository jobMetricsRepository) {
        this.jobMetricsRepository = jobMetricsRepository;
    }

    /**
     * Every hour, on the hour: rolls up the last hour's worth of MINUTE
     * buckets into a single HOUR bucket per (jobType, tenantId) combo.
     * Lets the analytics dashboard query 30-day trends without scanning
     * tens of thousands of minute-rows.
     */
    @Scheduled(cron = "0 0 * * * *")
    public void rollUpMinutesToHours() {
        LocalDateTime hourStart = LocalDateTime.now().minusHours(1).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime hourEnd = hourStart.plusHours(1);

        List<JobMetrics> minuteBuckets = jobMetricsRepository
                .findByBucketTypeAndBucketStartBetween("MINUTE", hourStart, hourEnd);

        if (minuteBuckets.isEmpty()) {
            return;
        }

        rollUp(minuteBuckets, hourStart, "HOUR");
        log.info("Rolled up {} MINUTE bucket(s) into HOUR buckets for [{} - {}]",
                minuteBuckets.size(), hourStart, hourEnd);
    }

    /**
     * Every day at midnight: rolls up the previous day's HOUR buckets
     * into a single DAY bucket per (jobType, tenantId) combo.
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void rollUpHoursToDays() {
        LocalDateTime dayStart = LocalDateTime.now().minusDays(1).truncatedTo(ChronoUnit.DAYS);
        LocalDateTime dayEnd = dayStart.plusDays(1);

        List<JobMetrics> hourBuckets = jobMetricsRepository
                .findByBucketTypeAndBucketStartBetween("HOUR", dayStart, dayEnd);

        if (hourBuckets.isEmpty()) {
            return;
        }

        rollUp(hourBuckets, dayStart, "DAY");
        log.info("Rolled up {} HOUR bucket(s) into DAY buckets for [{}]", hourBuckets.size(), dayStart);
    }

    /**
     * Groups the given buckets by (jobType, tenantId), sums each group's
     * counters, and writes one new bucket per group at the target bucketType.
     */
    private void rollUp(List<JobMetrics> sourceBuckets, LocalDateTime targetBucketStart, String targetBucketType) {
        Map<String, List<JobMetrics>> grouped = sourceBuckets.stream()
                .collect(Collectors.groupingBy(m ->
                        m.getJobType() + "::" + (m.getTenantId() != null ? m.getTenantId() : "null")));

        for (List<JobMetrics> group : grouped.values()) {
            JobMetrics first = group.get(0);

            long submitted = group.stream().mapToLong(JobMetrics::getJobsSubmitted).sum();
            long succeeded = group.stream().mapToLong(JobMetrics::getJobsSucceeded).sum();
            long failed = group.stream().mapToLong(JobMetrics::getJobsFailed).sum();
            long execTime = group.stream().mapToLong(JobMetrics::getTotalExecutionTimeMs).sum();

            JobMetrics rolledUp = jobMetricsRepository
                    .findByJobTypeAndTenantIdAndBucketStartAndBucketType(
                            first.getJobType(), first.getTenantId(), targetBucketStart, targetBucketType)
                    .orElseGet(() -> JobMetrics.builder()
                            .jobType(first.getJobType())
                            .tenantId(first.getTenantId())
                            .bucketStart(targetBucketStart)
                            .bucketType(targetBucketType)
                            .build());

            rolledUp.setJobsSubmitted(submitted);
            rolledUp.setJobsSucceeded(succeeded);
            rolledUp.setJobsFailed(failed);
            rolledUp.setTotalExecutionTimeMs(execTime);

            jobMetricsRepository.save(rolledUp);
        }
    }
}