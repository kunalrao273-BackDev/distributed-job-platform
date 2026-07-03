package com.Jobplatform.DistributedJobPlatform.worker;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;
import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.JobChain;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.executor.ExecutorRegistry;
import com.Jobplatform.DistributedJobPlatform.executor.JobExecutionException;
import com.Jobplatform.DistributedJobPlatform.executor.JobExecutionResult;
import com.Jobplatform.DistributedJobPlatform.executor.JobExecutor;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.Jobplatform.DistributedJobPlatform.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@Slf4j
public class JobWorker {

    private final JobRepository jobRepository;
    private final JobService jobService;
    private final ExecutorRegistry executorRegistry;
    private final WorkerService workerService;
    private final WorkerRegistry workerRegistry;
    private final DistributedLockService lockService;
    private final CircuitBreakerService circuitBreakerService;
    private final RetryService retryService;
    private final JobResultService jobResultService;
    private final WebhookService webhookService;
    private final JobChainService jobChainService;
    private final AnalyticsService analyticsService;
    private final LiveLogService liveLogService;

    private static final long LOCK_TTL_SECONDS = 120;

    public JobWorker(JobRepository jobRepository,
                     JobService jobService,
                     ExecutorRegistry executorRegistry,
                     WorkerService workerService,
                     WorkerRegistry workerRegistry,
                     DistributedLockService lockService,
                     CircuitBreakerService circuitBreakerService,
                     RetryService retryService,
                     JobResultService jobResultService,
                     WebhookService webhookService,
                     JobChainService jobChainService,
                     AnalyticsService analyticsService,
                     LiveLogService liveLogService
                     ) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.executorRegistry = executorRegistry;
        this.workerService = workerService;
        this.workerRegistry = workerRegistry;
        this.lockService = lockService;
        this.circuitBreakerService = circuitBreakerService;
        this.retryService = retryService;
        this.jobResultService = jobResultService;
        this.webhookService = webhookService;
        this.jobChainService = jobChainService;
        this.analyticsService = analyticsService;
        this.liveLogService = liveLogService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_CRITICAL)
    public void consumeCritical(String jobId) {
        processMessage(jobId);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_HIGH)
    public void consumeHigh(String jobId) {
        processMessage(jobId);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_MEDIUM)
    public void consumeMedium(String jobId) {
        processMessage(jobId);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_LOW)
    public void consumeLow(String jobId) {
        processMessage(jobId);
    }

    /**
     * The shared processing pipeline every priority queue's listener
     * funnels into. This is where every service we've built actually
     * gets used together.
     */
    private void processMessage(String jobIdString) {
        UUID jobId = UUID.fromString(jobIdString);
        String workerName = workerRegistry.getCurrentWorkerName();

        Optional<Job> jobOpt = jobRepository.findById(jobId);
        if (jobOpt.isEmpty()) {
            log.warn("Job [{}] not found in database - message ignored", jobId);
            return;
        }

        Job job = jobOpt.get();

        // Re-check current truth from DB - job may have been cancelled
        // after being queued (claim-check pattern paying off here)
        if (job.getStatus() == JobStatus.CANCELLED) {
            log.info("Job [{}] was cancelled before pickup - skipping", jobId);
            return;
        }

        // Distributed lock - prevent two workers grabbing the same job
        boolean lockAcquired = lockService.acquireLock(jobId, workerName, LOCK_TTL_SECONDS);
        if (!lockAcquired) {
            log.warn("Job [{}] already locked by another worker - skipping", jobId);
            return;
        }

        try {
            executeJob(job, workerName);
        } finally {
            lockService.releaseLock(jobId, workerName);
        }
    }


 /*
    private void executeJob(Job job, String workerName) {
        String jobType = job.getType().name();

        // Circuit breaker check - skip execution entirely if this job type is blocked
        if (circuitBreakerService.isBlocked(jobType)) {
            retryService.handleFailure(job, "Circuit breaker OPEN for job type: " + jobType);
            return;
        }

        workerService.markBusy(workerName, job.getId());
        jobService.updateStatus(job.getId(), JobStatus.RUNNING, "Picked up by worker " + workerName);
        job.setWorkerId(workerName);

        long startTime = System.currentTimeMillis();

        try {
            JobExecutor executor = executorRegistry.getExecutor(jobType);
            JobExecutionResult result = executor.execute(job.getPayload());

            long executionTimeMs = System.currentTimeMillis() - startTime;

            handleSuccess(job, result, executionTimeMs, workerName, jobType);

        } catch (JobExecutionException e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            handleFailure(job, e, executionTimeMs, workerName, jobType);

        } catch (Exception unexpected) {
            // Anything not wrapped as JobExecutionException is still treated
            // as a job failure, not a crash - the worker must never die
            long executionTimeMs = System.currentTimeMillis() - startTime;
            JobExecutionException wrapped = new JobExecutionException(
                    "Unexpected error: " + unexpected.getMessage(), unexpected);
            handleFailure(job, wrapped, executionTimeMs, workerName, jobType);

        } finally {
            workerService.markIdle(workerName);
        }
    }

  */


  /*  private void executeJob(Job job, String workerName) {
        String jobType = job.getType().name();

        // Circuit breaker check - skip execution entirely if this job type is blocked
        if (circuitBreakerService.isBlocked(jobType)) {
            retryService.handleFailure(job, "Circuit breaker OPEN for job type: " + jobType);
            return;
        }

        workerService.markBusy(workerName, job.getId());
        jobService.updateStatus(job.getId(), JobStatus.RUNNING, "Picked up by worker " + workerName);
        job.setWorkerId(workerName);

        long startTime = System.currentTimeMillis();
        JobExecutionResult result;

        // ISOLATED execution boundary - only a failure HERE counts as a job failure.
        // Once this try block exits successfully, the job is done. Nothing after
        // this point is allowed to trigger a retry.
        try {
            JobExecutor executor = executorRegistry.getExecutor(jobType);
            result = executor.execute(job.getPayload());

        } catch (JobExecutionException e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            handleFailure(job, e, executionTimeMs, workerName, jobType);
            workerService.markIdle(workerName);
            return;

        } catch (Exception unexpected) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            JobExecutionException wrapped = new JobExecutionException(
                    "Unexpected error: " + unexpected.getMessage(), unexpected);
            handleFailure(job, wrapped, executionTimeMs, workerName, jobType);
            workerService.markIdle(workerName);
            return;
        }
        long executionTimeMs = System.currentTimeMillis() - startTime;
        try {
            handleSuccess(job, result, executionTimeMs, workerName, jobType);
        } catch (Exception postSuccessError) {
            log.error("Job [{}] executed successfully but a post-success step failed: {}. " +
                            "Job remains marked SUCCESS - this needs investigation but is not a job failure.",
                    job.getId(), postSuccessError.getMessage(), postSuccessError);
        } finally {
            workerService.markIdle(workerName);
        }
    }

   */

    private void executeJob(Job job, String workerName) {
        String jobType = job.getType().name();

        liveLogService.broadcastLog(job.getId(), "Job picked up by worker " + workerName);

        if (circuitBreakerService.isBlocked(jobType)) {
            liveLogService.broadcastLog(job.getId(), "Circuit breaker OPEN for " + jobType + " - execution blocked");
            retryService.handleFailure(job, "Circuit breaker OPEN for job type: " + jobType);
            return;
        }

        workerService.markBusy(workerName, job.getId());
        jobService.updateStatus(job.getId(), JobStatus.RUNNING, "Picked up by worker " + workerName);
        job.setWorkerId(workerName);

        liveLogService.broadcastLog(job.getId(), "Executing " + jobType + "...");

        long startTime = System.currentTimeMillis();
        JobExecutionResult result;

        try {
            JobExecutor executor = executorRegistry.getExecutor(jobType);
            result = executor.execute(job.getPayload());

        } catch (JobExecutionException e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            liveLogService.broadcastLog(job.getId(), "Failed: " + e.getMessage());
            handleFailure(job, e, executionTimeMs, workerName, jobType);
            workerService.markIdle(workerName);
            return;

        } catch (Exception unexpected) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            JobExecutionException wrapped = new JobExecutionException(
                    "Unexpected error: " + unexpected.getMessage(), unexpected);
            liveLogService.broadcastLog(job.getId(), "Unexpected error: " + unexpected.getMessage());
            handleFailure(job, wrapped, executionTimeMs, workerName, jobType);
            workerService.markIdle(workerName);
            return;
        }

        long executionTimeMs = System.currentTimeMillis() - startTime;
        liveLogService.broadcastLog(job.getId(), "Completed successfully in " + executionTimeMs + "ms");

        try {
            handleSuccess(job, result, executionTimeMs, workerName, jobType);
        } catch (Exception postSuccessError) {
            log.error("Job [{}] executed successfully but a post-success step failed: {}. " +
                            "Job remains marked SUCCESS - this needs investigation but is not a job failure.",
                    job.getId(), postSuccessError.getMessage(), postSuccessError);
        } finally {
            workerService.markIdle(workerName);
        }
    }

    private void handleSuccess(Job job, JobExecutionResult result, long executionTimeMs,
                               String workerName, String jobType) {

        circuitBreakerService.recordSuccess(jobType, executionTimeMs);
        jobResultService.saveResult(job.getId(), result, executionTimeMs);
        jobService.updateStatus(job.getId(), JobStatus.SUCCESS, result.getMessage());
        workerService.recordSuccess(workerName);
        analyticsService.recordJobOutcome(job, true, executionTimeMs);

        log.info("Job [{}] completed successfully by [{}] in {}ms",
                job.getId(), workerName, executionTimeMs);

        webhookService.deliverWebhook(job, "SUCCESS", result.getResultData());

        if (job.getChainId() != null) {
            jobChainService.advanceChain(job.getChainId(), job.getChainStepOrder());
        }
    }

    private void handleFailure(Job job, JobExecutionException e, long executionTimeMs,
                               String workerName, String jobType) {

        circuitBreakerService.recordFailure(jobType, executionTimeMs, e);
        workerService.recordFailure(workerName);
        analyticsService.recordJobOutcome(job, false, executionTimeMs);

        log.warn("Job [{}] failed on [{}] after {}ms: {}",
                job.getId(), workerName, executionTimeMs, e.getMessage());

        retryService.handleFailure(job, e.getMessage());

        // Re-fetch to get the updated status RetryService just set (RETRYING or DEAD)
        Job refreshed = jobRepository.findById(job.getId()).orElse(job);

        if (refreshed.getStatus() == JobStatus.DEAD) {
            webhookService.deliverWebhook(refreshed, "DEAD", null);

            if (refreshed.getChainId() != null) {
                jobChainService.failChain(refreshed.getChainId(), refreshed.getChainStepOrder(), e.getMessage());
            }
        }
    }
}