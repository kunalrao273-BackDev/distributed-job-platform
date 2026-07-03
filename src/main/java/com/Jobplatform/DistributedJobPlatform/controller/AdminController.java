package com.Jobplatform.DistributedJobPlatform.controller;

import com.Jobplatform.DistributedJobPlatform.config.RabbitMQConfig;
import com.Jobplatform.DistributedJobPlatform.dto.DLQEntryDTO;
import com.Jobplatform.DistributedJobPlatform.dto.QueueStatsDTO;
import com.Jobplatform.DistributedJobPlatform.dto.WorkerStatusDTO;
import com.Jobplatform.DistributedJobPlatform.entity.Worker;
import com.Jobplatform.DistributedJobPlatform.enums.CircuitBreakerState;
import com.Jobplatform.DistributedJobPlatform.enums.WorkerStatus;
import com.Jobplatform.DistributedJobPlatform.service.CircuitBreakerService;
import com.Jobplatform.DistributedJobPlatform.service.DLQService;
import com.Jobplatform.DistributedJobPlatform.service.WorkerService;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final WorkerService workerService;
    private final DLQService dlqService;
    private final CircuitBreakerService circuitBreakerService;
    private final RabbitAdmin rabbitAdmin;

    public AdminController(WorkerService workerService,
                           DLQService dlqService,
                           CircuitBreakerService circuitBreakerService,
                           RabbitAdmin rabbitAdmin) {
        this.workerService = workerService;
        this.dlqService = dlqService;
        this.circuitBreakerService = circuitBreakerService;
        this.rabbitAdmin = rabbitAdmin;
    }

    @GetMapping("/workers")
    public ResponseEntity<List<WorkerStatusDTO>> getAllWorkers() {
        List<WorkerStatusDTO> workers = workerService.getAllWorkers()
                .stream()
                .map(WorkerStatusDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(workers);
    }

    @GetMapping("/queues")
    public ResponseEntity<QueueStatsDTO> getQueueStats() {
        QueueStatsDTO stats = QueueStatsDTO.builder()
                .criticalDepth(getQueueDepth(RabbitMQConfig.QUEUE_CRITICAL))
                .highDepth(getQueueDepth(RabbitMQConfig.QUEUE_HIGH))
                .mediumDepth(getQueueDepth(RabbitMQConfig.QUEUE_MEDIUM))
                .lowDepth(getQueueDepth(RabbitMQConfig.QUEUE_LOW))
                .totalDepth(getQueueDepth(RabbitMQConfig.QUEUE_CRITICAL)
                        + getQueueDepth(RabbitMQConfig.QUEUE_HIGH)
                        + getQueueDepth(RabbitMQConfig.QUEUE_MEDIUM)
                        + getQueueDepth(RabbitMQConfig.QUEUE_LOW))
                .activeWorkerCount((int) workerService.countByStatus(WorkerStatus.BUSY)
                        + (int) workerService.countByStatus(WorkerStatus.IDLE))
                .build();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/dlq")
    public ResponseEntity<List<DLQEntryDTO>> getDlqEntries(
            @RequestParam(defaultValue = "false") boolean includeRequeued) {

        List<DLQEntryDTO> entries = (includeRequeued
                ? dlqService.getAllDlqEntries()
                : dlqService.getUnrequeuedEntries())
                .stream()
                .map(DLQEntryDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(entries);
    }

    @PostMapping("/dlq/{dlqEntryId}/requeue")
    public ResponseEntity<?> requeueDlqEntry(@PathVariable UUID dlqEntryId) {
        try {
            var job = dlqService.requeueFromDlq(dlqEntryId);
            return ResponseEntity.ok(job);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(e.getMessage());
        }
    }

    @GetMapping("/circuit-breakers")
    public ResponseEntity<Map<String, CircuitBreakerState>> getCircuitBreakerStates() {
        return ResponseEntity.ok(circuitBreakerService.getAllBreakerStates());
    }

    private int getQueueDepth(String queueName) {
        var properties = rabbitAdmin.getQueueProperties(queueName);
        if (properties == null) return 0;
        Object count = properties.get(RabbitAdmin.QUEUE_MESSAGE_COUNT);
        return count != null ? (Integer) count : 0;
    }
}