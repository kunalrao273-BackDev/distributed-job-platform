package com.Jobplatform.DistributedJobPlatform.worker;

import com.Jobplatform.DistributedJobPlatform.service.WorkerService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Slf4j
public class WorkerRegistry {

    private final WorkerService workerService;
    private String workerName;

    public WorkerRegistry(WorkerService workerService) {
        this.workerService = workerService;
    }

    @PostConstruct
    public void init() {
        // Single-process dev setup: one worker identity per running app instance,
        // suffixed with a short random token so multiple local runs don't collide
        this.workerName = "Worker-" + UUID.randomUUID().toString().substring(0, 8);
        workerService.registerWorker(workerName);
        log.info("This application instance registered as [{}]", workerName);
    }

    public String getCurrentWorkerName() {
        return workerName;
    }
}