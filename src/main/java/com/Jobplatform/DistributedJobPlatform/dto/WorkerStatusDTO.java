package com.Jobplatform.DistributedJobPlatform.dto;

import com.Jobplatform.DistributedJobPlatform.entity.Worker;
import com.Jobplatform.DistributedJobPlatform.enums.WorkerStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkerStatusDTO {

    private UUID id;
    private String workerName;
    private WorkerStatus status;
    private UUID currentJobId;
    private LocalDateTime lastHeartbeat;
    private Long jobsProcessed;
    private Long jobsFailed;
    private LocalDateTime startedAt;

    public static WorkerStatusDTO fromEntity(Worker worker) {
        return WorkerStatusDTO.builder()
                .id(worker.getId())
                .workerName(worker.getWorkerName())
                .status(worker.getStatus())
                .currentJobId(worker.getCurrentJobId())
                .lastHeartbeat(worker.getLastHeartbeat())
                .jobsProcessed(worker.getJobsProcessed())
                .jobsFailed(worker.getJobsFailed())
                .startedAt(worker.getStartedAt())
                .build();
    }
}