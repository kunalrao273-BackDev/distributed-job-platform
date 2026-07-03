package com.Jobplatform.DistributedJobPlatform.repository;

import com.Jobplatform.DistributedJobPlatform.entity.Worker;
import com.Jobplatform.DistributedJobPlatform.enums.WorkerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkerRepository extends JpaRepository<Worker, UUID> {

    Optional<Worker> findByWorkerName(String workerName);

    List<Worker> findByStatus(WorkerStatus status);

    // workers whose heartbeat is older than the threshold -> presumed dead
    List<Worker> findByLastHeartbeatLessThan(LocalDateTime threshold);

    long countByStatus(WorkerStatus status);
}
