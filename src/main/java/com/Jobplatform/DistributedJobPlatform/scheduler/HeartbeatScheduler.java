package com.Jobplatform.DistributedJobPlatform.scheduler;

import com.Jobplatform.DistributedJobPlatform.entity.Job;
import com.Jobplatform.DistributedJobPlatform.entity.Worker;
import com.Jobplatform.DistributedJobPlatform.enums.JobStatus;
import com.Jobplatform.DistributedJobPlatform.repository.JobRepository;
import com.Jobplatform.DistributedJobPlatform.service.DistributedLockService;
import com.Jobplatform.DistributedJobPlatform.service.JobService;
import com.Jobplatform.DistributedJobPlatform.service.WorkerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@Slf4j
public class HeartbeatScheduler {

    private final WorkerService workerService;
    private final JobRepository jobRepository;
    private final JobService jobService;
    private final DistributedLockService lockService;

    @Value("${app.worker.heartbeat-timeout-seconds:30}")
    private int heartbeatTimeoutSeconds;

    public HeartbeatScheduler(WorkerService workerService,
                              JobRepository jobRepository,
                              JobService jobService,
                              DistributedLockService lockService) {
        this.workerService = workerService;
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.lockService = lockService;
    }

    @Scheduled(fixedRate = 10000)
    public void checkWorkerHeartbeats() {
        List<Worker> deadWorkers = workerService.findDeadWorkers(heartbeatTimeoutSeconds);

        if (deadWorkers.isEmpty()) {
            return;
        }

        log.warn("Detected {} worker(s) with stale heartbeat", deadWorkers.size());

        for (Worker worker : deadWorkers) {
            recoverStuckJob(worker);
            workerService.markDead(worker);
        }
    }

    private void recoverStuckJob(Worker worker) {
        if (worker.getCurrentJobId() == null) {
            return;
        }

        Optional<Job> stuckJob = jobRepository.findById(worker.getCurrentJobId());
        if (stuckJob.isEmpty()) {
            return;
        }

        Job job = stuckJob.get();
        log.warn("Worker [{}] crashed while holding job [{}] - re-queueing",
                worker.getWorkerName(), job.getId());

        // Explicitly release the lock this crashed worker held, rather than
        // waiting for its TTL to expire naturally - lets the job be picked
        // up immediately instead of sitting blocked for up to 120s more
        lockService.releaseLock(job.getId(), worker.getWorkerName());

        jobService.updateStatus(job.getId(), JobStatus.QUEUED,
                "Re-queued after worker [" + worker.getWorkerName() + "] crashed mid-execution");
        jobService.queueJob(job);
    }
}