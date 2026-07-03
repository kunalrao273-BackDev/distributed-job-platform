package com.Jobplatform.DistributedJobPlatform.service;

import com.Jobplatform.DistributedJobPlatform.entity.Worker;
import com.Jobplatform.DistributedJobPlatform.enums.WorkerStatus;
import com.Jobplatform.DistributedJobPlatform.repository.WorkerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class WorkerService {

    private final WorkerRepository workerRepository;

    public WorkerService(WorkerRepository workerRepository) {
        this.workerRepository = workerRepository;
    }

    /**
     * Registers a worker on startup, or re-activates it if a worker
     * with this name already exists from a previous run (e.g. app restart
     * during development).
     */
    public Worker registerWorker(String workerName) {
        Optional<Worker> existing = workerRepository.findByWorkerName(workerName);

        if (existing.isPresent()) {
            Worker worker = existing.get();
            worker.setStatus(WorkerStatus.IDLE);
            worker.setLastHeartbeat(LocalDateTime.now());
            worker.setCurrentJobId(null);
            Worker saved = workerRepository.save(worker);
            log.info("Worker [{}] re-registered after restart", workerName);
            return saved;
        }

        Worker worker = Worker.builder()
                .workerName(workerName)
                .status(WorkerStatus.IDLE)
                .lastHeartbeat(LocalDateTime.now())
                .jobsProcessed(0L)
                .jobsFailed(0L)
                .build();

        Worker saved = workerRepository.save(worker);
        log.info("Worker [{}] registered for the first time", workerName);
        return saved;
    }

    public void recordHeartbeat(String workerName) {
        workerRepository.findByWorkerName(workerName).ifPresent(worker -> {
            worker.setLastHeartbeat(LocalDateTime.now());
            if (worker.getStatus() == WorkerStatus.DEAD) {
                worker.setStatus(WorkerStatus.IDLE);
                log.info("Worker [{}] came back online", workerName);
            }
            workerRepository.save(worker);
        });
    }

    public void markBusy(String workerName, UUID jobId) {
        workerRepository.findByWorkerName(workerName).ifPresent(worker -> {
            worker.setStatus(WorkerStatus.BUSY);
            worker.setCurrentJobId(jobId);
            workerRepository.save(worker);
        });
    }

    public void markIdle(String workerName) {
        workerRepository.findByWorkerName(workerName).ifPresent(worker -> {
            worker.setStatus(WorkerStatus.IDLE);
            worker.setCurrentJobId(null);
            workerRepository.save(worker);
        });
    }

    public void recordSuccess(String workerName) {
        workerRepository.findByWorkerName(workerName).ifPresent(worker -> {
            worker.setJobsProcessed(worker.getJobsProcessed() + 1);
            workerRepository.save(worker);
        });
    }

    public void recordFailure(String workerName) {
        workerRepository.findByWorkerName(workerName).ifPresent(worker -> {
            worker.setJobsFailed(worker.getJobsFailed() + 1);
            workerRepository.save(worker);
        });
    }

    /**
     * Finds workers whose heartbeat hasn't been seen within the threshold.
     * Called by HeartbeatScheduler every 10s to detect crashed workers.
     */
    public List<Worker> findDeadWorkers(int thresholdSeconds) {
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(thresholdSeconds);
        return workerRepository.findByLastHeartbeatLessThan(threshold);
    }

    public void markDead(Worker worker) {
        worker.setStatus(WorkerStatus.DEAD);
        workerRepository.save(worker);
        log.warn("Worker [{}] marked DEAD - no heartbeat for threshold period. Last job: [{}]",
                worker.getWorkerName(), worker.getCurrentJobId());
    }

    public List<Worker> getAllWorkers() {
        return workerRepository.findAll();
    }

    public long countByStatus(WorkerStatus status) {
        return workerRepository.countByStatus(status);
    }
}