package com.Jobplatform.DistributedJobPlatform.scheduler;

import com.Jobplatform.DistributedJobPlatform.service.AutoScalingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class AutoScalingScheduler {

    private final AutoScalingService autoScalingService;

    public AutoScalingScheduler(AutoScalingService autoScalingService) {
        this.autoScalingService = autoScalingService;
    }

    /**
     * Every 10 seconds: evaluate queue depth and scale the worker
     * thread pool up or down within configured bounds.
     */
    @Scheduled(fixedRate = 10000)
    public void evaluateScaling() {
        autoScalingService.evaluateScaling();
    }
}